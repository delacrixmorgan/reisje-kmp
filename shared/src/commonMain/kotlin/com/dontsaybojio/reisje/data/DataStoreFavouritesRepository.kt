package com.dontsaybojio.reisje.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.StationRef
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * Favourites stored with DataStore in `favourites.json`, in the shared data folder (the App Group
 * container on iOS), so the widgets in phase 6 can read the same list.
 *
 * The file is plain JSON ([StoredFavourites]), not a protobuf, so Swift can decode it too.
 * Every change updates [favourites] at once; a single writer then stores the newest list.
 * Writes that pile up are merged: only the latest list is written.
 */
class DataStoreFavouritesRepository(
    private val store: DataStore<StoredFavourites>,
    private val scope: CoroutineScope,
) : FavouritesRepository {

    private val state = MutableStateFlow<List<Favourite>>(emptyList())
    override val favourites: StateFlow<List<Favourite>> = state.asStateFlow()

    private val loaded = MutableStateFlow(false)
    override val ready: StateFlow<Boolean> = loaded.asStateFlow()

    /** Bumped on every change; [written] catches up once the change is on disk. */
    private val version = MutableStateFlow(0L)
    private val written = MutableStateFlow(0L)
    private val dirty = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch {
            val stored = runCatching { store.data.first() }.getOrDefault(StoredFavourites())
            // A change made before the file was read (there's none in the app: it waits for ready) wins.
            if (version.value == 0L) state.value = stored.toDomain()
            loaded.value = true
            for (signal in dirty) {
                val target = version.value
                val snapshot = state.value
                // A failed write keeps the list in memory; the next change tries again.
                runCatchingNonCancellation { store.updateData { StoredFavourites.from(snapshot) } }
                written.update { maxOf(it, target) }
            }
        }
    }

    override fun add(added: List<Favourite>) = change { FavouriteListOps.add(it, added) }

    override fun update(favourite: Favourite) = change { FavouriteListOps.update(it, favourite) }

    override fun reorder(ids: List<String>) = change { FavouriteListOps.reorder(it, ids) }

    override fun delete(id: String): RemovedFavourite? {
        var removed: RemovedFavourite? = null
        change { list -> FavouriteListOps.delete(list, id).also { removed = it.second }.first }
        return removed
    }

    override fun restore(removed: RemovedFavourite) = change { FavouriteListOps.restore(it, removed) }

    /** Suspends until every change made so far is stored. For tests. */
    suspend fun awaitWritten() {
        val target = version.value
        written.first { it >= target }
    }

    private fun change(transform: (List<Favourite>) -> List<Favourite>) {
        val before = state.value
        state.update(transform)
        if (state.value == before) return
        version.update { it + 1 }
        dirty.trySend(Unit)
    }

    companion object {
        const val FILE_NAME = "favourites.json"

        /** One per process: DataStore refuses a second active instance on the same file. */
        fun create(directory: String, scope: CoroutineScope): DataStoreFavouritesRepository =
            DataStoreFavouritesRepository(createStore("${directory.trimEnd('/')}/$FILE_NAME", scope), scope)

        internal fun createStore(path: String, scope: CoroutineScope): DataStore<StoredFavourites> = DataStoreFactory.create(
            storage = OkioStorage(FileSystem.SYSTEM, StoredFavouritesSerializer) { path.toPath() },
            // An unreadable file starts an empty list rather than crashing the app on every launch.
            corruptionHandler = ReplaceFileCorruptionHandler { StoredFavourites() },
            scope = scope,
        )
    }
}

/** `favourites.json`. Times as "HH:mm" and days as ISO names, so the widgets can read it without Kotlin. */
@Serializable
data class StoredFavourites(
    val version: Int = VERSION,
    val favourites: List<StoredFavourite> = emptyList(),
) {
    fun toDomain(): List<Favourite> = favourites.mapNotNull { it.toDomain() }

    companion object {
        const val VERSION = 1

        fun from(list: List<Favourite>) = StoredFavourites(VERSION, list.map(StoredFavourite::from))
    }
}

@Serializable
data class StoredFavourite(
    val id: String,
    val from: StoredStation,
    val to: StoredStation,
    val name: String = "",
    /** "blue", "orange", "green" or "ink". */
    val color: String,
    val onTop: StoredOnTop? = null,
) {
    /** Null for an entry this version can't read (a colour from a newer app, say): it's skipped, not fatal. */
    fun toDomain(): Favourite? {
        val colorId = FavouriteColorId.entries.firstOrNull { it.name.equals(color, ignoreCase = true) } ?: return null
        return Favourite(id, from.toDomain(), to.toDomain(), name, colorId, onTop?.toDomain())
    }

    companion object {
        fun from(f: Favourite) = StoredFavourite(
            id = f.id,
            from = StoredStation.from(f.from),
            to = StoredStation.from(f.to),
            name = f.name,
            color = f.color.name.lowercase(),
            onTop = f.onTop?.let(StoredOnTop::from),
        )
    }
}

@Serializable
data class StoredStation(
    val code: String,
    val name: String,
    /** "Amsterdam C." where space is tight (widgets, saved rows). */
    val shortName: String? = null,
) {
    fun toDomain() = StationRef(code, name, shortName)

    companion object {
        fun from(s: StationRef) = StoredStation(s.code, s.name, s.shortName)
    }
}

@Serializable
data class StoredOnTop(
    /** "MONDAY" … "SUNDAY". */
    val days: List<String>,
    /** "06:00" */
    val start: String,
    val end: String,
) {
    fun toDomain(): OnTopRule? = runCatching {
        OnTopRule(
            days = days.mapNotNull { d -> DayOfWeek.entries.firstOrNull { it.name == d } }.toSet(),
            start = LocalTime.parse(start),
            end = LocalTime.parse(end),
        )
    }.getOrNull()

    companion object {
        fun from(r: OnTopRule) = StoredOnTop(
            days = DayOfWeek.entries.filter { it in r.days }.map { it.name },
            start = r.start.hhmm(),
            end = r.end.hhmm(),
        )

        private fun LocalTime.hhmm() = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
    }
}

internal object StoredFavouritesSerializer : OkioSerializer<StoredFavourites> {
    override val defaultValue = StoredFavourites()

    override suspend fun readFrom(source: BufferedSource): StoredFavourites = try {
        ProxyNsApi.json.decodeFromString(StoredFavourites.serializer(), source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException("favourites.json is not readable", e)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("favourites.json is not readable", e)
    }

    override suspend fun writeTo(t: StoredFavourites, sink: BufferedSink) {
        sink.writeUtf8(storeJson.encodeToString(StoredFavourites.serializer(), t))
    }

    // Defaults are written out (the version, empty names) so the file is complete for Swift readers.
    private val storeJson = kotlinx.serialization.json.Json { encodeDefaults = true; explicitNulls = false }
}
