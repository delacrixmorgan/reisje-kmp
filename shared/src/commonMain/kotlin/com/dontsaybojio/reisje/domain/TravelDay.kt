package com.dontsaybojio.reisje.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** Every time in the app is Dutch railway time, whatever the phone's own time zone is. */
val Amsterdam: TimeZone = TimeZoneContext.System.get("Europe/Amsterdam")

/**
 * A travel day runs from 04:00 to 04:00 Amsterdam time, so a train at 00:40 still belongs to the
 * evening before. At 01:12 the 05:58 is "the first train tomorrow" (`13-home-states.png`),
 * even though it is the same calendar date.
 *
 * 04:00 is never inside a DST jump (those happen between 02:00 and 03:00).
 */
object TravelDay {
    val START: LocalTime = LocalTime(4, 0)

    fun of(instant: Instant, zone: TimeZone = Amsterdam): LocalDate {
        val local = instant.toLocalDateTime(zone)
        return if (local.time < START) local.date.plus(DatePeriod(days = -1)) else local.date
    }

    /** The first moment after [instant] at which a new travel day starts. */
    fun nextStart(instant: Instant, zone: TimeZone = Amsterdam): Instant =
        of(instant, zone).plus(DatePeriod(days = 1)).atTime(START).toInstant(zone, TransitionHandler.FIND_EARLIEST_VALID_TIME)
}
