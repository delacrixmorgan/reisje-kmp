package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Departure
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.char
import kotlin.time.Instant

/** Why a trip was dropped before reaching the UI (shown on the debug screen only). */
enum class DropReason { Transfer, Cancelled, MissingTimes }

data class MappedTrip(val trip: TripDto, val departure: Departure?, val dropped: DropReason?)

/**
 * Product rules (PLAN.md): direct trains only, and cancelled trains are never shown.
 * Everything downstream of this function only ever sees running, direct departures.
 */
fun TripsResponseDto.toDepartures(): List<Departure> = trips.mapNotNull { it.map().departure }

/**
 * How far this answer reaches: the last planned departure in it, dropped trips included. Until then
 * NS has spoken, so a train known from before and missing here was cancelled or no longer runs.
 */
fun TripsResponseDto.coversUntil(): Instant? =
    trips.mapNotNull { it.legs.firstOrNull()?.origin?.plannedDateTime?.let(::parseNsDateTime) }.maxOrNull()

fun TripDto.map(): MappedTrip {
    if (transfers > 0 || legs.size != 1) return MappedTrip(this, null, DropReason.Transfer)
    val leg = legs.single()
    if (status == "CANCELLED" || leg.cancelled) return MappedTrip(this, null, DropReason.Cancelled)

    val plannedDep = leg.origin.plannedDateTime?.let(::parseNsDateTime)
    val plannedArr = leg.destination.plannedDateTime?.let(::parseNsDateTime)
    if (plannedDep == null || plannedArr == null) return MappedTrip(this, null, DropReason.MissingTimes)

    val departure = Departure(
        plannedDeparture = plannedDep,
        actualDeparture = leg.origin.actualDateTime?.let(::parseNsDateTime),
        plannedArrival = plannedArr,
        actualArrival = leg.destination.actualDateTime?.let(::parseNsDateTime),
        rideMinutes = actualDurationInMinutes ?: plannedDurationInMinutes
            ?: (plannedArr - plannedDep).inWholeMinutes.toInt(),
        trainType = leg.product?.categoryCode ?: leg.product?.shortCategoryName ?: "",
        track = leg.origin.actualTrack ?: leg.origin.plannedTrack,
    )
    return MappedTrip(this, departure, null)
}

/** NS sends "2026-12-20T14:20:00+0100": ISO date-time with a four-digit offset. */
private val nsDateTimeFormat = DateTimeComponents.Format {
    date(LocalDate.Formats.ISO)
    char('T')
    time(LocalTime.Formats.ISO)
    offset(UtcOffset.Formats.FOUR_DIGITS)
}

fun parseNsDateTime(value: String): Instant? =
    runCatching { nsDateTimeFormat.parse(value).toInstantUsingOffset() }.getOrNull()
