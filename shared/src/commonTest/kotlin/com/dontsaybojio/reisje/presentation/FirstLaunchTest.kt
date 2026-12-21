package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.InMemoryFavouritesRepository
import com.dontsaybojio.reisje.data.InMemorySettingsRepository
import com.dontsaybojio.reisje.data.SampleFavourites
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.domain.StationRef
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock

class FirstLaunchTest {

    private val api = FakeNsApi()
    private val settings = InMemorySettingsRepository()
    private var nearestLookups = 0
    private val nearest = NearestStationSource { nearestLookups++; StationRef("ZD", "Zaandam") }

    private fun TestScope.firstLaunch(favourites: InMemoryFavouritesRepository = InMemoryFavouritesRepository(emptyList())) =
        FirstLaunch(settings, favourites, StationRepository(api, InMemoryFileStore(), Clock.System), nearest, backgroundScope)

    @Test
    fun showsOnAFreshInstallUntilNearestStationIsLeft() = runTest {
        val flow = firstLaunch()
        assertTrue(flow.shouldShow())
        flow.finish(locationAllowed = false)
        assertFalse(flow.shouldShow())
        assertTrue(settings.settings.value.firstLaunchDone)
    }

    @Test
    fun anInstallWithFavouritesNeverSeesIt() = runTest {
        assertFalse(firstLaunch(InMemoryFavouritesRepository(SampleFavourites)).shouldShow())
    }

    @Test
    fun welcomeFetchesTheStationList() = runTest {
        firstLaunch().started()
        runCurrent()
        assertEquals(1, api.stationsCalls)
    }

    @Test
    fun allowingLocationLooksUpTheNearestStationStraightAway() = runTest {
        val flow = firstLaunch()
        flow.finish(locationAllowed = false)
        runCurrent()
        assertEquals(0, nearestLookups)
        flow.finish(locationAllowed = true)
        runCurrent()
        assertEquals(1, nearestLookups)
    }

    @Test
    fun resetShowsItAgain() = runTest {
        val flow = firstLaunch()
        flow.finish(locationAllowed = false)
        flow.reset()
        assertTrue(flow.shouldShow())
    }
}
