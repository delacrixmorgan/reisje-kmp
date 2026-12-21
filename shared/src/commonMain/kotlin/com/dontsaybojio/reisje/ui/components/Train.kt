package com.dontsaybojio.reisje.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import com.dontsaybojio.reisje.resources.Res
import com.dontsaybojio.reisje.resources.a11y_leaves_in
import com.dontsaybojio.reisje.resources.a11y_leaving_now
import com.dontsaybojio.reisje.resources.a11y_ride
import com.dontsaybojio.reisje.resources.a11y_route
import com.dontsaybojio.reisje.resources.countdown_now
import com.dontsaybojio.reisje.resources.hours_minutes_short
import com.dontsaybojio.reisje.resources.minutes_short
import com.dontsaybojio.reisje.resources.ride_minutes
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.TrainCountdown
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * One train as the components show it: already filtered (direct, not cancelled) and with the
 * countdown worked out. Made from the domain's [TrainCountdown] with [toTrainUi].
 */
@Immutable
data class TrainUi(
    /** Real-time departure, Europe/Amsterdam. */
    val departure: LocalTime,
    val arrival: LocalTime?,
    val rideMinutes: Int,
    /** NS category code, shown as is: "IC", "SPR". */
    val trainType: String,
    /** Whole minutes until departure; 0 shows "Now". */
    val minutesLeft: Int,
)

fun TrainCountdown.toTrainUi(zone: TimeZone = Amsterdam): TrainUi = TrainUi(
    departure = departure.departure.toLocalDateTime(zone).time,
    arrival = departure.arrival.toLocalDateTime(zone).time,
    rideMinutes = departure.rideMinutes,
    trainType = departure.trainType,
    minutesLeft = minutesLeft,
)

/** "08:14": 24-hour, zero-padded (DESIGN.md §11). */
fun LocalTime.hhmm(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

/** "7 min", "1 h 2 min", or "Now" at 0. */
@Composable
fun minutesText(minutes: Int): String = when {
    minutes <= 0 -> stringResource(Res.string.countdown_now)
    minutes < 60 -> pluralStringResource(Res.plurals.minutes_short, minutes, minutes)
    else -> pluralStringResource(Res.plurals.hours_minutes_short, minutes % 60, minutes / 60, minutes % 60)
}

/** "11 min ride". */
@Composable
fun rideText(minutes: Int): String = pluralStringResource(Res.plurals.ride_minutes, minutes, minutes)

/** "Zaandam → Amsterdam Centraal". The arrow joins stations in every language. */
fun routeText(from: String, to: String): String = "$from → $to"

/**
 * The screen-reader sentence for a favourite and its next train (DESIGN.md §9):
 * "To work. Zaandam to Amsterdam Centraal. 08:14, 11 minute ride, leaves in 2 minutes."
 */
@Composable
fun trainSentence(name: String?, from: String, to: String, train: TrainUi?): String {
    val route = stringResource(Res.string.a11y_route, from, to)
    val trainPart = train?.let {
        val ride = pluralStringResource(Res.plurals.a11y_ride, it.rideMinutes, it.rideMinutes)
        val leaves = if (it.minutesLeft <= 0) {
            stringResource(Res.string.a11y_leaving_now)
        } else {
            pluralStringResource(Res.plurals.a11y_leaves_in, it.minutesLeft, it.minutesLeft)
        }
        "${it.departure.hhmm()}, $ride, $leaves"
    }
    return listOfNotNull(name?.takeIf { it.isNotBlank() }, route, trainPart).joinToString(". ", postfix = ".")
}
