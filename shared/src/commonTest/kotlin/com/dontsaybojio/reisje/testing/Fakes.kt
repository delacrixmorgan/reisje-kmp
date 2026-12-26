@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.testing

import kotlinx.coroutines.ExperimentalCoroutinesApi

import com.dontsaybojio.reisje.data.FileStore
import com.dontsaybojio.reisje.data.NsApi
import com.dontsaybojio.reisje.data.ProxyNsApi
import com.dontsaybojio.reisje.data.StationsResponseDto
import com.dontsaybojio.reisje.data.TripsResponseDto
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.Departure
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.toInstant
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** "2026-12-21T08:12" or "2026-12-21T08:12:40", read as Amsterdam local time. */
fun ams(local: String): Instant = LocalDateTime.parse(local).toInstant(Amsterdam, TransitionHandler.FIND_EARLIEST_VALID_TIME)

/** A direct train; [delayMinutes] moves the actual departure. */
fun train(planned: String, delayMinutes: Int = 0, ride: Int = 11, type: String = "IC"): Departure {
    val dep = ams(planned)
    return Departure(
        plannedDeparture = dep,
        actualDeparture = if (delayMinutes != 0) dep + delayMinutes.minutes else null,
        plannedArrival = dep + ride.minutes,
        actualArrival = null,
        rideMinutes = ride,
        trainType = type,
        track = "4",
    )
}

/** A clock that follows the test scheduler's virtual time, starting at [start]. */
class VirtualClock(private val start: Instant, private val scheduler: TestCoroutineScheduler) : Clock {
    /** The phone's clock was changed by this much. */
    var changed = Duration.ZERO
    override fun now(): Instant = start + scheduler.currentTime.milliseconds + changed
}

class InMemoryFileStore : FileStore {
    val files = mutableMapOf<String, String>()
    var failWrites = false
    override suspend fun read(name: String): String? = files[name]
    override suspend fun write(name: String, text: String) {
        if (failWrites) throw IllegalStateException("disk full")
        files[name] = text
    }
    override suspend fun delete(name: String) { files.remove(name) }
    override suspend fun names(): List<String> = files.keys.toList()
}

/** Answers from a queue of results; records every call. */
class FakeNsApi : NsApi {
    data class TripsCall(val from: String, val to: String, val lang: String, val dateTime: Instant?)

    val tripsCalls = mutableListOf<TripsCall>()
    var stationsCalls = 0

    /** Each call takes the next result; the last one repeats. */
    val tripsResults = ArrayDeque<Result<TripsResponseDto>>()

    /** Per route ("ZD" to "ASD"), answered before [tripsResults]. */
    val tripsByRoute = mutableMapOf<Pair<String, String>, Result<TripsResponseDto>>()

    /** When set, answers every call with a `dateTime` (later trains), before the others. */
    var laterResult: Result<TripsResponseDto>? = null
    var stationsResult: Result<StationsResponseDto> = Result.success(ProxyNsApi.json.decodeFromString(STATIONS_FIXTURE))

    override suspend fun trips(fromStation: String, toStation: String, lang: String, dateTime: Instant?): TripsResponseDto {
        tripsCalls += TripsCall(fromStation, toStation, lang, dateTime)
        if (dateTime != null) laterResult?.let { return it.getOrThrow() }
        tripsByRoute[fromStation to toStation]?.let { return it.getOrThrow() }
        val next = if (tripsResults.size > 1) tripsResults.removeFirst() else tripsResults.firstOrNull()
        return (next ?: error("no trips result queued")).getOrThrow()
    }

    override suspend fun stations(): StationsResponseDto {
        stationsCalls++
        return stationsResult.getOrThrow()
    }
}

/** A phone location: allowed or not, and what a reading returns. Counts readings. */
class FakeLocation(
    var allowed: Boolean = true,
    var fix: com.dontsaybojio.reisje.platform.GeoFix? = null,
) : com.dontsaybojio.reisje.platform.LocationProvider {
    var readings = 0
    override fun isAllowed(): Boolean = allowed
    override suspend fun currentLocation(): com.dontsaybojio.reisje.platform.GeoFix? {
        readings++
        return if (allowed) fix else null
    }
}
