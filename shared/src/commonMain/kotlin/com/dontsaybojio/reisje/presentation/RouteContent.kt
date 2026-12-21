package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.Countdown
import com.dontsaybojio.reisje.domain.Departure
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.domain.TrainCountdown
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * What Route shows: a favourite, or the temporary reversed view of one (Reverse on a favourite
 * that has no way-back favourite). The temporary view has no name and no ··· menu.
 */
data class RouteSubject(
    val favouriteId: String,
    val route: RouteKey,
    val from: StationRef,
    val to: StationRef,
    val name: String?,
    val color: FavouriteColorId,
    val isTemporary: Boolean,
) {
    companion object {
        fun of(favourite: Favourite) = RouteSubject(
            favouriteId = favourite.id,
            route = favourite.route,
            from = favourite.from,
            to = favourite.to,
            name = favourite.name.takeIf { it.isNotBlank() },
            color = favourite.color,
            isTemporary = false,
        )

        fun reversedOf(favourite: Favourite) = RouteSubject(
            favouriteId = favourite.id,
            route = favourite.route.reversed(),
            from = favourite.to,
            to = favourite.from,
            name = null,
            color = favourite.color,
            isTemporary = true,
        )
    }
}

/**
 * Where Reverse goes from Route (PLAN.md phase 3): the favourite for the way back if there is one,
 * otherwise a temporary reversed view of the current favourite. From the temporary view it goes back
 * to the favourite itself. Null when [favouriteId] no longer exists.
 */
data class ReverseTarget(val favouriteId: String, val temporary: Boolean)

fun reverseTarget(favourites: List<Favourite>, favouriteId: String, fromTemporary: Boolean): ReverseTarget? {
    val current = favourites.firstOrNull { it.id == favouriteId } ?: return null
    val shownRoute = if (fromTemporary) current.route.reversed() else current.route
    val wayBack = favourites.firstOrNull { it.route == shownRoute.reversed() && it.id != favouriteId }
    return when {
        fromTemporary -> ReverseTarget(current.id, temporary = false)
        wayBack != null -> ReverseTarget(wayBack.id, temporary = false)
        else -> ReverseTarget(current.id, temporary = true)
    }
}

/** "Show later trains": pages fetched with `dateTime=` after the last train shown. */
data class LaterPages(
    val expanded: Boolean = false,
    val departures: List<Departure> = emptyList(),
    val loading: Boolean = false,
    val error: FetchError? = null,
    /** The last page added no new trains. */
    val endReached: Boolean = false,
)

/** Everything Route draws (`07a`–`07c`). */
data class RouteContent(
    val header: CardState,
    /** The "Later" list: every train after the one in the header, soonest first. */
    val later: List<TrainCountdown>,
    val pages: LaterPages,
    val banner: Banner?,
    val updatedAt: Instant?,
) {
    companion object {
        /** Route's "Later" list shows this many trains until "Show later trains" (`07a-route.png`). */
        const val COLLAPSED_COUNT = 6

        fun build(data: RouteDepartures, pages: LaterPages, now: Instant, zone: TimeZone = Amsterdam): RouteContent {
            val header = CardStates.of(data, now, zone)
            val inHeader: Departure? = when (header) {
                is CardState.Trains -> header.first.departure
                is CardState.NoMoreToday -> header.firstTomorrow
                else -> null
            }
            // Later pages can repeat trains the cache already has; the cache's copy is fresher.
            val all = (data.departures + pages.departures)
                .distinctBy { it.plannedDeparture to it.trainType }
                .filterNot { Countdown.isGone(it, now) }
                .sortedBy { it.departure }
            val later = if (header is CardState.Trains || header is CardState.NoMoreToday) {
                all.filter { it != inHeader }.map { TrainCountdown(it, Countdown.minutesLeft(it.departure, now)) }
            } else {
                emptyList()
            }
            val shown = if (pages.expanded) later else later.take(COLLAPSED_COUNT)
            val banner = if (data.error != null && inHeader != null) data.fetchedAt?.let { Banner(data.error, it) } else null
            return RouteContent(header, shown, pages, banner, CardStates.staleSince(data, header, now))
        }

        fun nextChange(data: RouteDepartures, pages: LaterPages, now: Instant, zone: TimeZone = Amsterdam): Instant? =
            listOfNotNull(
                Countdown.nextChange(data.departures + pages.departures, now, zone),
                CardStates.staleAt(data, now),
            ).minOrNull()

        /** The next page starts after the last train known: what `dateTime=` is set to. */
        fun pageAnchor(data: RouteDepartures, pages: LaterPages): Instant? =
            (data.departures + pages.departures).maxOfOrNull { it.plannedDeparture }
    }
}
