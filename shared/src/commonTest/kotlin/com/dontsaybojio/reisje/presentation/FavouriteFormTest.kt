@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.SavedStateHandle
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.DirectTrainCheck
import com.dontsaybojio.reisje.data.DirectTrains
import com.dontsaybojio.reisje.data.InMemoryFavouritesRepository
import com.dontsaybojio.reisje.data.SampleFavourites
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationEnd
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.io.IOException
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FavouriteFormTest {

    private val zd = StationRef("ZD", "Zaandam")
    private val asd = StationRef("ASD", "Amsterdam Centraal", "Amsterdam C.")
    private val hlm = StationRef("HLM", "Haarlem")
    private val shl = StationRef("SHL", "Schiphol Airport")

    // --- Pure rules ---

    @Test
    fun whatStopsARouteFromBeingSaved() {
        val existing = SampleFavourites // work ZD→ASD, home ASD→ZD, airport ZD→SHL
        assertEquals(RouteIssue.Incomplete, FavouriteForm(from = zd).issue(existing, null))
        assertEquals(RouteIssue.SameStation, FavouriteForm(from = zd, to = zd).issue(existing, null))
        assertEquals(RouteIssue.AlreadySaved, FavouriteForm(from = zd, to = asd).issue(existing, null))
        // Editing "To work" may keep its own stations…
        assertNull(FavouriteForm(from = zd, to = asd).issue(existing, editingId = "work"))
        // …but not take Airport's.
        assertEquals(RouteIssue.AlreadySaved, FavouriteForm(from = zd, to = shl).issue(existing, editingId = "work"))
        assertNull(FavouriteForm(from = zd, to = hlm).issue(existing, null))
    }

    @Test
    fun theWayBackIsOfferedOnlyWhenItIsntSavedYet() {
        assertFalse(FavouriteForm(from = zd, to = asd).wayBackAvailable(SampleFavourites)) // Home is ASD → ZD
        assertTrue(FavouriteForm(from = zd, to = shl).wayBackAvailable(SampleFavourites))
        assertTrue(FavouriteForm().wayBackAvailable(SampleFavourites))
    }

    @Test
    fun theFirstFavouriteIsBlueThenTheFirstUnusedColour() {
        assertEquals(FavouriteColorId.Blue, FavouriteForm.defaultColor(emptyList()))
        assertEquals(FavouriteColorId.Ink, FavouriteForm.defaultColor(SampleFavourites)) // blue, orange, green taken
        val all = SampleFavourites + SampleFavourites[0].copy(id = "x", color = FavouriteColorId.Ink)
        assertEquals(FavouriteColorId.Blue, FavouriteForm.defaultColor(all))
    }

    @Test
    fun onTopWithNoDaysIsSavedAsOff() {
        val form = FavouriteForm(onTopEnabled = true, onTopDays = emptySet())
        assertNull(form.onTopRule)
        assertNull(form.copy(onTopEnabled = false, onTopDays = setOf(DayOfWeek.MONDAY)).onTopRule)
        assertEquals(
            OnTopRule(setOf(DayOfWeek.SUNDAY), LocalTime(22, 0), LocalTime(1, 0)),
            form.copy(onTopDays = setOf(DayOfWeek.SUNDAY), onTopStart = LocalTime(22, 0), onTopEnd = LocalTime(1, 0)).onTopRule,
        )
    }

    @Test
    fun statusLineAndSave() {
        assertEquals(RouteStatus.None, routeStatus(RouteIssue.Incomplete, null, unchanged = false))
        assertEquals(RouteStatus.Checking, routeStatus(null, null, unchanged = false))
        assertEquals(RouteStatus.NoDirectTrains, routeStatus(null, DirectTrains.No, unchanged = false))
        assertEquals(RouteStatus.CheckFailed, routeStatus(null, DirectTrains.Unknown, unchanged = false))
        assertEquals(RouteStatus.None, routeStatus(null, null, unchanged = true))
        assertFalse(canSave(null, RouteStatus.NoDirectTrains))
        assertFalse(canSave(RouteIssue.AlreadySaved, RouteStatus.Problem(RouteIssue.AlreadySaved)))
        assertTrue(canSave(null, RouteStatus.Checking)) // Save waits for the answer
        assertTrue(canSave(null, RouteStatus.CheckFailed)) // offline: saving is still allowed
    }

    @Test
    fun theNextWeekdayMorningSkipsTheWeekend() {
        assertEquals(ams("2026-12-28T07:59"), DirectTrainCheck.nextWeekdayMorning(ams("2026-12-25T23:30"))) // Friday → Monday
        assertEquals(ams("2026-12-22T07:59"), DirectTrainCheck.nextWeekdayMorning(ams("2026-12-21T01:00"))) // Monday → Tuesday
    }

    // --- The ViewModel, on fake NS answers ---

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private class Setup(
        val vm: FavouriteFormViewModel,
        val favourites: InMemoryFavouritesRepository,
        val api: FakeNsApi,
    )

    private fun TestScope.setup(
        existing: List<com.dontsaybojio.reisje.domain.Favourite> = emptyList(),
        editing: String? = null,
        nearest: StationRef? = null,
        savedState: SavedStateHandle = SavedStateHandle(),
    ): Setup {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val clock = VirtualClock(ams("2026-12-21T08:12"), testScheduler)
        val api = FakeNsApi().apply {
            tripsByRoute["ZD" to "ASD"] = Result.success(tripsOf(trip("2026-12-21T08:19")))
            tripsByRoute["ASD" to "ZD"] = Result.success(tripsOf(trip("2026-12-21T08:18")))
            tripsByRoute["ZD" to "SHL"] = Result.success(tripsOf(trip("2026-12-21T08:25")))
            // Zaandam → Haarlem: every trip has a transfer, now and on Tuesday morning.
            tripsByRoute["ZD" to "HLM"] = Result.success(tripsOf(trip("2026-12-21T08:20", transfers = 1)))
            tripsByRoute["ZD" to "UT"] = Result.failure(IOException("offline"))
        }
        val store = InMemoryFileStore()
        val departures = DepartureRepository(api, store, clock, backgroundScope, { "en" })
        val favourites = InMemoryFavouritesRepository(existing)
        val vm = FavouriteFormViewModel(
            favouriteId = editing,
            favourites = favourites,
            stations = StationRepository(api, store, clock),
            directTrains = DirectTrainCheck(departures, clock),
            nearestStation = { nearest },
            undoDelete = UndoDelete(favourites),
            savedState = savedState,
        )
        runCurrent()
        return Setup(vm, favourites, api)
    }

    private fun TestScope.pick(vm: FavouriteFormViewModel, end: StationEnd, query: String, code: String) {
        vm.startSearch(end)
        vm.setQuery(query)
        runCurrent()
        val option = vm.uiState.value.search.results.first { it.station.code == code }
        vm.choose(option.station)
        runCurrent()
    }

    @Test
    fun aNewFavouriteWithItsWayBack() = runTest {
        val s = setup()
        val vm = s.vm
        // Opens searching From, blue for the first favourite.
        assertEquals(StationEnd.From, vm.uiState.value.search.end)
        assertEquals(FavouriteColorId.Blue, vm.uiState.value.form.color)

        pick(vm, StationEnd.From, "zaan", "ZD")
        // From chosen: search moves on to To.
        assertEquals(StationEnd.To, vm.uiState.value.search.end)
        vm.setQuery("ams c")
        runCurrent()
        assertEquals("ASD", vm.uiState.value.search.results.first().station.code)
        vm.chooseFirst("ams c") // the keyboard's search key
        runCurrent()

        assertNull(vm.uiState.value.search.end)
        assertEquals(RouteStatus.None, vm.uiState.value.status)
        assertTrue(vm.uiState.value.canSave)
        assertTrue(vm.uiState.value.wayBackAvailable)

        vm.setName("  To work ")
        vm.save()
        runCurrent()
        assertNotNull(vm.uiState.value.savedFavouriteId)
        val saved = s.favourites.favourites.value
        assertEquals(2, saved.size)
        assertEquals(RouteKey("ZD", "ASD"), saved[0].route)
        assertEquals("To work", saved[0].name)
        assertEquals("Amsterdam C.", saved[0].to.shortName)
        // The way back: same colour, no name.
        assertEquals(RouteKey("ASD", "ZD"), saved[1].route)
        assertEquals("", saved[1].name)
        assertEquals(saved[0].color, saved[1].color)
        assertTrue(saved[0].id != saved[1].id)
    }

    @Test
    fun theSearchKeyUsesTheFieldsTextNotResultsThatLagBehind() = runTest {
        val vm = setup().vm
        // A fast typist: the shown results are still for "z" when the search key is pressed.
        vm.setQuery("z")
        runCurrent()
        vm.chooseFirst("zaandam")
        runCurrent()
        assertEquals("ZD", vm.uiState.value.form.from?.code)
    }

    @Test
    fun aPairWithNoDirectTrainsCantBeSaved() = runTest {
        val vm = setup().vm
        pick(vm, StationEnd.From, "zaandam", "ZD")
        pick(vm, StationEnd.To, "haarlem", "HLM")
        assertEquals(RouteStatus.NoDirectTrains, vm.uiState.value.status)
        assertFalse(vm.uiState.value.canSave)
        vm.save()
        runCurrent()
        assertNull(vm.uiState.value.savedFavouriteId)

        // Swapping to a pair that has them clears it.
        pick(vm, StationEnd.To, "schiphol", "SHL")
        assertEquals(RouteStatus.None, vm.uiState.value.status)
        assertTrue(vm.uiState.value.canSave)
    }

    @Test
    fun offlineTheCheckFailsButSavingStillWorks() = runTest {
        val s = setup()
        pick(s.vm, StationEnd.From, "zaandam", "ZD")
        pick(s.vm, StationEnd.To, "utrecht", "UT")
        assertEquals(RouteStatus.CheckFailed, s.vm.uiState.value.status)
        s.vm.setWayBack(false)
        s.vm.save()
        runCurrent()
        assertEquals(listOf(RouteKey("ZD", "UT")), s.favourites.favourites.value.map { it.route })
    }

    @Test
    fun saveWaitsForTheCheckThatsOnItsWay() = runTest {
        val s = setup()
        s.vm.startSearch(StationEnd.From)
        s.vm.setQuery("zaandam")
        runCurrent()
        s.vm.choose(StationRef("ZD", "Zaandam"))
        s.vm.startSearch(StationEnd.To)
        s.vm.choose(StationRef("SHL", "Schiphol Airport"))
        // Saved straight away, before the check that's on its way has run.
        s.vm.save()
        runCurrent()
        assertNotNull(s.vm.uiState.value.savedFavouriteId)
        assertEquals(RouteKey("ZD", "SHL"), s.favourites.favourites.value.first().route)
    }

    @Test
    fun saveWhileCheckingAPairWithNoDirectTrainsDoesntSave() = runTest {
        val s = setup()
        s.vm.choose(StationRef("ZD", "Zaandam"))
        s.vm.startSearch(StationEnd.To)
        s.vm.choose(StationRef("HLM", "Haarlem"))
        s.vm.save()
        runCurrent()
        assertNull(s.vm.uiState.value.savedFavouriteId)
        assertTrue(s.favourites.favourites.value.isEmpty())
        assertEquals(RouteStatus.NoDirectTrains, s.vm.uiState.value.status)
    }

    @Test
    fun theNearestStationFillsFromAndSearchStartsAtTo() = runTest {
        val vm = setup(existing = SampleFavourites, nearest = StationRef("ZD", "Zaandam")).vm
        assertEquals("ZD", vm.uiState.value.form.from?.code)
        assertTrue(vm.uiState.value.form.fromIsNearest)
        assertEquals(StationEnd.To, vm.uiState.value.search.end)
        // Before typing, the stations already in your favourites are suggested.
        assertEquals(listOf("ZD", "ASD", "SHL"), vm.uiState.value.search.results.map { it.station.code })
        // Swapping moves the station away from From, and the "Nearest" tag goes.
        vm.swap()
        runCurrent()
        assertFalse(vm.uiState.value.form.fromIsNearest)
    }

    @Test
    fun editingKeepsTheIdAndPlaceAndStoresOnTopHours() = runTest {
        val s = setup(existing = SampleFavourites, editing = "work")
        val vm = s.vm
        assertNull(vm.uiState.value.search.end)
        assertEquals("To work", vm.uiState.value.form.name)
        // Unchanged stations need no check.
        assertEquals(RouteStatus.None, vm.uiState.value.status)

        vm.setOnTopEnabled(true)
        vm.toggleDay(DayOfWeek.FRIDAY) // Monday–Thursday left
        vm.setOnTopStart(LocalTime(7, 0))
        vm.setColor(FavouriteColorId.Ink)
        vm.save()
        runCurrent()

        val list = s.favourites.favourites.value
        assertEquals(listOf("work", "home", "airport"), list.map { it.id })
        val work = list[0]
        assertEquals(FavouriteColorId.Ink, work.color)
        assertEquals(OnTopRule(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY), LocalTime(7, 0), LocalTime(10, 0)), work.onTop)
        // No NS call was needed for unchanged stations.
        assertTrue(s.api.tripsCalls.isEmpty())
    }

    @Test
    fun editingCantTakeAnotherFavouritesRoute() = runTest {
        val vm = setup(existing = SampleFavourites, editing = "work").vm
        pick(vm, StationEnd.To, "schiphol", "SHL")
        assertEquals(RouteStatus.Problem(RouteIssue.AlreadySaved), vm.uiState.value.status)
        assertFalse(vm.uiState.value.canSave)
    }

    // --- After Android ended the app's process: a new ViewModel with the same saved state ---

    @Test
    fun anUnsavedNewFavouriteComesBackAndCanBeSaved() = runTest {
        val saved = SavedStateHandle()
        val before = setup(savedState = saved).vm
        pick(before, StationEnd.From, "zaandam", "ZD")
        pick(before, StationEnd.To, "schiphol", "SHL")
        before.setName("Airport")
        before.setColor(FavouriteColorId.Green)
        before.setWayBack(false)
        runCurrent()

        val s = setup(savedState = saved)
        assertEquals(before.uiState.value.form, s.vm.uiState.value.form)
        assertNull(s.vm.uiState.value.search.end)
        // NS is asked again about the restored route, so the status line doesn't stay on "checking".
        assertEquals(1, s.api.tripsCalls.size)
        assertEquals(RouteStatus.None, s.vm.uiState.value.status)
        s.vm.save()
        runCurrent()
        assertEquals("Airport", s.favourites.favourites.value.single().name)
    }

    @Test
    fun aHalfTypedSearchComesBackAndNearestLeavesItAlone() = runTest {
        val saved = SavedStateHandle()
        val before = setup(savedState = saved).vm
        before.setQuery("haar")
        runCurrent()

        val ui = setup(nearest = zd, savedState = saved).vm.uiState.value
        assertEquals(StationEnd.From, ui.search.end)
        assertEquals("HLM", ui.search.results.first().station.code)
        assertNull(ui.form.from)
    }

    @Test
    fun unsavedChangesToAFavouriteComeBack() = runTest {
        val saved = SavedStateHandle()
        val before = setup(existing = SampleFavourites, editing = "home", savedState = saved).vm
        before.toggleDay(DayOfWeek.SUNDAY)
        before.setOnTopEnd(LocalTime(21, 30))
        runCurrent()

        val after = setup(existing = SampleFavourites, editing = "home", savedState = saved).vm
        assertEquals(before.uiState.value.form, after.uiState.value.form)
        assertEquals(LocalTime(21, 30), after.uiState.value.form.onTopEnd)
        assertFalse(DayOfWeek.SUNDAY in after.uiState.value.form.onTopDays)
    }

    @Test
    fun undoTimesOutAfterFiveSeconds() = runTest {
        val favourites = InMemoryFavouritesRepository()
        val undo = UndoDelete(favourites, backgroundScope)
        undo.delete("home")
        advanceTimeBy(UndoDelete.TOAST_MILLIS - 1)
        assertEquals("home", undo.pending.value?.favourite?.id)
        // A second delete restarts the five seconds for its own toast.
        undo.delete("work")
        advanceTimeBy(UndoDelete.TOAST_MILLIS - 1)
        assertEquals("work", undo.pending.value?.favourite?.id)
        advanceTimeBy(2)
        assertNull(undo.pending.value)
    }
}
