@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Amsterdam
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.platform.WidgetBridge
import com.dontsaybojio.reisje.platform.WidgetSize
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.toLocalDateTime
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WidgetSyncTest {

    private val start = ams("2026-12-21T08:12")
    private val api = FakeNsApi()
    private val store = InMemoryFileStore()
    private val bridge = CountingBridge()
    private val favourites = SlowFavourites(SampleFavourites)
    private val settings = InMemorySettingsRepository()

    private class CountingBridge : WidgetBridge {
        var reloads = 0
        override fun reloadWidgets() {
            reloads++
        }
        override val canPinWidgets = false
        override fun requestPinWidget(favouriteId: String, size: WidgetSize) = false
        override fun removeWidgets() {}
    }

    /** Favourites whose stored list takes a moment to read, like DataStore's. */
    private class SlowFavourites(initial: List<Favourite>) : FavouritesRepository by InMemoryFavouritesRepository(initial) {
        override val ready = MutableStateFlow(true)
    }

    private fun TestScope.departures() =
        DepartureRepository(api, store, VirtualClock(start, testScheduler), backgroundScope, { "en" })

    private fun TestScope.sync(departures: DepartureRepository = departures()) =
        WidgetSync(favourites, settings, departures, store, bridge, VirtualClock(start, testScheduler), backgroundScope)

    private fun snapshot(): WidgetSnapshot = assertNotNull(WidgetSnapshot.decode(store.files[WidgetSnapshot.FILE_NAME]))

    private fun WidgetSnapshot.times(id: String): List<String> =
        assertNotNull(route(id)).departures.map { Instant.fromEpochSeconds(it.departureEpochSeconds).toLocalDateTime(Amsterdam).time.toString() }

    private val zdAsd = "ZD" to "ASD"

    @Test
    fun everyFavouriteInOrderWithCompactNamesAndColour() = runTest {
        sync().write()
        val s = snapshot()
        assertEquals(listOf("work", "home", "airport"), s.routes.map { it.id })
        val home = s.routes[1]
        assertEquals("Amsterdam C.", home.from)
        assertEquals("Zaandam", home.to)
        assertEquals("ASD" to "ZD", home.fromCode to home.toCode)
        assertEquals("Home", home.name)
        assertEquals("orange", home.color)
        assertNull(home.fetchedAtEpochSeconds, "never fetched")
        assertEquals(1, bridge.reloads)
    }

    @Test
    fun nothingIsRewrittenWhenNothingChanged() = runTest {
        val sync = sync()
        sync.write()
        sync.write()
        assertEquals(1, bridge.reloads)
        favourites.reorder(listOf("airport"))
        sync.write()
        assertEquals(2, bridge.reloads)
        assertEquals("airport", snapshot().routes.first().id)
    }

    @Test
    fun widgetsFollowTheLanguagePickedInSettings() = runTest {
        sync().start()
        advanceTimeBy(1.seconds)
        assertNull(snapshot().language, "the phone's")
        settings.update { it.copy(language = AppLanguage.Dutch) }
        advanceTimeBy(1.seconds)
        assertEquals("nl", snapshot().language)
        assertEquals(2, bridge.reloads)
        settings.update { it.copy(theme = AppTheme.Dark) }
        advanceTimeBy(1.seconds)
        assertEquals(2, bridge.reloads, "widgets keep the phone's theme")
    }

    @Test
    fun backgroundRefreshFetchesTwoPagesForAboutAnHour() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19"), trip("2026-12-21T08:23")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:23"), trip("2026-12-21T08:29"), trip("2026-12-21T08:44"), trip("2026-12-21T09:05")))
        api.tripsResults += Result.success(tripsOf())
        val failures = sync().refresh(listOf("work"))

        assertEquals(0, failures)
        assertEquals(listOf("08:14", "08:19", "08:23", "08:29", "08:44", "09:05"), snapshot().times("work"))
        assertEquals(start.epochSeconds, snapshot().route("work")!!.fetchedAtEpochSeconds)
        // The second page asks NS for trains after the first page's last one.
        assertEquals(ams("2026-12-21T08:23"), api.tripsCalls.single { it.dateTime != null }.dateTime)
        assertEquals(listOf(RouteKey("ZD", "ASD")), api.tripsCalls.map { RouteKey(it.from, it.to) }.distinct(), "only the asked-for route")
    }

    @Test
    fun theAppsOwnFetchReplacesWhatItCoversAndKeepsTheSecondPage() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19"), trip("2026-12-21T08:23")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44")))
        val departures = departures()
        val sync = sync(departures)
        sync.refresh(listOf("work"))

        // Later, the app (Home on screen) fetches the first page again: 08:19 is now 3 minutes late.
        advanceTimeBy(60.seconds)
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19", delayMinutes = 3), trip("2026-12-21T08:29")))
        departures.refresh(RouteKey("ZD", "ASD"))
        sync.write()

        assertEquals(listOf("08:14", "08:22", "08:29", "08:44"), snapshot().times("work"))
    }

    @Test
    fun aCancelledLastTrainDoesNotComeBackFromTheOldList() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44")))
        val departures = departures()
        val sync = sync(departures)
        sync.refresh(listOf("work"))

        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19"), trip("2026-12-21T08:29", cancelled = true)))
        departures.refresh(RouteKey("ZD", "ASD"))
        sync.write()
        assertEquals(listOf("08:14", "08:19", "08:44"), snapshot().times("work"))
    }

    @Test
    fun everyBackgroundRefreshRenewsTheSecondPage() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44")))
        val sync = sync()
        sync.refresh(listOf("work"))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29", delayMinutes = 4), trip("2026-12-21T08:44")))
        sync.refresh(listOf("work"))
        assertEquals(ams("2026-12-21T08:19"), api.tripsCalls.last().dateTime, "after NS's first page, not after the trains kept from before")
        assertEquals(listOf("08:14", "08:19", "08:33", "08:44"), snapshot().times("work"))
    }

    @Test
    fun trainsFromBeforeTheClockMovedBackLoseToFreshOnes() = runTest {
        api.laterResult = Result.success(tripsOf())
        val clock = VirtualClock(start, testScheduler).apply { changed = 60.minutes }
        fun departures() = DepartureRepository(api, store, clock, backgroundScope, { "en" })
        fun sync(departures: DepartureRepository) = WidgetSync(favourites, settings, departures, store, bridge, clock, backgroundScope)
        // An hour ahead, these trains would have left: list later ones.
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T09:19"), trip("2026-12-21T09:29")))
        sync(departures()).refresh(listOf("work"))

        clock.changed = Duration.ZERO
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T09:19", delayMinutes = 3), trip("2026-12-21T09:29")))
        val departures = departures()
        val sync = sync(departures)
        departures.refresh(RouteKey("ZD", "ASD"))
        sync.write()
        assertEquals(listOf("08:19", "09:22", "09:29"), snapshot().times("work"))
        assertEquals(start.epochSeconds, snapshot().route("work")!!.fetchedAtEpochSeconds)
    }

    @Test
    fun startDeletesDepartureFilesNoFavouriteUses() = runTest {
        store.files["departures-ZD-HLM.json"] = "{}"
        favourites.ready.value = false
        sync().start()
        runCurrent()
        assertTrue("departures-ZD-HLM.json" in store.files, "not before the favourites are read")
        favourites.ready.value = true
        runCurrent()
        assertFalse("departures-ZD-HLM.json" in store.files)
    }

    @Test
    fun aFailedRefreshKeepsTheLastTrains() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf())
        val sync = sync()
        sync.refresh(listOf("work"))
        api.tripsByRoute[zdAsd] = Result.failure(IOException("offline"))
        assertEquals(1, sync.refresh(listOf("work")))
        assertEquals(listOf("08:14", "08:19"), snapshot().times("work"))
    }

    @Test
    fun trainsThatLeftAreDroppedFromTheFile() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf())
        val sync = sync()
        sync.refresh(listOf("work"))
        advanceTimeBy(270.seconds)
        sync.write()
        assertEquals(listOf("08:19"), snapshot().times("work"))
    }

    @Test
    fun aDeletedFavouriteLeavesTheSnapshotAndUndoBringsItBack() = runTest {
        val sync = sync()
        sync.write()
        val removed = assertNotNull(favourites.delete("home"))
        sync.write()
        assertNull(snapshot().route("home"))
        favourites.restore(removed)
        sync.write()
        assertEquals(listOf("work", "home", "airport"), snapshot().routes.map { it.id })
    }

    @Test
    fun aNewProcessKeepsTheSecondPageFromTheFile() = runTest {
        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:44")))
        sync().refresh(listOf("work"))

        // The app starts again: the second page comes from its files.
        val restarted = sync()
        restarted.write()
        assertEquals(listOf("08:14", "08:44"), snapshot().times("work"))
    }

    @Test
    fun startWaitsForTheStoredFavouritesThenFollowsChangesAndFetches() = runTest {
        favourites.ready.value = false
        val departures = departures()
        sync(departures).start()
        advanceTimeBy(5.seconds)
        runCurrent()
        assertNull(store.files[WidgetSnapshot.FILE_NAME], "never an empty list before the favourites are read")

        favourites.ready.value = true
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(3, snapshot().routes.size)

        favourites.delete("airport")
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(2, snapshot().routes.size)

        api.tripsByRoute[zdAsd] = Result.success(tripsOf(trip("2026-12-21T08:14")))
        departures.refresh(RouteKey("ZD", "ASD"))
        advanceTimeBy(1.seconds)
        runCurrent()
        assertEquals(listOf("08:14"), snapshot().times("work"))
    }
}
