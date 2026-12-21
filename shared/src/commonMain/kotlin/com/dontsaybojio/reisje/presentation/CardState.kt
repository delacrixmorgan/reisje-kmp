package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.Countdown
import com.dontsaybojio.reisje.domain.CountdownState
import com.dontsaybojio.reisje.domain.Departure
import com.dontsaybojio.reisje.domain.TrainCountdown
import kotlinx.datetime.TimeZone
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * What one route's card shows: Home's main card, a saved-route row, or Route's header
 * (`13-home-states.png`). Pure, so the rules are unit-tested without Compose.
 */
sealed interface CardState {
    /** Nothing fetched yet and no error: the skeleton. */
    data object Loading : CardState

    /**
     * Trains still to come today, soonest first, never empty. The first is the big countdown; at 0 it
     * reads "Now" and the next one is "next up". [estimated]: the last refresh failed, so these are
     * the last good times, still counting down.
     */
    data class Trains(val trains: List<TrainCountdown>, val estimated: Boolean) : CardState {
        val first: TrainCountdown get() = trains.first()
        val next: List<TrainCountdown> get() = trains.drop(1)
        val isLeavingNow: Boolean get() = first.isLeavingNow
    }

    /** The last train of the travel day has gone: "No more trains tonight", first train tomorrow. */
    data class NoMoreToday(val firstTomorrow: Departure) : CardState

    /** NS answered, but lists no direct trains for this route right now. */
    data object NoTrains : CardState

    /** Nothing to show, and the last attempt failed. */
    data class Failed(val error: FetchError) : CardState
}

object CardStates {
    /**
     * "Updated 08:10" shows when the times are more than a minute old (PLAN.md phase 3). The regular
     * refresh lands at 60 s plus the request time, so the threshold has 30 s of slack: the label never
     * flashes during a normal refresh, only when a refresh is late or the app opens on an old cache.
     */
    val STALE_AFTER = 90.seconds

    fun of(data: RouteDepartures, now: Instant, zone: TimeZone = Amsterdam): CardState =
        when (val countdown = Countdown.state(data.departures, now, zone)) {
            is CountdownState.Trains -> CardState.Trains(countdown.trains, estimated = data.error != null)
            is CountdownState.NoMoreToday -> CardState.NoMoreToday(countdown.firstTomorrow)
            CountdownState.NothingKnown -> when {
                data.error != null -> CardState.Failed(data.error)
                data.fetchedAt == null -> CardState.Loading
                // Only trains that have left (an old cache): the refresh on open is already on its way.
                data.departures.isNotEmpty() -> CardState.Loading
                else -> CardState.NoTrains
            }
        }

    /** When the times were fetched, if they are old enough to say so; null otherwise. */
    fun staleSince(data: RouteDepartures, state: CardState, now: Instant): Instant? {
        val fetchedAt = data.fetchedAt ?: return null
        val showsTimes = (state is CardState.Trains && !state.estimated) || (state is CardState.NoMoreToday && data.error == null)
        return fetchedAt.takeIf { showsTimes && now - it > STALE_AFTER }
    }

    /** The moment [staleSince] starts returning a value, if that's still ahead. */
    fun staleAt(data: RouteDepartures, now: Instant): Instant? =
        data.fetchedAt?.plus(STALE_AFTER)?.takeIf { it > now }
}

/**
 * The dark banner above the times while they can't be refreshed: "No connection · times from 08:10"
 * for [FetchError.Offline], "Can't update · times from 08:10" when the proxy or NS fails.
 */
data class Banner(val error: FetchError, val timesFrom: Instant)

/** The next whole minute after [now]: on-top rules and labels change on minute boundaries. */
internal fun nextMinute(now: Instant): Instant {
    val ms = now.toEpochMilliseconds()
    return Instant.fromEpochMilliseconds(ms - ms.mod(60_000L) + 60_000L)
}
