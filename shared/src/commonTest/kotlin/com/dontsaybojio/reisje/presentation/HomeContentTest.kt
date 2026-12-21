package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.data.SampleFavourites
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.train
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Home's states (`13-home-states.png`) and evening behaviour (`08-evening-home.png`). */
class HomeContentTest {

    private val zdAsd = RouteKey("ZD", "ASD")
    private val asdZd = RouteKey("ASD", "ZD")
    private val zdShl = RouteKey("ZD", "SHL")
    private val morning = ams("2026-12-21T08:12") // a Monday

    private fun fetched(vararg trains: String, at: kotlin.time.Instant = morning, error: FetchError? = null) =
        RouteDepartures(trains.map { train(it) }, fetchedAt = at, error = error)

    @Test
    fun at0812TheMainCardShowsTheNextZaandamTrainAndTheNextThree() {
        val data = mapOf(
            zdAsd to fetched("2026-12-21T08:14", "2026-12-21T08:19", "2026-12-21T08:23", "2026-12-21T08:29", "2026-12-21T08:33"),
            asdZd to fetched("2026-12-21T08:18"),
            zdShl to fetched("2026-12-21T08:25"),
        )
        val home = HomeContent.build(SampleFavourites, data, morning)

        assertEquals("work", home.top!!.favourite.id)
        val card = assertIs<CardState.Trains>(home.top.state)
        assertEquals(1, card.first.minutesLeft) // 08:14 at 08:12:00, rounded down
        assertEquals(listOf(6, 10, 16, 20), card.next.map { it.minutesLeft })
        assertEquals(listOf("home", "airport"), home.others.map { it.favourite.id })
        assertNull(home.onTopRule, "To work is first anyway: no clock label")
        assertNull(home.banner)
        assertNull(home.updatedAt)
    }

    @Test
    fun inTheEveningTheOnTopRuleMovesHomeUpAndShowsItsHours() {
        val evening = ams("2026-12-21T17:42")
        val home = HomeContent.build(SampleFavourites, emptyMap(), evening)
        assertEquals("home", home.top!!.favourite.id)
        assertEquals(LocalTime(16, 0), home.onTopRule!!.start)
        assertEquals(listOf("work", "airport"), home.others.map { it.favourite.id })

        // At 20:00 the rule's end is exclusive: To work is back on top, without a label.
        val later = HomeContent.build(SampleFavourites, emptyMap(), ams("2026-12-21T20:00"))
        assertEquals("work", later.top!!.favourite.id)
        assertNull(later.onTopRule)
    }

    @Test
    fun loadingUntilTheFirstAnswer() {
        val home = HomeContent.build(SampleFavourites, emptyMap(), morning)
        assertEquals(CardState.Loading, home.top!!.state)
        assertTrue(home.others.all { it.state == CardState.Loading })
    }

    @Test
    fun leavingNowShowsNowThenTheNextTrainMovesUp() {
        val data = mapOf(zdAsd to fetched("2026-12-21T08:14", "2026-12-21T08:19"))
        val now = HomeContent.build(SampleFavourites, data, ams("2026-12-21T08:13:30"))
        val card = assertIs<CardState.Trains>(now.top!!.state)
        assertTrue(card.isLeavingNow)
        assertEquals(5, card.next.single().minutesLeft) // "08:19 next up 5 min"

        val minuteLater = HomeContent.build(SampleFavourites, data, ams("2026-12-21T08:15"))
        val moved = assertIs<CardState.Trains>(minuteLater.top!!.state)
        assertEquals(ams("2026-12-21T08:19"), moved.first.departure.departure)
    }

    @Test
    fun offlineKeepsCountingFromTheLastUpdateAndSaysHowOldItIs() {
        val data = mapOf(
            zdAsd to fetched("2026-12-21T08:14", "2026-12-21T08:19", at = ams("2026-12-21T08:10"), error = FetchError.Offline),
            asdZd to fetched("2026-12-21T08:18", at = ams("2026-12-21T08:11"), error = FetchError.Offline),
        )
        val home = HomeContent.build(SampleFavourites, data, morning)
        val card = assertIs<CardState.Trains>(home.top!!.state)
        assertTrue(card.estimated)
        assertEquals(1, card.first.minutesLeft)
        assertEquals(Banner(FetchError.Offline, ams("2026-12-21T08:10")), home.banner, "dated by the oldest fetch")
        assertNull(home.updatedAt, "the banner already says how old the times are")
    }

    @Test
    fun afterTheLastTrainTheCardShowsTheFirstOneTomorrow() {
        val night = ams("2026-12-22T01:12")
        val data = mapOf(zdAsd to fetched("2026-12-22T05:58", "2026-12-22T06:04", at = night))
        val card = assertIs<CardState.NoMoreToday>(HomeContent.build(SampleFavourites, data, night).top!!.state)
        assertEquals(ams("2026-12-22T05:58"), card.firstTomorrow.departure)
    }

    @Test
    fun noDirectTrainsAndErrorsWithoutTimes() {
        val noTrains = mapOf(zdAsd to RouteDepartures(emptyList(), fetchedAt = morning))
        assertEquals(CardState.NoTrains, HomeContent.build(SampleFavourites, noTrains, morning).top!!.state)

        val neverLoaded = mapOf(zdAsd to RouteDepartures(error = FetchError.Server, failures = 1))
        val home = HomeContent.build(SampleFavourites, neverLoaded, morning)
        assertEquals(CardState.Failed(FetchError.Server), home.top!!.state)
        assertNull(home.banner, "the card itself says it, with Retry")

        // An old cache whose trains have all left is still loading: the refresh on open is underway.
        val stale = mapOf(zdAsd to fetched("2026-12-21T07:00", at = ams("2026-12-21T06:58")))
        assertEquals(CardState.Loading, HomeContent.build(SampleFavourites, stale, morning).top!!.state)
    }

    @Test
    fun updatedShowsOnlyWhenTheTimesAreMoreThanAMinuteOld() {
        fun at(age: kotlin.time.Duration) =
            HomeContent.build(SampleFavourites, mapOf(zdAsd to fetched("2026-12-21T08:30", at = morning - age)), morning).updatedAt

        assertNull(at(30.seconds))
        assertNull(at(61.seconds), "a regular refresh is due at 60 s; no flash while it runs")
        assertEquals(morning - 2.minutes, at(2.minutes))
    }

    @Test
    fun noFavouritesIsEmpty() {
        assertTrue(HomeContent.build(emptyList(), emptyMap(), morning).isEmpty)
    }

    @Test
    fun nextChangeIsTheNearestOfMinuteTickRuleChangeAndStaleness() {
        val data = mapOf(zdAsd to fetched("2026-12-21T08:14", at = ams("2026-12-21T08:11:00")))
        // Fetched at 08:11:00, so "Updated" is due at 08:12:30, before the next minute tick.
        assertEquals(ams("2026-12-21T08:12:30"), HomeContent.nextChange(SampleFavourites, data, ams("2026-12-21T08:12:20")))
        assertEquals(ams("2026-12-21T08:13"), HomeContent.nextChange(SampleFavourites, data, ams("2026-12-21T08:12:40")))
    }

    @Test
    fun aRuleThatCrossesMidnightKeepsItsFavouriteOnTop() {
        val late = Favourite(
            "late", StationRef("ASD", "Amsterdam Centraal"), StationRef("ZD", "Zaandam"), "Late", FavouriteColorId.Ink,
            OnTopRule(setOf(DayOfWeek.MONDAY), LocalTime(22, 0), LocalTime(1, 0)),
        )
        val favourites = SampleFavourites + late
        assertEquals("late", HomeContent.build(favourites, emptyMap(), ams("2026-12-22T00:30")).top!!.favourite.id)
    }
}
