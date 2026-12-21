package com.dontsaybojio.reisje.domain

import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** One train as a widget shows it. */
data class WidgetTrain(
    val departure: Instant,
    val trainType: String,
    val rideMinutes: Int,
    /** Whole minutes left, rounded down; 0 shows "Now" ([Countdown] rules). */
    val minutesLeft: Int,
)

/**
 * What a widget shows for one route at one moment. The Glance widget and the in-app preview use
 * this directly; the SwiftUI widget mirrors it (iosApp/ReisjeWidget/Model/WidgetContent.swift).
 */
sealed interface WidgetContent {
    /** [next] is the big countdown; [later] are up to [WidgetCountdown.PANEL_ROWS] trains after it. */
    data class Trains(val next: WidgetTrain, val later: List<WidgetTrain>) : WidgetContent

    /** The last train of the travel day has gone: "No more trains tonight", then the first one tomorrow. */
    data class FirstTomorrow(val train: WidgetTrain) : WidgetContent

    /** Never fetched, NS lists no direct trains, or every known train has left: "No times yet". */
    data object NoTimes : WidgetContent
}

/** The widget rules on top of [Countdown] (DESIGN.md §8). */
object WidgetCountdown {
    /** Rows in the medium widget's panel. */
    const val PANEL_ROWS = 3

    /** The Lock Screen ring is full at departure and empty this many minutes before it. */
    const val RING_WINDOW_MINUTES = 30

    fun content(items: List<WidgetSnapshot.Item>, now: Instant, zone: TimeZone = Amsterdam): WidgetContent =
        when (val state = Countdown.state(items.map { it.toDeparture() }, now, zone)) {
            is CountdownState.Trains -> WidgetContent.Trains(
                next = state.trains.first().toWidgetTrain(),
                later = state.trains.drop(1).take(PANEL_ROWS).map { it.toWidgetTrain() },
            )
            is CountdownState.NoMoreToday -> WidgetContent.FirstTomorrow(
                TrainCountdown(state.firstTomorrow, Countdown.minutesLeft(state.firstTomorrow.departure, now)).toWidgetTrain(),
            )
            CountdownState.NothingKnown -> WidgetContent.NoTimes
        }

    /** The next moment [content] can change on its own; null when no train is left to watch. */
    fun nextChange(items: List<WidgetSnapshot.Item>, now: Instant, zone: TimeZone = Amsterdam): Instant? =
        Countdown.nextChange(items.map { it.toDeparture() }, now, zone)

    /**
     * "then 7, 11" on the small widget. Two numbers fit when they have at most three digits between
     * them; otherwise only the first is shown, so the line never wraps (DESIGN.md §8, known issue).
     * Trains an hour or more away aren't listed.
     */
    fun thenMinutes(later: List<WidgetTrain>): List<Int> {
        val minutes = later.map { it.minutesLeft }.filter { it in 1..59 }.take(2)
        return if (minutes.sumOf { it.toString().length } <= 3) minutes else minutes.take(1)
    }

    /** How full the Lock Screen ring is: 0 at [RING_WINDOW_MINUTES] or more, 1 when it leaves. */
    fun ringProgress(minutesLeft: Int): Float =
        1f - minutesLeft.coerceIn(0, RING_WINDOW_MINUTES).toFloat() / RING_WINDOW_MINUTES

    /**
     * Joins two lists of the same route fetched at different times. [newer] is the truth for the
     * span it covers; [older] only adds trains planned after [newer]'s last one (a second page
     * fetched earlier). An empty [newer] is a real answer ("no direct trains"), so it wins outright.
     */
    fun merge(newer: List<WidgetSnapshot.Item>, older: List<WidgetSnapshot.Item>): List<WidgetSnapshot.Item> {
        val lastPlanned = newer.maxOfOrNull { it.plannedEpochSeconds } ?: return emptyList()
        return (newer + older.filter { it.plannedEpochSeconds > lastPlanned })
            .distinctBy { it.plannedEpochSeconds to it.trainType }
            .sortedBy { it.departureEpochSeconds }
    }

    /** Drops trains that have left (after the "Now" grace), so the file stays small. */
    fun prune(items: List<WidgetSnapshot.Item>, now: Instant): List<WidgetSnapshot.Item> =
        items.filterNot { Countdown.isGone(it.toDeparture(), now) }

    private fun TrainCountdown.toWidgetTrain() =
        WidgetTrain(departure.departure, departure.trainType, departure.rideMinutes, minutesLeft)
}
