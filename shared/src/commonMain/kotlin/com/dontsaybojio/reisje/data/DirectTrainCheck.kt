package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.RouteKey
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Whether a station pair has direct trains (PLAN.md: "a route with no direct trains can't be saved"). */
enum class DirectTrains {
    Yes,

    /** NS answered and listed no direct trains, now or on a weekday morning. */
    No,

    /** Couldn't ask (offline, server error). The form lets you save anyway. */
    Unknown,
}

/**
 * Asks NS before a favourite is saved.
 *
 * 1. The trips leaving now, through [DepartureRepository.refresh]: that also fills the cache, so
 *    the new favourite's card on Home has times at once.
 * 2. If none of those is direct, a weekday morning (the next one, 08:00): late at night or at the
 *    weekend NS's first answer can have no direct train even on a route that has them.
 */
class DirectTrainCheck(private val departures: DepartureRepository, private val clock: Clock) {

    suspend fun check(route: RouteKey): DirectTrains {
        val now = departures.refresh(route)
        if (now.error != null) return DirectTrains.Unknown
        if (now.departures.isNotEmpty()) return DirectTrains.Yes
        val morning = nextWeekdayMorning(clock.now())
        return runCatchingNonCancellation { departures.later(route, morning) }
            .fold(onSuccess = { if (it.isNotEmpty()) DirectTrains.Yes else DirectTrains.No }, onFailure = { DirectTrains.Unknown })
    }

    companion object {
        /** 07:59 on the next Monday–Friday after today, Amsterdam time; trains *after* it are asked for. */
        fun nextWeekdayMorning(now: Instant): Instant {
            var date = now.toLocalDateTime(Amsterdam).date.plus(DatePeriod(days = 1))
            while (date.dayOfWeek == DayOfWeek.SATURDAY || date.dayOfWeek == DayOfWeek.SUNDAY) {
                date = date.plus(DatePeriod(days = 1))
            }
            return date.atTime(LocalTime(7, 59)).toInstant(Amsterdam, TransitionHandler.FIND_EARLIEST_VALID_TIME)
        }
    }
}
