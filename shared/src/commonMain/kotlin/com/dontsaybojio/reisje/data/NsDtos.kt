package com.dontsaybojio.reisje.data

import kotlinx.serialization.Serializable

/**
 * Subset of the NS Reisinformatie `/v3/trips` response we rely on.
 * Field names verified against a live ZD → ASD response on 2026-12-20 (phase 0 spike).
 * Unknown fields are ignored; see [ProxyNsApi.json].
 */
@Serializable
data class TripsResponseDto(
    val trips: List<TripDto> = emptyList(),
    /** Opaque token NS returns for "later trips"; an alternative to paging with `dateTime=`. */
    val scrollRequestForwardContext: String? = null,
)

@Serializable
data class TripDto(
    val uid: String,
    val plannedDurationInMinutes: Int? = null,
    val actualDurationInMinutes: Int? = null,
    val transfers: Int = 0,
    /** NORMAL, CANCELLED, ALTERNATIVE_TRANSPORT, DISRUPTION, MAINTENANCE, UNCERTAIN, … */
    val status: String = "NORMAL",
    val legs: List<LegDto> = emptyList(),
)

@Serializable
data class LegDto(
    val cancelled: Boolean = false,
    val partCancelled: Boolean = false,
    val direction: String? = null,
    val origin: StopDto,
    val destination: StopDto,
    val product: ProductDto? = null,
)

@Serializable
data class StopDto(
    val name: String,
    val stationCode: String? = null,
    /** e.g. "2026-12-20T14:20:00+0100" (offset without a colon). */
    val plannedDateTime: String? = null,
    val actualDateTime: String? = null,
    val plannedTrack: String? = null,
    val actualTrack: String? = null,
)

@Serializable
data class ProductDto(
    /** "IC", "SPR", … */
    val categoryCode: String? = null,
    val shortCategoryName: String? = null,
    val longCategoryName: String? = null,
)

/**
 * `/v2/stations`. Field names verified against the live response on 2026-12-20:
 * 785 stations, 397 of them in the Netherlands (`land` = "NL").
 */
@Serializable
data class StationsResponseDto(
    val payload: List<StationDto> = emptyList(),
)

@Serializable
data class StationDto(
    val code: String,
    val namen: StationNamesDto,
    val land: String = "",
    val lat: Double? = null,
    val lng: Double? = null,
    /** e.g. ASD: ["Amsterdam CS", "Amsterdam"]; HT: ["Den Bosch", "Hertogenbosch ('s)"]. */
    val synoniemen: List<String> = emptyList(),
    /** MEGA_STATION, KNOOPPUNT_INTERCITY_STATION, INTERCITY_STATION, …, STOPTREIN_STATION. */
    val stationType: String? = null,
)

@Serializable
data class StationNamesDto(
    /** "Amsterdam Centraal" */
    val lang: String,
    /** "Amsterdam C." */
    val middel: String? = null,
    /** "Amsterdm C" */
    val kort: String? = null,
)
