package com.dontsaybojio.reisje.testing

import com.dontsaybojio.reisje.data.LegDto
import com.dontsaybojio.reisje.data.ProductDto
import com.dontsaybojio.reisje.data.StopDto
import com.dontsaybojio.reisje.data.TripDto
import com.dontsaybojio.reisje.data.TripsResponseDto
import com.dontsaybojio.reisje.domain.Amsterdam
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.char
import kotlinx.datetime.offsetIn
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

fun tripsOf(vararg trips: TripDto) = TripsResponseDto(trips.toList())

/** A ZD → ASD trip as NS would send it, leaving at [planned] (Amsterdam local time). */
fun trip(
    planned: String,
    ride: Int = 11,
    delayMinutes: Int = 0,
    transfers: Int = 0,
    cancelled: Boolean = false,
    type: String = "IC",
): TripDto {
    val dep = ams(planned)
    val arr = dep + ride.minutes
    val legs = if (transfers > 0) {
        listOf(leg(dep, dep + 4.minutes, null, type), leg(dep + 7.minutes, arr, null, type))
    } else {
        listOf(leg(dep, arr, if (delayMinutes != 0) dep + delayMinutes.minutes else null, type, cancelled))
    }
    return TripDto(
        uid = "$planned-$transfers-$cancelled",
        plannedDurationInMinutes = ride,
        transfers = transfers,
        status = if (cancelled) "CANCELLED" else "NORMAL",
        legs = legs,
    )
}

private fun leg(dep: Instant, arr: Instant, actualDep: Instant?, type: String, cancelled: Boolean = false) = LegDto(
    cancelled = cancelled,
    origin = StopDto("Zaandam", "ZD", nsTime(dep), actualDep?.let(::nsTime), "4", "4"),
    destination = StopDto("Amsterdam Centraal", "ASD", nsTime(arr), null, "4b", "4b"),
    product = ProductDto(categoryCode = type),
)

/** NS's own format: "2026-12-21T08:14:00+0100". */
fun nsTime(instant: Instant): String = instant.format(
    DateTimeComponents.Format {
        date(LocalDate.Formats.ISO); char('T'); time(LocalTime.Formats.ISO); offset(UtcOffset.Formats.FOUR_DIGITS)
    },
    instant.offsetIn(Amsterdam),
)
