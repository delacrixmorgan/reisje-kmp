package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Departure
import com.dontsaybojio.reisje.domain.RouteKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** What a screen knows about one route's departures. */
data class RouteDepartures(
    /**
     * Direct, running trains: NS's first page as last sent, then later trains from earlier answers
     * (see [DepartureRepository.later]). The Countdown drops the ones that left.
     */
    val departures: List<Departure> = emptyList(),
    /** When [departures] were fetched; null if never. Drives "Updated …" and "times from 08:10". */
    val fetchedAt: Instant? = null,
    val refreshing: Boolean = false,
    /** The last attempt failed; [departures] may still be shown, as estimated. */
    val error: FetchError? = null,
    /** Failed attempts in a row; sets the back-off. */
    val failures: Int = 0,
    val lastAttemptAt: Instant? = null,
    /** How far the last first page reached; trains after it are from earlier answers. Null after a restart. */
    val freshUntil: Instant? = null,
) {
    /** The last train of NS's last first page: where a second page starts. */
    val lastFreshDeparture: Instant?
        get() = freshUntil?.let { until -> departures.map { it.plannedDeparture }.filter { it <= until }.maxOrNull() }
}

/**
 * Departures per route ([RouteKey]: favourites with the same stations share one), with an
 * in-memory and a file cache that both record when each result was fetched.
 *
 * - [observe] emits the cached result straight away, then refreshes every [RefreshPolicy.interval]
 *   **for as long as it is collected**. Collect it with `collectAsStateWithLifecycle`, so the loop
 *   runs only while a screen is visible.
 * - On errors the loop backs off ([RefreshPolicy.backoff]) and keeps the last good departures.
 * - [refresh] is pull-to-refresh: it fetches now and restarts the loop's timer.
 * - NS's first page is only 30 to 60 minutes of trains. [later] pages that follow on from it are kept
 *   too, so the times last longer without a connection; [fetchAhead] gets one before it's needed.
 *
 * Call [observe] from one thread (the main thread); everything else is safe from anywhere.
 */
class DepartureRepository(
    private val api: NsApi,
    private val store: FileStore,
    private val clock: Clock,
    /** Lives as long as the app; the per-route refresh loops run in it. */
    private val scope: CoroutineScope,
    /** "nl" or "en": the app's language, sent to NS. */
    private val language: () -> String,
    private val policy: RefreshPolicy = RefreshPolicy(),
    /** The web's [com.dontsaybojio.reisje.platform.wakeUps]: don't wait for the timer, or for the back-off if it was offline. */
    wakeUps: Flow<Unit> = emptyFlow(),
) {
    data class RefreshPolicy(
        val interval: Duration = 60.seconds,
        /** When a screen opens, cached results younger than this are shown without a fetch. */
        val freshOnOpen: Duration = 30.seconds,
        /** Wait after the 1st, 2nd, … failure in a row; the last value repeats. */
        val backoff: List<Duration> = listOf(15.seconds, 30.seconds, 1.minutes, 2.minutes, 5.minutes),
        /** [fetchAhead] asks for a second page when the known trains end sooner than this… */
        val wantedAhead: Duration = 45.minutes,
        /** …but at most this often per route, whether or not it worked. */
        val aheadEvery: Duration = 10.minutes,
    )

    private val holdersLock = Mutex()
    private val holders = mutableMapOf<RouteKey, Holder>()
    private val shared = mutableMapOf<RouteKey, SharedFlow<RouteDepartures>>()
    private val kicks = MutableSharedFlow<RouteKey>(extraBufferCapacity = 16)
    private val wokenAt = MutableStateFlow<Instant?>(null)
    private val fetchedRoutes = MutableSharedFlow<RouteKey>(extraBufferCapacity = 64)

    /** Each route whose departures were just fetched successfully, first page or later (the widget snapshot follows them). */
    val fetched: SharedFlow<RouteKey> = fetchedRoutes

    init {
        scope.launch { wakeUps.collect { wokenAt.value = clock.now() } }
    }

    private class Holder(initial: RouteDepartures) {
        val state = MutableStateFlow(initial)
        val fetchLock = Mutex()
        val saveLock = Mutex()
        val aheadLock = Mutex()
        var lastAheadAt: Instant? = null

        /** Set by [clear]: a fetch still under way must not write its file again. Guarded by [saveLock]. */
        var cleared = false
    }

    fun observe(route: RouteKey): Flow<RouteDepartures> = shared.getOrPut(route) {
        channelFlow {
            val holder = holder(route)
            launch { refreshLoop(route, holder) }
            holder.state.collect { send(it) }
        }.shareIn(scope, SharingStarted.WhileSubscribed(), replay = 1)
    }

    /** Fetches now (pull to refresh). The result also reaches every [observe] collector. */
    suspend fun refresh(route: RouteKey): RouteDepartures {
        val result = fetch(route, holder(route))
        kicks.tryEmit(route)
        return result
    }

    /** What is cached, from memory or file, without any network (widgets, background work). */
    suspend fun cached(route: RouteKey): RouteDepartures = holder(route).state.value

    /**
     * Deletes the cache files of routes that are no longer [favourites], such as station pairs only tried
     * in New favourite. A favourite's way back is kept: Reverse on Route shows it.
     */
    suspend fun deleteUnused(favourites: Collection<RouteKey>) {
        // No favourites can also mean they couldn't be read.
        if (favourites.isEmpty()) return
        val used = favourites.flatMap { listOf(fileName(it), fileName(it.reversed())) }.toSet()
        store.names().filter { it.startsWith(FILE_PREFIX) && it.endsWith(FILE_SUFFIX) && it !in used }.forEach { store.delete(it) }
    }

    /** The same for the stored [favourites], once they are read. A file that can't be deleted waits for the next start. */
    suspend fun deleteUnused(favourites: FavouritesRepository) {
        favourites.ready.first { it }
        runCatchingNonCancellation { deleteUnused(favourites.favourites.value.map { it.route }) }
    }

    /**
     * Forgets every route's trains, in memory and on disk (Reset app). Call it from the thread [observe]
     * is called from; the returned job deletes the files. Screens still observing a route keep what
     * they show, but nothing of it is stored any more.
     */
    fun clear(): Job {
        shared.clear()
        return scope.launch {
            holdersLock.withLock {
                holders.values.forEach { holder -> holder.saveLock.withLock { holder.cleared = true } }
                holders.clear()
                store.names().filter { it.startsWith(FILE_PREFIX) }.forEach { store.delete(it) }
            }
        }
    }

    /**
     * "Show later trains": direct trains leaving after [after], one page.
     * Throws on failure; the caller shows the error.
     *
     * A page that follows on from the known trains is cached with them. Any other page (a weekday
     * morning, for the direct-trains check) isn't: the list would have a hole in it.
     */
    suspend fun later(route: RouteKey, after: Instant): List<Departure> {
        val response = api.trips(route.from, route.to, language(), dateTime = after)
        val page = response.toDepartures().filter { it.plannedDeparture > after }
        keep(route, after, page, pageUntil = response.coversUntil())
        return page
    }

    /**
     * Gets a second page if the known trains run out within [RefreshPolicy.wantedAhead], so they last
     * longer if the connection goes. Call it after each fetch; it does nothing unless the first page is
     * fresh, and asks at most every [RefreshPolicy.aheadEvery]. A failure is silent: nothing shown depends on it.
     */
    suspend fun fetchAhead(route: RouteKey) {
        val holder = holder(route)
        if (!holder.aheadLock.tryLock()) return
        try {
            val now = clock.now()
            val s = holder.state.value
            if (s.error != null || s.fetchedAt?.isWithin(policy.interval, now) != true) return
            val after = s.lastFreshDeparture ?: return
            if (s.departures.maxOf { it.plannedDeparture } - now >= policy.wantedAhead) return
            if (holder.lastAheadAt?.isWithin(policy.aheadEvery, now) == true) return
            holder.lastAheadAt = now
            runCatchingNonCancellation { later(route, after) }
        } finally {
            holder.aheadLock.unlock()
        }
    }

    /** Adds a [later] page to the known trains, if it follows on from them. It replaces what it covers. */
    private suspend fun keep(route: RouteKey, after: Instant, page: List<Departure>, pageUntil: Instant?) {
        val holder = holder(route)
        var kept = false
        holder.state.update { s ->
            val knownUntil = listOfNotNull(s.freshUntil, s.departures.maxOfOrNull { it.plannedDeparture }).maxOrNull()
            kept = s.fetchedAt != null && knownUntil != null && after <= knownUntil
            if (!kept) return@update s
            val before = s.departures.filter { it.plannedDeparture <= after }
            // Nothing after [after] in NS's answer: nothing known from before still holds there.
            val beyond = if (pageUntil == null || pageUntil <= after) emptyList() else s.departures.filter { it.plannedDeparture > pageUntil }
            s.copy(departures = (before + page + beyond).take(MAX_TRAINS))
        }
        if (!kept) return
        save(route, holder)
        fetchedRoutes.tryEmit(route)
    }

    private suspend fun refreshLoop(route: RouteKey, holder: Holder) {
        var opening = true
        while (true) {
            val woken = wokenAt.value
            val wait = nextWait(holder.state.value, opening, woken)
            opening = false
            if (wait > Duration.ZERO) {
                // A pull-to-refresh elsewhere restarts the timer instead of adding a fetch. Waking up looks again too.
                val kicked = withTimeoutOrNull(wait) { merge(kicks.filter { it == route }, wokenAt.filter { it != woken }).first() }
                if (kicked != null) continue
            }
            fetch(route, holder)
        }
    }

    /** Zero: fetch now. Also when the last fetch or attempt is still to come: the phone's clock was moved back. */
    private fun nextWait(s: RouteDepartures, opening: Boolean, woken: Instant?): Duration {
        val now = clock.now()
        fun Instant.isBeforeWaking() = woken != null && this < woken
        if (s.failures > 0 && s.lastAttemptAt != null) {
            // The connection may be back. A server that answered with an error still gets its rest.
            if (s.error == FetchError.Offline && s.lastAttemptAt.isBeforeWaking()) return Duration.ZERO
            val backoff = policy.backoff[(s.failures - 1).coerceAtMost(policy.backoff.lastIndex)]
            return if (s.lastAttemptAt.isWithin(backoff, now)) backoff - (now - s.lastAttemptAt) else Duration.ZERO
        }
        val fetchedAt = s.fetchedAt ?: return Duration.ZERO
        val fresh = fetchedAt.isWithin(if (opening || fetchedAt.isBeforeWaking()) policy.freshOnOpen else policy.interval, now)
        return if (fresh) policy.interval - (now - fetchedAt) else Duration.ZERO
    }

    private suspend fun fetch(route: RouteKey, holder: Holder): RouteDepartures = holder.fetchLock.withLock {
        holder.state.update { it.copy(refreshing = true) }
        try {
            val result = runCatchingNonCancellation {
                val response = api.trips(route.from, route.to, language())
                response.toDepartures() to response.coversUntil()
            }
            val now = clock.now()
            result
                .onSuccess { (departures, until) ->
                    holder.state.update { s ->
                        val beyond = if (until == null) emptyList() else s.departures.filter { it.plannedDeparture > until }
                        RouteDepartures((departures + beyond).take(MAX_TRAINS), fetchedAt = now, lastAttemptAt = now, freshUntil = until)
                    }
                    save(route, holder)
                    fetchedRoutes.tryEmit(route)
                }
                .onFailure { e ->
                    holder.state.update {
                        it.copy(error = e.toFetchError(), failures = it.failures + 1, lastAttemptAt = now)
                    }
                }
        } finally {
            holder.state.update { it.copy(refreshing = false) }
        }
        holder.state.value
    }

    private suspend fun holder(route: RouteKey): Holder = holdersLock.withLock {
        holders.getOrPut(route) { Holder(load(route) ?: RouteDepartures()) }
    }

    private suspend fun load(route: RouteKey): RouteDepartures? {
        val text = store.read(fileName(route)) ?: return null
        val file = runCatching { ProxyNsApi.json.decodeFromString(CachedDeparturesFile.serializer(), text) }.getOrNull()
            ?.takeIf { it.version == CachedDeparturesFile.VERSION }
            ?: return null
        return RouteDepartures(
            departures = file.departures.map { it.toDomain() },
            fetchedAt = Instant.fromEpochSeconds(file.fetchedAtEpochSeconds),
        )
    }

    /** Writes what is known now, one write at a time. A failed write only loses the cache for the next launch. */
    private suspend fun save(route: RouteKey, holder: Holder) = holder.saveLock.withLock {
        if (holder.cleared) return@withLock
        val s = holder.state.value
        val file = CachedDeparturesFile(
            version = CachedDeparturesFile.VERSION,
            from = route.from,
            to = route.to,
            fetchedAtEpochSeconds = (s.fetchedAt ?: return@withLock).epochSeconds,
            departures = s.departures.map { CachedDeparture.of(it) },
        )
        runCatchingNonCancellation {
            store.write(fileName(route), ProxyNsApi.json.encodeToString(CachedDeparturesFile.serializer(), file))
        }
        Unit
    }

    companion object {
        /** A few hours on a busy route; keeps the file small however often "Show later trains" is tapped. */
        const val MAX_TRAINS = 24

        private const val FILE_PREFIX = "departures-"
        private const val FILE_SUFFIX = ".json"

        fun fileName(route: RouteKey) = "$FILE_PREFIX${route.id}$FILE_SUFFIX"
    }
}

/** The departure cache file. Epoch seconds, like [com.dontsaybojio.reisje.domain.WidgetSnapshot]. */
@Serializable
internal data class CachedDeparturesFile(
    val version: Int,
    val from: String,
    val to: String,
    val fetchedAtEpochSeconds: Long,
    val departures: List<CachedDeparture>,
) {
    companion object {
        const val VERSION = 1
    }
}

@Serializable
internal data class CachedDeparture(
    val plannedDeparture: Long,
    val actualDeparture: Long? = null,
    val plannedArrival: Long,
    val actualArrival: Long? = null,
    val rideMinutes: Int,
    val trainType: String,
    val track: String? = null,
) {
    fun toDomain() = Departure(
        plannedDeparture = Instant.fromEpochSeconds(plannedDeparture),
        actualDeparture = actualDeparture?.let(Instant::fromEpochSeconds),
        plannedArrival = Instant.fromEpochSeconds(plannedArrival),
        actualArrival = actualArrival?.let(Instant::fromEpochSeconds),
        rideMinutes = rideMinutes,
        trainType = trainType,
        track = track,
    )

    companion object {
        fun of(d: Departure) = CachedDeparture(
            plannedDeparture = d.plannedDeparture.epochSeconds,
            actualDeparture = d.actualDeparture?.epochSeconds,
            plannedArrival = d.plannedArrival.epochSeconds,
            actualArrival = d.actualArrival?.epochSeconds,
            rideMinutes = d.rideMinutes,
            trainType = d.trainType,
            track = d.track,
        )
    }
}
