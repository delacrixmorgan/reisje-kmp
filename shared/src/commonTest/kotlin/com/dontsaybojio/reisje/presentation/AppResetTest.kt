@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppSettings
import com.dontsaybojio.reisje.data.AppTheme
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.InMemoryFavouritesRepository
import com.dontsaybojio.reisje.data.InMemorySettingsRepository
import com.dontsaybojio.reisje.data.NsApi
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.data.TripsResponseDto
import com.dontsaybojio.reisje.data.WidgetSync
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.platform.WidgetBridge
import com.dontsaybojio.reisje.platform.WidgetSize
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class AppResetTest {

    private val start = ams("2026-12-21T08:12")
    private val fake = FakeNsApi()
    private val store = InMemoryFileStore()
    private val favourites = InMemoryFavouritesRepository()
    private val settings = InMemorySettingsRepository(AppSettings(firstLaunchDone = true, language = AppLanguage.Dutch, theme = AppTheme.Dark))
    private val undo = UndoDelete(favourites)
    private val route = RouteKey("ZD", "ASD")

    /** Holds every trips answer back until it's completed, when set. */
    private var gate: CompletableDeferred<Unit>? = null
    private val api = object : NsApi by fake {
        override suspend fun trips(fromStation: String, toStation: String, lang: String, dateTime: Instant?): TripsResponseDto {
            gate?.await()
            return fake.trips(fromStation, toStation, lang, dateTime)
        }
    }

    private val bridge = object : WidgetBridge {
        var removed = 0
        override fun reloadWidgets() {}
        override val canPinWidgets = false
        override fun requestPinWidget(favouriteId: String, size: WidgetSize) = false
        override fun removeWidgets() {
            removed++
        }
    }

    private var forgotten = 0
    private val nearest = object : NearestStationSource {
        override suspend fun nearest(): StationRef? = null
        override suspend fun forget() {
            forgotten++
        }
    }

    private inner class Graph(scope: TestScope) {
        private val clock = VirtualClock(start, scope.testScheduler)
        val departures = DepartureRepository(api, store, clock, scope.backgroundScope, { "en" })
        val stations = StationRepository(api, store, clock)
        val sync = WidgetSync(favourites, settings, departures, store, bridge, clock, scope.backgroundScope)
        val reset = AppReset(favourites, settings, undo, departures, stations, nearest, sync, store, bridge, scope.backgroundScope)
    }

    init {
        fake.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:14"), trip("2026-12-21T08:19")))
    }

    @Test
    fun everythingStoredIsGoneAndTheAppStartsAtWelcome() = runTest {
        val g = Graph(this)
        g.stations.stations()
        g.departures.refresh(route)
        g.sync.write()
        store.files["widget-fetched.json"] = "{}"

        g.reset.start()
        runCurrent()

        assertTrue(g.reset.finished.value)
        assertEquals(emptyList(), favourites.favourites.value)
        assertEquals(AppSettings(), settings.settings.value)
        // Only the snapshot is left, and it's empty: iOS widgets that stay say there are no routes.
        assertEquals(setOf(WidgetSnapshot.FILE_NAME), store.files.keys)
        val snapshot = assertNotNull(WidgetSnapshot.decode(store.files[WidgetSnapshot.FILE_NAME]))
        assertEquals(emptyList(), snapshot.routes)
        assertNull(snapshot.language)
        assertEquals(1, bridge.removed)
        assertEquals(1, forgotten)
        assertTrue(FirstLaunch(settings, favourites, g.stations, nearest, backgroundScope).shouldShow())
    }

    @Test
    fun nothingIsLeftInMemoryEither() = runTest {
        val g = Graph(this)
        g.stations.stations()
        g.departures.refresh(route)
        g.reset.start()
        runCurrent()

        assertEquals(emptyList(), g.departures.cached(route).departures)
        g.stations.stations()
        assertEquals(2, fake.stationsCalls, "downloaded again")
    }

    @Test
    fun aFetchStillUnderWayDoesNotBringItsFileBack() = runTest {
        val g = Graph(this)
        val answer = CompletableDeferred<Unit>().also { gate = it }
        backgroundScope.launch { g.departures.refresh(route) }
        runCurrent()
        g.reset.start()
        runCurrent()
        assertTrue(g.reset.finished.value, "doesn't wait for the network")
        answer.complete(Unit)
        runCurrent()
        assertFalse(DepartureRepository.fileName(route) in store.files)
    }

    @Test
    fun undoCannotBringADeletedFavouriteBack() = runTest {
        val g = Graph(this)
        undo.delete("work")
        g.reset.start()
        runCurrent()
        assertNull(undo.pending.value)
        undo.undo()
        assertEquals(emptyList(), favourites.favourites.value)
    }

    @Test
    fun itCanRunAgainAfterTheNavigationTookIt() = runTest {
        val g = Graph(this)
        g.reset.start()
        g.reset.start()
        runCurrent()
        assertEquals(1, bridge.removed, "a double tap resets once")
        g.reset.consume()
        assertFalse(g.reset.finished.value)
        g.reset.start()
        runCurrent()
        assertTrue(g.reset.finished.value)
    }
}
