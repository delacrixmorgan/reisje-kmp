@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.InMemoryFavouritesRepository
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

/** PLAN.md phase 3 "Done when": open the app at 08:12 and see the right next train for Zaandam → Amsterdam Centraal. */
class HomeViewModelTest {

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun openingAt0812ShowsTheRightNextTrainAndItCountsDown() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val clock = VirtualClock(ams("2026-12-21T08:12"), testScheduler)
        val api = FakeNsApi().apply {
            tripsByRoute["ZD" to "ASD"] = Result.success(
                tripsOf(
                    trip("2026-12-21T08:09"), // left already: NS still lists it
                    trip("2026-12-21T08:14", cancelled = true),
                    trip("2026-12-21T08:16", transfers = 1),
                    trip("2026-12-21T08:19", ride = 14, type = "SPR"),
                    trip("2026-12-21T08:23"),
                ),
            )
            tripsByRoute["ASD" to "ZD"] = Result.success(tripsOf(trip("2026-12-21T08:18")))
            tripsByRoute["ZD" to "SHL"] = Result.success(tripsOf(trip("2026-12-21T08:25", ride = 17, type = "SPR")))
        }
        val favourites = InMemoryFavouritesRepository()
        val departures = DepartureRepository(api, InMemoryFileStore(), clock, backgroundScope, { "en" })
        val vm = HomeViewModel(favourites, departures, UndoDelete(favourites), clock)
        val seen = mutableListOf<HomeContent>()
        backgroundScope.launch { vm.content.collect { seen += it } }
        runCurrent()

        val top = seen.last().top!!
        assertEquals("Zaandam", top.favourite.from.name)
        assertEquals("Amsterdam Centraal", top.favourite.to.name)
        val card = assertIs<CardState.Trains>(top.state)
        // The cancelled 08:14 and the 08:16 with a transfer never show: the 08:19 Sprinter is next.
        assertEquals(ams("2026-12-21T08:19"), card.first.departure.departure)
        assertEquals("SPR", card.first.departure.trainType)
        assertEquals(6, card.first.minutesLeft)

        advanceTimeBy(6.minutes)
        runCurrent()
        val leaving = assertIs<CardState.Trains>(seen.last().top!!.state)
        assertEquals(0, leaving.first.minutesLeft) // 08:18: "Now"
        assertEquals(4, leaving.next.first().minutesLeft) // 08:23 next up
    }

    @Test
    fun deleteThenUndoPutsTheFavouriteBack() = runTest {
        val favourites = InMemoryFavouritesRepository()
        val undo = UndoDelete(favourites)
        undo.delete("home")
        assertEquals(listOf("work", "airport"), favourites.favourites.value.map { it.id })
        assertEquals("home", undo.pending.value!!.favourite.id)

        undo.undo()
        assertEquals(listOf("work", "home", "airport"), favourites.favourites.value.map { it.id })
        assertNull(undo.pending.value)

        // A toast that times out only clears its own delete, not a newer one.
        undo.delete("work")
        val first = undo.pending.value!!
        undo.delete("airport")
        undo.dismiss(first)
        assertEquals("airport", undo.pending.value!!.favourite.id)
    }
}
