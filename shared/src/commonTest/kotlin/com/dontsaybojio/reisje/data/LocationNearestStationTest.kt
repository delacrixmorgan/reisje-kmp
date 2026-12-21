package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.platform.GeoFix
import com.dontsaybojio.reisje.testing.FakeLocation
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class LocationNearestStationTest {

    private val zaandam = GeoFix(52.4380, 4.8140, accuracyMeters = 35.0)
    private val api = FakeNsApi()

    private fun TestScope.source(location: FakeLocation): LocationNearestStation {
        val clock = VirtualClock(Instant.parse("2026-12-21T07:00:00Z"), testScheduler)
        return LocationNearestStation(location, StationRepository(api, InMemoryFileStore(), clock), clock, backgroundScope)
    }

    @Test
    fun notAllowedReadsNoLocationAndDownloadsNothing() = runTest {
        val location = FakeLocation(allowed = false, fix = zaandam)
        assertNull(source(location).nearest())
        assertEquals(0, location.readings)
        assertEquals(0, api.stationsCalls)
    }

    @Test
    fun findsTheNearestStationAndReusesItForTwoMinutes() = runTest {
        val location = FakeLocation(fix = zaandam)
        val source = source(location)
        assertEquals("ZD", source.nearest()?.code)
        assertEquals("ZD", source.nearest()?.code)
        assertEquals(1, location.readings)

        advanceTimeBy(3.minutes)
        location.fix = GeoFix(52.3790, 4.9000, accuracyMeters = 20.0)
        assertEquals("ASD", source.nearest()?.code)
        assertEquals(2, location.readings)
    }

    @Test
    fun noReadingOrAnApproximateOneGivesNothingAndTriesAgainNextTime() = runTest {
        val location = FakeLocation(fix = null)
        val source = source(location)
        assertNull(source.nearest())
        // Approximate (2 km) at Zaandam: Kogerveld could be nearer, so no suggestion.
        location.fix = GeoFix(52.4389, 4.8136, accuracyMeters = 2_000.0)
        assertNull(source.nearest())
        location.fix = zaandam
        assertEquals("ZD", source.nearest()?.code)
        assertEquals(3, location.readings)
    }

    @Test
    fun noStationListGivesNothing() = runTest {
        api.stationsResult = Result.failure(RuntimeException("offline"))
        assertNull(source(FakeLocation(fix = zaandam)).nearest())
    }
}
