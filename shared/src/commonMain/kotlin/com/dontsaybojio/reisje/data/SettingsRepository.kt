package com.dontsaybojio.reisje.data

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path.Companion.toPath

/** App settings that aren't favourites. Stored as `settings.json` next to `favourites.json`. */
@Serializable
data class AppSettings(
    val version: Int = VERSION,
    /** Welcome and Nearest station have been seen (or skipped): the app opens on Home from now on. */
    val firstLaunchDone: Boolean = false,
) {
    companion object {
        const val VERSION = 1
    }
}

interface SettingsRepository {
    val settings: StateFlow<AppSettings>

    /** False until the stored settings have been read. */
    val ready: StateFlow<Boolean>

    /** Applies [transform] at once in memory, then stores the result. */
    fun update(transform: (AppSettings) -> AppSettings)
}

/** For tests and the gallery. */
class InMemorySettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)
    override val settings: StateFlow<AppSettings> = state.asStateFlow()
    override val ready: StateFlow<Boolean> = MutableStateFlow(true)
    override fun update(transform: (AppSettings) -> AppSettings) = state.update(transform)
}

/**
 * Settings stored with DataStore as plain JSON, in the shared data folder (the App Group container on
 * iOS). Changes are rare, so each one is written straight away; DataStore runs the writes in order.
 * An unreadable file starts from the defaults rather than crashing on every launch.
 */
class DataStoreSettingsRepository(
    private val store: DataStore<AppSettings>,
    private val scope: CoroutineScope,
) : SettingsRepository {

    private val state = MutableStateFlow(AppSettings())
    override val settings: StateFlow<AppSettings> = state.asStateFlow()

    private val loaded = MutableStateFlow(false)
    override val ready: StateFlow<Boolean> = loaded.asStateFlow()

    private var changedBeforeLoad = false

    init {
        scope.launch {
            val stored = runCatching { store.data.first() }.getOrDefault(AppSettings())
            if (!changedBeforeLoad) state.value = stored
            loaded.value = true
        }
    }

    override fun update(transform: (AppSettings) -> AppSettings) {
        if (!loaded.value) changedBeforeLoad = true
        state.update(transform)
        val snapshot = state.value
        // A failed write keeps the value in memory for this run; the next change tries again.
        scope.launch { runCatchingNonCancellation { store.updateData { snapshot } } }
    }

    /** Suspends until the stored file matches what's in memory. For tests. */
    suspend fun awaitWritten() {
        store.data.first { it == state.value }
    }

    companion object {
        const val FILE_NAME = "settings.json"

        /** One per process: DataStore refuses a second active instance on the same file. */
        fun create(directory: String, scope: CoroutineScope): DataStoreSettingsRepository = DataStoreSettingsRepository(
            DataStoreFactory.create(
                storage = OkioStorage(FileSystem.SYSTEM, AppSettingsSerializer) { "${directory.trimEnd('/')}/$FILE_NAME".toPath() },
                corruptionHandler = ReplaceFileCorruptionHandler { AppSettings() },
                scope = scope,
            ),
            scope,
        )
    }
}

internal object AppSettingsSerializer : OkioSerializer<AppSettings> {
    override val defaultValue = AppSettings()

    override suspend fun readFrom(source: BufferedSource): AppSettings = try {
        ProxyNsApi.json.decodeFromString(AppSettings.serializer(), source.readUtf8())
    } catch (e: SerializationException) {
        throw CorruptionException("settings.json is unreadable", e)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("settings.json is unreadable", e)
    }

    override suspend fun writeTo(t: AppSettings, sink: BufferedSink) {
        sink.writeUtf8(storeJson.encodeToString(AppSettings.serializer(), t))
    }

    // Defaults are written out, so the file says what it holds (and its version).
    private val storeJson = kotlinx.serialization.json.Json { encodeDefaults = true }
}
