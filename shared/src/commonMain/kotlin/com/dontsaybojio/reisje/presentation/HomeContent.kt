package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.Countdown
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.OnTopSchedule
import com.dontsaybojio.reisje.domain.RouteKey
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** One favourite and what its card or row shows. */
data class FavouriteCard(val favourite: Favourite, val state: CardState)

/** Everything Home draws (`06-home.png`, `08-evening-home.png`, `13-home-states.png`). */
data class HomeContent(
    /** The main card ("Big countdown"); null when there are no favourites. */
    val top: FavouriteCard?,
    /** "Also saved", in manual order. */
    val others: List<FavouriteCard>,
    /**
     * Set when an "on top" rule moved [top] above the favourite that is first in the manual order:
     * the card then shows "On top 16:00–20:00". Null when the top favourite is simply the first one.
     */
    val onTopRule: OnTopRule?,
    val banner: Banner?,
    /** "Updated 08:10" under the main card: set only when its times are more than a minute old. */
    val updatedAt: Instant?,
) {
    val isEmpty: Boolean get() = top == null

    companion object {
        fun build(
            favourites: List<Favourite>,
            data: Map<RouteKey, RouteDepartures>,
            now: Instant,
            zone: TimeZone = Amsterdam,
        ): HomeContent {
            val ordered = OnTopSchedule.ordered(favourites, now, zone)
            if (ordered.isEmpty()) return HomeContent(null, emptyList(), null, null, null)

            fun dataOf(f: Favourite) = data[f.route] ?: RouteDepartures()
            val cards = ordered.map { FavouriteCard(it, CardStates.of(dataOf(it), now, zone)) }
            val top = cards.first()
            val promoted = top.favourite.id != favourites.first().id

            // The banner covers every card still showing old times: it dates them by the oldest fetch.
            val estimated = cards.filter { c ->
                val d = dataOf(c.favourite)
                d.error != null && (c.state is CardState.Trains || c.state is CardState.NoMoreToday)
            }
            val banner = estimated
                .mapNotNull { c -> dataOf(c.favourite).let { d -> d.fetchedAt?.let { d.error!! to it } } }
                .minByOrNull { it.second }
                ?.let { (error, at) -> Banner(error, at) }

            return HomeContent(
                top = top,
                others = cards.drop(1),
                onTopRule = top.favourite.onTop.takeIf { promoted },
                banner = banner,
                updatedAt = CardStates.staleSince(dataOf(top.favourite), top.state, now),
            )
        }

        /**
         * The next moment [build] can give a different result without new data: a minute ticks on
         * any card, a train is dropped, the on-top choice can change (minute boundaries), or the main
         * card's times become old enough for "Updated …".
         */
        fun nextChange(
            favourites: List<Favourite>,
            data: Map<RouteKey, RouteDepartures>,
            now: Instant,
            zone: TimeZone = Amsterdam,
        ): Instant? {
            if (favourites.isEmpty()) return null
            val top = OnTopSchedule.top(favourites, now, zone)
            return buildList {
                add(nextMinute(now))
                favourites.map { it.route }.distinct().forEach { route ->
                    data[route]?.let { d -> Countdown.nextChange(d.departures, now, zone)?.let(::add) }
                }
                top?.let { data[it.route] }?.let { CardStates.staleAt(it, now) }?.let(::add)
            }.min()
        }
    }
}
