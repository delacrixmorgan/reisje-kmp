package com.dontsaybojio.reisje.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * The file contract between the app and both widget implementations (Glance + WidgetKit):
 * `widget-snapshot.json` in the data folder (Android: app storage; iOS: the App Group container).
 * Times are epoch seconds so Kotlin, Swift and Glance parse them identically.
 * Keep in sync with iosApp/ReisjeWidget/Model/WidgetSnapshot.swift.
 *
 * Version 2 (phase 6): every favourite, in the user's order, with up to about an hour of direct,
 * running trains. A widget whose favourite isn't listed shows "Route deleted".
 */
@Serializable
data class WidgetSnapshot(
    val version: Int = VERSION,
    val writtenAtEpochSeconds: Long,
    val routes: List<Route>,
    /** "nl" or "en" when picked in Settings; null follows the phone. */
    val language: String? = null,
) {
    @Serializable
    data class Route(
        /** The favourite's id; widgets store it, and the deep link opens it. */
        val id: String,
        val fromCode: String,
        val toCode: String,
        /** Station names where space is tight: "Amsterdam C.". */
        val from: String,
        val to: String,
        /** "To work"; empty when the favourite has no name. */
        val name: String = "",
        /** "blue", "orange", "green" or "ink". */
        val color: String,
        /** When [departures] were last fetched from NS; null if never. */
        val fetchedAtEpochSeconds: Long? = null,
        /** Soonest first. Trains that have left are dropped when the file is written. */
        val departures: List<Item> = emptyList(),
    ) {
        val colorId: FavouriteColorId
            get() = FavouriteColorId.entries.firstOrNull { it.name.equals(color, ignoreCase = true) } ?: FavouriteColorId.Blue
    }

    @Serializable
    data class Item(
        /** What the countdown counts to: the actual departure, or the planned one when NS has none. */
        val departureEpochSeconds: Long,
        val plannedEpochSeconds: Long,
        val rideMinutes: Int,
        val trainType: String,
    ) {
        val departure: Instant get() = Instant.fromEpochSeconds(departureEpochSeconds)

        fun toDeparture(): Departure {
            val planned = Instant.fromEpochSeconds(plannedEpochSeconds)
            return Departure(
                plannedDeparture = planned,
                actualDeparture = departure.takeIf { it != planned },
                plannedArrival = planned + rideMinutes.minutes,
                actualArrival = null,
                rideMinutes = rideMinutes,
                trainType = trainType,
                track = null,
            )
        }

        companion object {
            fun of(d: Departure) = Item(d.departure.epochSeconds, d.plannedDeparture.epochSeconds, d.rideMinutes, d.trainType)
        }
    }

    fun route(favouriteId: String): Route? = routes.firstOrNull { it.id == favouriteId }

    companion object {
        const val FILE_NAME = "widget-snapshot.json"
        const val VERSION = 2

        /** Every field is written out, defaults included, so the Swift decoder finds them all. */
        private val json = Json { encodeDefaults = true; explicitNulls = false; ignoreUnknownKeys = true }

        fun encode(snapshot: WidgetSnapshot): String = json.encodeToString(serializer(), snapshot)

        /** Null for an unreadable file or one from another version (a widget then shows "No times yet"). */
        fun decode(text: String?): WidgetSnapshot? = text?.let {
            runCatching { json.decodeFromString(serializer(), it) }.getOrNull()?.takeIf { s -> s.version == VERSION }
        }
    }
}
