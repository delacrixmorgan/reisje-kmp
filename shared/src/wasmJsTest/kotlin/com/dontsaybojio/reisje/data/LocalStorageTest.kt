package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.platform.NoWidgets
import com.dontsaybojio.reisje.presentation.AppReset
import com.dontsaybojio.reisje.presentation.FirstLaunch
import com.dontsaybojio.reisje.presentation.NearestStationSource
import com.dontsaybojio.reisje.presentation.UndoDelete
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.browser.localStorage
import kotlinx.browser.window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.io.IOException
import org.w3c.dom.StorageEvent
import org.w3c.dom.StorageEventInit
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds

/** What the app stores, in this browser's real `localStorage`. The phones' counterparts are in `mobileTest`. */
class LocalStorageTest {

    private val directory = "reisje-test-${Random.nextInt(Int.MAX_VALUE)}"
    private val favouritesKey = "$directory/${DataStoreFavouritesRepository.FILE_NAME}"
    private val settingsKey = "$directory/${DataStoreSettingsRepository.FILE_NAME}"
    private val files = platformFileStore(directory)

    private val work = Favourite("work", StationRef("ZD", "Zaandam"), StationRef("ASD", "Amsterdam Centraal", "Amsterdam C."), "To work", FavouriteColorId.Blue)
    private val home = Favourite(
        "home", StationRef("ASD", "Amsterdam Centraal", "Amsterdam C."), StationRef("ZD", "Zaandam"), "", FavouriteColorId.Orange,
        OnTopRule(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), LocalTime(16, 0), LocalTime(20, 30)),
    )
    private val airport = Favourite("airport", StationRef("ZD", "Zaandam"), StationRef("SHL", "Schiphol Airport"), "Airport", FavouriteColorId.Green)

    /** Everything this test wrote, DataStore's version numbers too. */
    private fun ownKeys() = (0 until localStorage.length).mapNotNull { localStorage.key(it) }.filter { directory in it }

    @AfterTest
    fun cleanUp() = ownKeys().forEach { localStorage.removeItem(it) }

    /** Runs [use] in a scope like the app's, outside the test's virtual time. */
    private suspend fun <T> inApp(use: suspend (CoroutineScope) -> T): T = withContext(Dispatchers.Default) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            withTimeout(5.seconds) { use(scope) }
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
        }
    }

    private suspend fun favourites(scope: CoroutineScope) =
        DataStoreFavouritesRepository.create(directory, scope).also { repo -> repo.ready.first { it } }

    private suspend fun settings(scope: CoroutineScope) =
        DataStoreSettingsRepository.create(directory, scope).also { repo -> repo.ready.first { it } }

    /** The browser sends this to every tab except the one that wrote, so a test has to do it. */
    private fun tellOtherTabs(key: String?) {
        window.dispatchEvent(StorageEvent("storage", StorageEventInit(key = key)))
    }

    /** Fills the storage until not even one more character fits. */
    private fun fillStorage() {
        var size = 1 shl 22
        var n = 0
        while (size > 0) {
            try {
                localStorage.setItem("$directory-full-${n++}", "x".repeat(size))
            } catch (_: Throwable) {
                size /= 2
            }
        }
    }

    private fun emptyStorage() = ownKeys().filter { "$directory-full-" in it }.forEach { localStorage.removeItem(it) }

    // Round trip

    @Test
    fun favouritesAndSettingsSurviveAReload() = runTest {
        inApp { scope ->
            val repo = favourites(scope)
            repo.add(listOf(work, home, airport))
            repo.reorder(listOf("airport", "work", "home"))
            repo.awaitWritten()
            val settings = settings(scope)
            settings.update { it.copy(firstLaunchDone = true, language = AppLanguage.Dutch, theme = AppTheme.Dark) }
            settings.awaitWritten()
        }
        inApp { scope ->
            assertEquals(listOf(airport, work, home), favourites(scope).favourites.value)
            assertEquals(AppSettings(firstLaunchDone = true, language = AppLanguage.Dutch, theme = AppTheme.Dark), settings(scope).settings.value)
        }
    }

    @Test
    fun filesAreKeptApartFromOtherPagesOnTheSameAddress() = runTest {
        localStorage.setItem("$directory-other", "not ours")
        assertNull(files.read("stations.json"))
        files.write("stations.json", "één")
        files.write("departures-ZD-ASD.json", "{}")
        assertEquals("één", files.read("stations.json"))
        assertEquals(setOf("stations.json", "departures-ZD-ASD.json"), files.names().toSet())
        files.delete("stations.json")
        files.delete("stations.json")
        assertEquals(listOf("departures-ZD-ASD.json"), files.names())
        assertEquals("not ours", localStorage.getItem("$directory-other"))
    }

    // Unreadable data

    @Test
    fun unreadableDataStartsOverAndCanBeWrittenAgain() = runTest {
        // Not base64, which DataStore writes; and base64 that isn't our JSON ("not json").
        for (garbage in listOf("{not base64", "bm90IGpzb24=")) {
            localStorage.setItem(favouritesKey, garbage)
            localStorage.setItem(settingsKey, garbage)
            inApp { scope ->
                assertEquals(AppSettings(), settings(scope).settings.value)
                val repo = favourites(scope)
                assertEquals(emptyList(), repo.favourites.value)
                repo.add(listOf(work))
                repo.awaitWritten()
            }
            assertEquals(listOf(work), inApp { favourites(it).favourites.value })
        }
    }

    // Storage full

    @Test
    fun aFullStorageThrowsAnIOExceptionAndKeepsWhatWasThere() = runTest {
        files.write("stations.json", "old")
        fillStorage()
        assertFailsWith<IOException> { files.write("stations.json", "x".repeat(1000)) }
        assertEquals("old", files.read("stations.json"))
    }

    @Test
    fun aRouteAddedWhileTheStorageIsFullIsStoredOnceThereIsRoom() = runTest {
        inApp { scope ->
            val repo = favourites(scope)
            repo.add(listOf(work))
            repo.awaitWritten()

            fillStorage()
            repo.add(listOf(home))
            repo.awaitWritten()
            assertEquals(listOf(work, home), repo.favourites.value, "still shown")

            emptyStorage()
            repo.add(listOf(airport))
            repo.awaitWritten()
        }
        assertEquals(listOf(work, home, airport), inApp { favourites(it).favourites.value })
    }

    // Two tabs

    @Test
    fun aTabFollowsAChangeMadeInAnother() = runTest {
        inApp { scope ->
            val (one, two) = favourites(scope) to favourites(scope)
            one.add(listOf(work, home))
            one.awaitWritten()
            tellOtherTabs(favouritesKey)
            two.favourites.first { it == listOf(work, home) }

            one.delete("work")
            one.awaitWritten()
            tellOtherTabs(favouritesKey)
            two.favourites.first { it == listOf(home) }

            // "Clear site data" and the like.
            localStorage.removeItem(favouritesKey)
            tellOtherTabs(null)
            two.favourites.first { it.isEmpty() }
        }
    }

    @Test
    fun aTabThatMissedAChangeDoesNotUndoIt() = runTest {
        inApp { scope ->
            val (one, two) = favourites(scope) to favourites(scope)
            one.add(listOf(work, home))
            one.awaitWritten()
            // No news from the browser: the second tab still has an empty list.
            assertEquals(emptyList(), two.favourites.value)
            two.add(listOf(airport))
            two.awaitWritten()
            assertEquals(listOf(work, home, airport), two.favourites.value)
        }
        assertEquals(listOf(work, home, airport), inApp { favourites(it).favourites.value })
    }

    // Reset app

    @Test
    fun resetLeavesNothingOfTheUserBehind() = runTest {
        localStorage.setItem("$directory-other", "not ours")
        inApp { scope ->
            val favourites = favourites(scope)
            val settings = settings(scope)
            val api = FakeNsApi().apply { tripsResults += Result.success(tripsOf(trip("2026-12-21T08:14"))) }
            val departures = DepartureRepository(api, files, Clock.System, scope, { "en" })
            val stations = StationRepository(api, files, Clock.System)
            val nearest = object : NearestStationSource {
                override suspend fun nearest(): StationRef? = null
                override suspend fun forget() {}
            }
            val reset = AppReset(favourites, settings, UndoDelete(favourites), departures, stations, nearest, widgetSync = null, files, NoWidgets, scope)

            favourites.add(listOf(work))
            settings.update { it.copy(firstLaunchDone = true, theme = AppTheme.Dark) }
            stations.stations()
            departures.refresh(RouteKey("ZD", "ASD"))
            assertNotNull(files.read(StationRepository.FILE_NAME))
            assertNotNull(files.read(DepartureRepository.fileName(RouteKey("ZD", "ASD"))))

            reset.start()
            reset.finished.first { it }
            favourites.awaitWritten()
            settings.awaitWritten()
            assertTrue(FirstLaunch(settings, favourites, stations, nearest, scope).shouldShow())
        }
        assertFalse(files.names().any { it == StationRepository.FILE_NAME || it == WidgetSnapshot.FILE_NAME || it.startsWith("departures-") }, files.names().toString())
        inApp { scope ->
            assertEquals(emptyList(), favourites(scope).favourites.value)
            assertEquals(AppSettings(), settings(scope).settings.value)
        }
        assertEquals("not ours", localStorage.getItem("$directory-other"))
    }
}
