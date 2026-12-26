package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.NearestStation
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.platform.LocationProvider
import com.dontsaybojio.reisje.presentation.NearestStationSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * New favourite's "Nearest": the phone's location, matched against NS's station list on the device.
 * The location is used for this lookup only: it isn't stored or sent anywhere.
 *
 * A lookup runs in [scope], so one started early (just after "Use my location") carries on and is
 * picked up by New favourite. A station found is reused for [reuseFor]; a miss isn't, so the next
 * New favourite tries again.
 */
class LocationNearestStation(
    private val location: LocationProvider,
    private val stations: StationRepository,
    private val clock: Clock,
    private val scope: CoroutineScope,
    private val reuseFor: Duration = 2.minutes,
) : NearestStationSource {

    private val mutex = Mutex()
    private var running: Deferred<StationRef?>? = null
    private var found: Pair<Instant, StationRef>? = null

    override suspend fun nearest(): StationRef? {
        if (!location.isAllowed()) return null
        val lookup = mutex.withLock {
            found?.let { (at, station) -> if (at.isWithin(reuseFor, clock.now())) return station }
            running?.takeIf { it.isActive } ?: scope.async { lookUp() }.also { running = it }
        }
        return lookup.await()
    }

    override suspend fun forget() = mutex.withLock {
        running?.cancel()
        running = null
        found = null
    }

    private suspend fun lookUp(): StationRef? = runCatchingNonCancellation {
        val fix = location.currentLocation() ?: return@runCatchingNonCancellation null
        NearestStation.suggest(stations.stations(), fix.lat, fix.lng, fix.accuracyMeters)?.station?.ref
    }.getOrNull()?.also { station -> mutex.withLock { found = clock.now() to station } }
}
