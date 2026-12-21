package com.dontsaybojio.reisje.domain

import kotlin.time.Instant

data class Departure(
    val plannedDeparture: Instant,
    val actualDeparture: Instant?,
    val plannedArrival: Instant,
    val actualArrival: Instant?,
    val rideMinutes: Int,
    /** NS category code, e.g. "IC" or "SPR". */
    val trainType: String,
    val track: String?,
) {
    /** Countdown uses the actual time when NS has one, otherwise the planned time. */
    val departure: Instant get() = actualDeparture ?: plannedDeparture
    val arrival: Instant get() = actualArrival ?: plannedArrival
    val delayMinutes: Long
        get() = actualDeparture?.let { (it - plannedDeparture).inWholeMinutes } ?: 0
}
