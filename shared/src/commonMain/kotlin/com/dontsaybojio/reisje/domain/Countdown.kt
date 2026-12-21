package com.dontsaybojio.reisje.domain

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Instant

/** One train with its minutes worked out. */
data class TrainCountdown(val departure: Departure, val minutesLeft: Int) {
    /** The card shows "Now". */
    val isLeavingNow: Boolean get() = minutesLeft == 0
}

sealed interface CountdownState {
    /**
     * Trains still to come on the current travel day, soonest first; never empty.
     * The first one may be leaving now.
     */
    data class Trains(val trains: List<TrainCountdown>) : CountdownState

    /** The last train of the travel day has gone; the card shows the first one tomorrow. */
    data class NoMoreToday(val firstTomorrow: Departure) : CountdownState

    /** Nothing to show: not loaded yet, NS returned no direct trains, or every cached train has left. */
    data object NothingKnown : CountdownState
}

/**
 * Countdown rules (PLAN.md phase 2, decided 2026-12-20):
 *
 * - Minutes count to the **actual** departure, falling back to the planned one.
 * - Minutes are **rounded down**: at 08:12:40 a train at 08:20 shows 7. Under-stating is the safe
 *   direction for "will I make it?". Each number shows for a full minute that **starts** on the
 *   boundary: exactly 8 minutes before departure it shows 7, so a minute tick lands on the change.
 * - In the last minute before departure it shows 0, which the UI draws as "Now".
 * - It keeps showing "Now" for [LEAVING_GRACE] after departure, then the train is dropped and the
 *   next one moves up ("A minute later the next train slides up", `13-home-states.png`).
 * - Only trains on the current [TravelDay] are listed. When none are left, the first train of a
 *   later travel day is "the first train tomorrow".
 */
object Countdown {
    val LEAVING_GRACE: Duration = 1.minutes

    private val MINUTE_NS = 1.minutes.inWholeNanoseconds

    fun minutesLeft(departure: Instant, now: Instant): Int {
        val leftNs = (departure - now).inWholeNanoseconds
        return if (leftNs <= 0) 0 else ((leftNs - 1) / MINUTE_NS).toInt()
    }

    fun isGone(departure: Departure, now: Instant): Boolean = now >= departure.departure + LEAVING_GRACE

    fun state(departures: List<Departure>, now: Instant, zone: TimeZone = Amsterdam): CountdownState {
        val upcoming = departures.filterNot { isGone(it, now) }.sortedBy { it.departure }
        if (upcoming.isEmpty()) return CountdownState.NothingKnown

        val today = TravelDay.of(now, zone)
        val todays = upcoming.filter { TravelDay.of(it.departure, zone) <= today }
        return if (todays.isNotEmpty()) {
            CountdownState.Trains(todays.map { TrainCountdown(it, minutesLeft(it.departure, now)) })
        } else {
            CountdownState.NoMoreToday(upcoming.first())
        }
    }

    /**
     * The next moment [state] can change on its own: a shown minute ticks down, a train is dropped,
     * or a new travel day starts. Null when there are no trains to watch.
     */
    fun nextChange(departures: List<Departure>, now: Instant, zone: TimeZone = Amsterdam): Instant? {
        val watched = departures.filterNot { isGone(it, now) }
        if (watched.isEmpty()) return null
        val candidates = buildList {
            for (d in watched) {
                val leftNs = (d.departure - now).inWholeNanoseconds
                if (leftNs > 0) {
                    val toBoundary = leftNs % MINUTE_NS
                    add(now + (if (toBoundary == 0L) MINUTE_NS else toBoundary).nanoseconds)
                }
                add(d.departure + LEAVING_GRACE)
            }
            add(TravelDay.nextStart(now, zone))
        }
        return candidates.min()
    }

    /**
     * Re-emits [state] exactly when it changes, for as long as it is collected, and starts again
     * whenever [departures] emits. [clock] is injectable so tests can drive it with virtual time.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun states(departures: Flow<List<Departure>>, clock: Clock, zone: TimeZone = Amsterdam): Flow<CountdownState> =
        departures.flatMapLatest { list ->
            flow {
                while (true) {
                    val now = clock.now()
                    emit(state(list, now, zone))
                    val next = nextChange(list, now, zone) ?: break
                    delay((next - clock.now()).coerceAtLeast(Duration.ZERO))
                }
            }
        }.distinctUntilChanged()
}
