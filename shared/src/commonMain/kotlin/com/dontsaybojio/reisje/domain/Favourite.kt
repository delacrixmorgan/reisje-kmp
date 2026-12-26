package com.dontsaybojio.reisje.domain

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/** A saved route. Its position in the user's list is its manual order (stored by `DataStoreFavouritesRepository`). */
data class Favourite(
    val id: String,
    val from: StationRef,
    val to: StationRef,
    /** "To work"; may be blank, then the UI shows only the route. */
    val name: String,
    val color: FavouriteColorId,
    /** "Put on top at set times"; null when the toggle is off. */
    val onTop: OnTopRule? = null,
) {
    val route: RouteKey get() = RouteKey(from.code, to.code)
}

/**
 * Enough of a station to show and query a favourite without loading the full station list.
 * [shortName] ("Amsterdam C.") is used where space is tight: saved-route rows and widgets.
 */
@Serializable
data class StationRef(val code: String, val name: String, val shortName: String? = null) {
    val compactName: String get() = shortName ?: name
}

/** One direction between two stations, by NS station code: what departures are fetched and cached for. */
data class RouteKey(val from: String, val to: String) {
    val id: String get() = "$from-$to"
    fun reversed(): RouteKey = RouteKey(to, from)
}

/** Which of the four favourite colours (DESIGN.md §2.1); the UI maps it to `FavouriteColor`. */
enum class FavouriteColorId { Blue, Orange, Green, Ink }

/**
 * "Put on top at set times" (`11-edit-favourite.png`): on [days], from [start] until just
 * before [end]. A range that crosses midnight (22:00–01:00) belongs to the day it starts on.
 * A range whose start equals its end covers the whole day.
 */
data class OnTopRule(val days: Set<DayOfWeek>, val start: LocalTime, val end: LocalTime)

/** One end of a route: the From or the To station. */
enum class StationEnd { From, To }
