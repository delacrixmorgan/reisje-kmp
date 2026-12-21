package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Departure
import com.dontsaybojio.reisje.domain.RouteKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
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
    /** Direct, running trains as NS last sent them; the Countdown drops the ones that left. */
    val departures: List<Departure> = emptyList(),
    /** When [departures] were fetched; null if never. Drives "Updated …" and "times from 08:10". */
    val fetchedAt: Instant? = null,
    val refreshing: Boolean = false,
    /** The last attempt failed; [departures] may still be shown, as estimated. */
    val error: FetchError? = null,
    /** Failed attempts in a row; sets the back-off. */
    val failures: Int = 0,
    val lastAttemptAt: Instant? = null,
)

/**
 * Departures per route ([RouteKey]: favourites with the same stations share one), with an
 * in-memory and a file cache that both record when each result was fetched.
 *
 * - [observe] emits the cached result straight away, then refreshes every [RefreshPolicy.interval]
 *   **for as long as it is collected**. Collect it with `collectAsStateWithLifecycle`, so the loop
 *   runs only while a screen is visible.
 * - On errors the loop backs off ([RefreshPolicy.backoff]) and keeps the last good departures.
 * - [refresh] is pull-to-refresh: it fetches now and restarts the loop's timer.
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
) {
    data class RefreshPolicy(
        val interval: Duration = 60.seconds,
        /** When a screen opens, cached results younger than this are shown without a fetch. */
        val freshOnOpen: Duration = 30.seconds,
        /** Wait after the 1st, 2nd, … failure in a row; the last value repeats. */
        val backoff: List<Duration> = listOf(15.seconds, 30.seconds, 1.minutes, 2.minutes, 5.minutes),
    )

    private val holdersLock = Mutex()
    private val holders = mutableMapOf<RouteKey, Holder>()
    private val shared = mutableMapOf<RouteKey, SharedFlow<RouteDepartures>>()
    private val kicks = MutableSharedFlow<RouteKey>(extraBufferCapacity = 16)
    private val fetchedRoutes = MutableSharedFlow<RouteKey>(extraBufferCapacity = 64)

    /** Each route whose departures were just fetched successfully (the widget snapshot follows them). */
    val fetched: SharedFlow<RouteKey> = fetchedRoutes

    private class Holder(initial: RouteDepartures) {
        val state = MutableStateFlow(initial)
        val fetchLock = Mutex()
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
     * "Show later trains": direct trains leaving after [after], one page, not cached.
     * Throws on failure; the caller shows the error.
     */
    suspend fun later(route: RouteKey, after: Instant): List<Departure> =
        api.trips(route.from, route.to, language(), dateTime = after)
            .toDepartures()
            .filter { it.plannedDeparture > after }

    private suspend fun refreshLoop(route: RouteKey, holder: Holder) {
        var opening = true
        while (true) {
            val wait = nextWait(holder.state.value, opening)
            opening = false
            if (wait > Duration.ZERO) {
                // A pull-to-refresh elsewhere restarts the timer instead of adding a fetch.
                val kicked = withTimeoutOrNull(wait) { kicks.first { it == route } }
                if (kicked != null) continue
            }
            fetch(route, holder)
        }
    }

    private fun nextWait(s: RouteDepartures, opening: Boolean): Duration {
        val now = clock.now()
        if (s.failures > 0 && s.lastAttemptAt != null) {
            val backoff = policy.backoff[(s.failures - 1).coerceAtMost(policy.backoff.lastIndex)]
            return backoff - (now - s.lastAttemptAt)
        }
        val fetchedAt = s.fetchedAt ?: return Duration.ZERO
        val age = now - fetchedAt
        return if (opening && age >= policy.freshOnOpen) Duration.ZERO else policy.interval - age
    }

    private suspend fun fetch(route: RouteKey, holder: Holder): RouteDepartures = holder.fetchLock.withLock {
        holder.state.update { it.copy(refreshing = true) }
        try {
            val result = runCatchingNonCancellation { api.trips(route.from, route.to, language()).toDepartures() }
            val now = clock.now()
            result
                .onSuccess { departures ->
                    holder.state.value = RouteDepartures(departures, fetchedAt = now, lastAttemptAt = now)
                    // A failed write only loses the cache for the next launch.
                    runCatchingNonCancellation { save(route, departures, now) }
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

    private suspend fun save(route: RouteKey, departures: List<Departure>, fetchedAt: Instant) {
        val file = CachedDeparturesFile(
            version = CachedDeparturesFile.VERSION,
            from = route.from,
            to = route.to,
            fetchedAtEpochSeconds = fetchedAt.epochSeconds,
            departures = departures.map { CachedDeparture.of(it) },
        )
        store.write(fileName(route), ProxyNsApi.json.encodeToString(CachedDeparturesFile.serializer(), file))
    }

    companion object {
        fun fileName(route: RouteKey) = "departures-${route.id}.json"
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
