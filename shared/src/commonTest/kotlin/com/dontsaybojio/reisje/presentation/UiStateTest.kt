@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.InMemoryFavouritesRepository
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.data.SampleFavourites
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Each screen's single `uiState`: every part of it reaches the screen, and it only works while collected. */
class UiStateTest {

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class Setup(scope: TestScope) {
        val clock = VirtualClock(ams("2026-12-21T08:12"), scope.testScheduler)
        val api = FakeNsApi().apply { tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T09:19"))) }
        val favourites = InMemoryFavouritesRepository()
        val departures = DepartureRepository(api, InMemoryFileStore(), clock, scope.backgroundScope, { "en" })
        val undo = UndoDelete(favourites)
    }

    private fun TestScope.setup(): Setup {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        return Setup(this)
    }

    @Test
    fun homeShowsTheSpinnerAndUndo() = runTest {
        val s = setup()
        val vm = HomeViewModel(s.favourites, s.departures, s.undo, s.clock)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        assertFalse(vm.uiState.value.refreshing)

        vm.refresh()
        runCurrent()
        assertTrue(vm.uiState.value.refreshing)
        advanceTimeBy(1.seconds)
        assertFalse(vm.uiState.value.refreshing)

        vm.delete("work")
        runCurrent()
        assertEquals("work", vm.uiState.value.pendingUndo?.favourite?.id)
        vm.undo()
        runCurrent()
        assertNull(vm.uiState.value.pendingUndo)
    }

    @Test
    fun routeHasItsSubjectFromTheStartAndLosesItOnDelete() = runTest {
        val s = setup()
        val vm = RouteViewModel("work", temporary = false, s.favourites, s.departures, s.undo, s.clock)
        // Before anything is collected: a null subject here would close the screen as it opens.
        assertEquals("work", vm.uiState.value.subject?.favouriteId)

        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        assertIs<CardState.Trains>(vm.uiState.value.content.header)

        vm.refresh()
        runCurrent()
        assertTrue(vm.uiState.value.refreshing)
        advanceTimeBy(1.seconds)
        assertFalse(vm.uiState.value.refreshing)

        vm.delete()
        runCurrent()
        assertNull(vm.uiState.value.subject)
    }

    @Test
    fun everyTapOnShowLaterTrainsAddsAPageUntilThereAreNoMore() = runTest {
        val s = setup()
        val vm = RouteViewModel("work", temporary = false, s.favourites, s.departures, s.undo, s.clock)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        assertEquals(1, vm.uiState.value.content.later.size)

        s.api.laterResult = Result.success(tripsOf(trip("2026-12-21T09:49")))
        vm.showLater()
        runCurrent()
        assertEquals(2, vm.uiState.value.content.later.size)

        s.api.laterResult = Result.success(tripsOf(trip("2026-12-21T10:19")))
        vm.showLater()
        runCurrent()
        assertEquals(3, vm.uiState.value.content.later.size)

        vm.showLater()
        runCurrent()
        assertEquals(3, vm.uiState.value.content.later.size)
        assertTrue(vm.uiState.value.content.pages.endReached)

        vm.refresh()
        runCurrent()
        assertFalse(vm.uiState.value.content.pages.endReached, "a refresh lets the button ask again")
    }

    @Test
    fun departuresStopRefreshingFiveSecondsAfterTheScreenGoesAway() = runTest {
        val s = setup()
        val vm = RouteViewModel("work", temporary = false, s.favourites, s.departures, s.undo, s.clock)
        val screen = backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        assertEquals(1, s.api.tripsCalls.size)

        // Visible: once a minute.
        advanceTimeBy(56.seconds)
        screen.cancel()
        // The next refresh would be 4 s later: still inside the 5 s grace.
        advanceTimeBy(4.5.seconds)
        assertEquals(2, s.api.tripsCalls.size)
        advanceTimeBy(10.minutes)
        assertEquals(2, s.api.tripsCalls.size)
    }

    @Test
    fun editModeFollowsTheListTheClockAndUndo() = runTest {
        val s = setup()
        val vm = EditFavouritesViewModel(s.favourites, s.undo, s.clock)
        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()

        vm.reorder(listOf("airport", "work", "home"))
        runCurrent()
        assertEquals(listOf("airport", "work", "home"), vm.uiState.value.favourites.map { it.id })

        advanceTimeBy(61.seconds)
        assertEquals(ams("2026-12-21T08:13"), vm.uiState.value.now)

        vm.delete("work")
        runCurrent()
        assertEquals(listOf("airport", "home"), vm.uiState.value.favourites.map { it.id })
        assertEquals("work", vm.uiState.value.pendingUndo?.favourite?.id)
    }

    @Test
    fun editModeNamesTheFavouriteStandingInForTheBigCountdown() {
        val morning = ams("2026-12-21T08:12")
        val evening = ams("2026-12-21T17:00")
        assertNull(EditFavouritesViewModel.onTopNow(SampleFavourites, morning))
        assertEquals("home", EditFavouritesViewModel.onTopNow(SampleFavourites, evening))
        // Once it is the big countdown itself, nothing stands in for it.
        assertNull(EditFavouritesViewModel.onTopNow(SampleFavourites.sortedByDescending { it.id == "home" }, evening))
        assertNull(EditFavouritesViewModel.onTopNow(emptyList(), evening))
    }

    @Test
    fun addAWidgetPreviewsTheFavouritesTrainsAndClosesOnDelete() = runTest {
        val s = setup()
        val vm = AddWidgetViewModel("work", s.favourites, s.departures, s.clock)
        assertEquals("work", vm.uiState.value.favourite?.id)
        assertTrue(vm.uiState.value.preview.sample)

        backgroundScope.launch { vm.uiState.collect {} }
        runCurrent()
        assertFalse(vm.uiState.value.preview.sample)

        s.undo.delete("work")
        runCurrent()
        assertNull(vm.uiState.value.favourite)
    }
}
