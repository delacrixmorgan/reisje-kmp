package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.FetchError
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.data.SampleFavourites
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.train
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Route (`07a`–`07c`): the header, the Later list, later pages and Reverse. */
class RouteContentTest {

    private val now = ams("2026-12-21T08:12")
    private val tenTrains = listOf("08:14", "08:19", "08:23", "08:29", "08:33", "08:38", "08:44", "08:48", "08:53", "08:58")
        .map { train("2026-12-21T$it") }

    @Test
    fun headerHasTheNextTrainAndLaterShowsSixUntilExpanded() {
        val data = RouteDepartures(tenTrains, fetchedAt = now)
        val collapsed = RouteContent.build(data, LaterPages(), now)
        assertEquals(ams("2026-12-21T08:14"), assertIs<CardState.Trains>(collapsed.header).first.departure.departure)
        assertEquals(listOf(6, 10, 16, 20, 25, 31), collapsed.later.map { it.minutesLeft })

        val expanded = RouteContent.build(data, LaterPages(expanded = true), now)
        assertEquals(9, expanded.later.size)
    }

    @Test
    fun laterPagesAreMergedWithoutRepeatsAndTheCacheWins() {
        val cached = tenTrains.take(3)
        // The page repeats 08:23 (without the delay the cache knows about) and adds 08:29.
        val delayed = train("2026-12-21T08:23", delayMinutes = 2)
        val data = RouteDepartures(cached.take(2) + delayed, fetchedAt = now)
        val pages = LaterPages(expanded = true, departures = listOf(train("2026-12-21T08:23"), train("2026-12-21T08:29")))
        val content = RouteContent.build(data, pages, now)
        assertEquals(listOf(ams("2026-12-21T08:19"), ams("2026-12-21T08:25"), ams("2026-12-21T08:29")), content.later.map { it.departure.departure })
        assertEquals(ams("2026-12-21T08:29"), RouteContent.pageAnchor(data, pages))
    }

    @Test
    fun offlineRouteShowsTheBannerAndKeepsTheList() {
        val data = RouteDepartures(tenTrains, fetchedAt = ams("2026-12-21T08:10"), error = FetchError.Offline)
        val content = RouteContent.build(data, LaterPages(), now)
        assertTrue(assertIs<CardState.Trains>(content.header).estimated)
        assertEquals(Banner(FetchError.Offline, ams("2026-12-21T08:10")), content.banner)
        assertEquals(6, content.later.size)
    }

    @Test
    fun noMoreTrainsTonightListsTheMorningTrainsAfterTheFirst() {
        val night = ams("2026-12-22T01:12")
        val data = RouteDepartures(listOf(train("2026-12-22T05:58"), train("2026-12-22T06:04")), fetchedAt = night)
        val content = RouteContent.build(data, LaterPages(), night)
        assertIs<CardState.NoMoreToday>(content.header)
        assertEquals(listOf(ams("2026-12-22T06:04")), content.later.map { it.departure.departure })
    }

    @Test
    fun loadingAndFailedRoutesHaveNoList() {
        assertTrue(RouteContent.build(RouteDepartures(), LaterPages(), now).later.isEmpty())
        val failed = RouteContent.build(RouteDepartures(error = FetchError.Offline, failures = 1), LaterPages(), now)
        assertEquals(CardState.Failed(FetchError.Offline), failed.header)
        assertNull(failed.banner)
    }

    @Test
    fun reverseGoesToTheWayBackFavouriteWhenThereIsOne() {
        // To work (ZD → ASD) and Home (ASD → ZD) are each other's way back.
        assertEquals(ReverseTarget("home", temporary = false), reverseTarget(SampleFavourites, "work", fromTemporary = false))
        assertEquals(ReverseTarget("work", temporary = false), reverseTarget(SampleFavourites, "home", fromTemporary = false))
    }

    @Test
    fun reverseWithoutAWayBackShowsATemporaryViewAndComesBack() {
        // Airport (ZD → SHL) has no SHL → ZD favourite.
        assertEquals(ReverseTarget("airport", temporary = true), reverseTarget(SampleFavourites, "airport", fromTemporary = false))
        assertEquals(ReverseTarget("airport", temporary = false), reverseTarget(SampleFavourites, "airport", fromTemporary = true))

        val subject = RouteSubject.reversedOf(SampleFavourites.first { it.id == "airport" })
        assertEquals(RouteKey("SHL", "ZD"), subject.route)
        assertEquals("Schiphol Airport", subject.from.name)
        assertNull(subject.name)
        assertTrue(subject.isTemporary)
    }

    @Test
    fun aRouteSavedTwiceStillReversesToTheOtherDirection() {
        val twin = Favourite("work2", StationRef("ZD", "Zaandam"), StationRef("ASD", "Amsterdam Centraal"), "", FavouriteColorId.Ink)
        val favourites = SampleFavourites + twin
        assertEquals(ReverseTarget("home", temporary = false), reverseTarget(favourites, "work2", fromTemporary = false))
        assertNull(reverseTarget(favourites, "gone", fromTemporary = false))
    }
}
