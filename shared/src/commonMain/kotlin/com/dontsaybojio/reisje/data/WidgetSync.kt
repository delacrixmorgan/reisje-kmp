package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.WidgetCountdown
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.platform.WidgetBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Keeps `widget-snapshot.json` in step with the app (PLAN.md phase 6, "Shared cache").
 *
 * - [start]: rewrites the snapshot whenever the favourites change (new, edited, reordered,
 *   deleted, undone), the language does, or a route's departures are fetched, then asks the host to redraw its widgets.
 *   Before that, it clears departure files no favourite uses any more ([DepartureRepository.deleteUnused]).
 * - [refresh]: background work (Android's WorkManager, the debug menu) fetches the routes itself:
 *   NS's first page, plus a second page from its last train, so a widget has about an hour of trains.
 *
 * The app's own fetches mostly bring the first page (about half an hour). They replace what they
 * cover; trains from an earlier second page are kept after them ([WidgetCountdown.merge]).
 */
class WidgetSync(
    private val favourites: FavouritesRepository,
    private val settings: SettingsRepository,
    private val departures: DepartureRepository,
    private val store: FileStore,
    private val bridge: WidgetBridge,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val debounce: Duration = 500.milliseconds,
) {
    private data class Known(val fetchedAt: Instant?, val items: List<WidgetSnapshot.Item>)

    private val lock = Mutex()

    /** The most complete list per route ([com.dontsaybojio.reisje.domain.RouteKey.id]); loaded from the last snapshot. */
    private var known: MutableMap<String, Known>? = null
    private var lastWritten: Contents? = null

    /** What makes the file worth writing again; the time it was written doesn't. */
    private data class Contents(val routes: List<WidgetSnapshot.Route>, val language: String?)

    private val WidgetSnapshot.contents get() = Contents(routes, language)

    private var started = false

    @OptIn(FlowPreview::class)
    fun start() {
        if (started) return
        started = true
        scope.launch {
            // This waits for the stored favourites too. An empty list written before that would make every widget say "deleted".
            departures.deleteUnused(favourites)
            merge(favourites.favourites.map { }, settings.settings.map { it.language }.distinctUntilChanged().map { }, departures.fetched.map { })
                .debounce(debounce)
                .collect { runCatchingNonCancellation { write() } }
        }
    }

    /** Builds the snapshot from what is known now and writes it if anything changed. */
    suspend fun write(): WidgetSnapshot = lock.withLock { writeLocked() }

    /** Writes the snapshot from scratch, without the trains known so far (Reset app: clear the favourites first). */
    suspend fun restart() {
        lock.withLock {
            known = mutableMapOf()
            lastWritten = null
            writeLocked()
        }
    }

    /**
     * Fetches [favouriteIds] (every favourite when null) and writes the snapshot. Returns how many
     * routes could not be fetched; their last known trains stay in the snapshot.
     */
    suspend fun refresh(favouriteIds: Collection<String>? = null): Int {
        favourites.ready.first { it }
        val routes = favourites.favourites.value
            .filter { favouriteIds == null || it.id in favouriteIds }
            .map { it.route }
            .distinct()
        var failures = 0
        for (route in routes) {
            val first = departures.refresh(route)
            if (first.error != null) {
                failures++
                continue
            }
            // Only what NS just sent: the later trains it keeps from before are what page 2 is there to renew.
            val after = first.lastFreshDeparture
            val page1 = first.departures.filter { after != null && it.plannedDeparture <= after }.map(WidgetSnapshot.Item::of)
            val page2 = if (after == null) {
                emptyList()
            } else {
                // A missing second page only shortens how far ahead the widget can count.
                runCatchingNonCancellation { departures.later(route, after) }.getOrElse { emptyList() }.map(WidgetSnapshot.Item::of)
            }
            lock.withLock {
                knownLocked()[route.id] = Known(first.fetchedAt ?: clock.now(), WidgetCountdown.merge(page1, page2))
            }
        }
        write()
        return failures
    }

    private suspend fun writeLocked(): WidgetSnapshot {
        settings.ready.first { it }
        val known = knownLocked()
        val now = clock.now()
        val routes = favourites.favourites.value.map { favourite ->
            val key = favourite.route.id
            val best = best(known[key], departures.cached(favourite.route), now)
            val pruned = best.copy(items = WidgetCountdown.prune(best.items, now).sortedBy { it.departureEpochSeconds }.take(MAX_TRAINS))
            known[key] = pruned
            favourite.toWidgetRoute(pruned)
        }
        val snapshot = WidgetSnapshot(writtenAtEpochSeconds = now.epochSeconds, routes = routes, language = settings.settings.value.language?.tag)
        if (snapshot.contents != lastWritten) {
            store.write(WidgetSnapshot.FILE_NAME, WidgetSnapshot.encode(snapshot))
            lastWritten = snapshot.contents
            bridge.reloadWidgets()
        }
        return snapshot
    }

    /**
     * The newer list wins where the two overlap; the older one may add trains after it. A known list from
     * the future (the phone's clock was moved back) doesn't count as newer.
     */
    private fun best(known: Known?, cached: RouteDepartures, now: Instant): Known {
        val fresh = cached.fetchedAt?.let { Known(it, cached.departures.map(WidgetSnapshot.Item::of)) }
        val knownAt = known?.fetchedAt
        return when {
            fresh == null -> known ?: Known(null, emptyList())
            knownAt == null -> fresh
            fresh.fetchedAt!! >= knownAt || knownAt > now -> {
                // A train the fresh answer covers but doesn't list was cancelled: don't bring it back.
                val until = cached.freshUntil?.epochSeconds ?: Long.MIN_VALUE
                Known(fresh.fetchedAt, WidgetCountdown.merge(fresh.items, known.items.filter { it.plannedEpochSeconds > until }))
            }
            else -> Known(knownAt, WidgetCountdown.merge(known.items, fresh.items))
        }
    }

    private suspend fun knownLocked(): MutableMap<String, Known> = known ?: run {
        val previous = WidgetSnapshot.decode(store.read(WidgetSnapshot.FILE_NAME))
        lastWritten = previous?.contents
        previous?.routes.orEmpty()
            .associate { "${it.fromCode}-${it.toCode}" to Known(it.fetchedAtEpochSeconds?.let(Instant::fromEpochSeconds), it.departures) }
            .toMutableMap()
            .also { known = it }
    }

    private fun Favourite.toWidgetRoute(k: Known) = WidgetSnapshot.Route(
        id = id,
        fromCode = from.code,
        toCode = to.code,
        from = from.compactName,
        to = to.compactName,
        name = name,
        color = color.name.lowercase(),
        fetchedAtEpochSeconds = k.fetchedAt?.epochSeconds,
        departures = k.items,
    )

    companion object {
        /** More than two pages ever hold; keeps the file small. */
        const val MAX_TRAINS = 16
    }
}
