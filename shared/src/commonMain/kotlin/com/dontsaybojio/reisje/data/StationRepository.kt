package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.NearbyStation
import com.dontsaybojio.reisje.domain.NearestStation
import com.dontsaybojio.reisje.domain.Station
import com.dontsaybojio.reisje.domain.StationSearch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/**
 * NS's full station list, downloaded once and kept for a week (PLAN.md: "Download the full list
 * once, cache it for a week, search locally"). Search and nearest-station run on the device.
 *
 * - A list younger than [maxAge] is used without asking the network.
 * - An older list is refreshed; if that fails, the old list is still used, and the download isn't
 *   tried again for [retryAfterFailure] (so searching offline doesn't wait on the network per keystroke).
 * - Only with no list at all does a failed download throw.
 */
class StationRepository(
    private val api: NsApi,
    private val store: FileStore,
    private val clock: Clock,
    private val maxAge: Duration = 7.days,
    private val retryAfterFailure: Duration = 1.hours,
) {
    private val mutex = Mutex()
    private var memory: CachedStations? = null
    private var failedAt: Instant? = null

    suspend fun stations(): List<Station> = mutex.withLock {
        val cached = memory ?: loadFile()?.also { memory = it }
        val now = clock.now()
        if (cached != null) {
            if (cached.fetchedAt.isWithin(maxAge, now)) return cached.stations
            if (failedAt?.isWithin(retryAfterFailure, now) == true) return cached.stations
        }

        val fresh = try {
            CachedStations(now, api.stations().payload.map { it.toStation() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failedAt = now
            return cached?.stations ?: throw e
        }
        memory = fresh
        failedAt = null
        // A failed write only costs a download next launch; the fresh list is still used.
        runCatchingNonCancellation {
            store.write(FILE_NAME, ProxyNsApi.json.encodeToString(CachedStationsFile.serializer(), fresh.toFile()))
        }
        fresh.stations
    }

    suspend fun search(query: String, limit: Int = 20): List<Station> = StationSearch.search(stations(), query, limit)

    suspend fun nearest(lat: Double, lng: Double): NearbyStation? = NearestStation.find(stations(), lat, lng)

    suspend fun byCode(code: String): Station? = stations().firstOrNull { it.code.equals(code, ignoreCase = true) }

    /** Forgets the list, on disk too (Reset app). Waits for a download that is already running. */
    suspend fun clear() = mutex.withLock {
        memory = null
        failedAt = null
        store.delete(FILE_NAME)
    }

    private suspend fun loadFile(): CachedStations? = store.read(FILE_NAME)?.let { text ->
        runCatching { ProxyNsApi.json.decodeFromString(CachedStationsFile.serializer(), text) }
            .getOrNull()
            ?.takeIf { it.version == CachedStationsFile.VERSION && it.stations.isNotEmpty() }
            ?.let { CachedStations(Instant.fromEpochSeconds(it.fetchedAtEpochSeconds), it.stations) }
    }

    private class CachedStations(val fetchedAt: Instant, val stations: List<Station>) {
        fun toFile() = CachedStationsFile(CachedStationsFile.VERSION, fetchedAt.epochSeconds, stations)
    }

    companion object {
        const val FILE_NAME = "stations.json"
    }
}

@Serializable
internal data class CachedStationsFile(val version: Int, val fetchedAtEpochSeconds: Long, val stations: List<Station>) {
    companion object {
        const val VERSION = 1
    }
}

internal fun StationDto.toStation() = Station(
    code = code,
    name = namen.lang,
    mediumName = namen.middel,
    country = land,
    lat = lat,
    lng = lng,
    synonyms = synoniemen,
    importance = when (stationType) {
        "MEGA_STATION" -> 0
        "KNOOPPUNT_INTERCITY_STATION" -> 1
        "INTERCITY_STATION" -> 2
        "KNOOPPUNT_SNELTREIN_STATION" -> 3
        "SNELTREIN_STATION" -> 4
        "KNOOPPUNT_STOPTREIN_STATION" -> 5
        "STOPTREIN_STATION" -> 6
        "FACULTATIEF_STATION" -> 7
        else -> 8
    },
)
