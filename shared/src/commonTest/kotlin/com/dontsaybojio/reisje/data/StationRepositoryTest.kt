package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class StationRepositoryTest {

    private class MutableClock(var now: Instant) : Clock {
        override fun now() = now
        operator fun plusAssign(d: Duration) { now += d }
    }

    private val clock = MutableClock(Instant.parse("2026-12-21T07:00:00Z"))
    private val api = FakeNsApi()
    private val store = InMemoryFileStore()
    private fun repo() = StationRepository(api, store, clock)

    @Test
    fun downloadsOnceThenUsesTheCacheForAWeek() = runTest {
        val repo = repo()
        assertEquals(17, repo.stations().size)
        assertEquals(1, api.stationsCalls)
        assertTrue(StationRepository.FILE_NAME in store.files)

        clock += 6.days
        repo.search("asd")
        assertEquals(1, api.stationsCalls)

        clock += 1.days
        repo.stations()
        assertEquals(2, api.stationsCalls)
    }

    @Test
    fun aListFromBeforeTheClockMovedBackIsDownloadedAgain() = runTest {
        repo().stations()
        clock += (-30).days
        val repo = repo()
        repo.stations()
        repo.stations()
        assertEquals(2, api.stationsCalls)
    }

    @Test
    fun aNewInstanceReadsTheFileInsteadOfTheNetwork() = runTest {
        repo().stations()
        clock += 3.days
        assertEquals("ASD", repo().byCode("asd")?.code)
        assertEquals(1, api.stationsCalls)
    }

    @Test
    fun anOldListIsStillUsedWhenTheDownloadFailsAndIsNotRetriedForAnHour() = runTest {
        repo().stations()
        clock += 8.days
        api.stationsResult = Result.failure(IOException("offline"))

        val repo = repo()
        assertEquals(17, repo.stations().size)
        assertEquals(2, api.stationsCalls)
        clock += 30.minutes
        repo.search("zaan")
        assertEquals(2, api.stationsCalls, "no new attempt within the hour")
        clock += 31.minutes
        repo.stations()
        assertEquals(3, api.stationsCalls)
    }

    @Test
    fun withNoListAtAllAFailedDownloadThrows() = runTest {
        api.stationsResult = Result.failure(IOException("offline"))
        assertFailsWith<IOException> { repo().stations() }
    }

    @Test
    fun aCorruptFileIsIgnored() = runTest {
        store.files[StationRepository.FILE_NAME] = "{not json"
        assertEquals(17, repo().stations().size)
        assertEquals(1, api.stationsCalls)
    }

    @Test
    fun aFailedWriteStillReturnsTheFreshList() = runTest {
        store.failWrites = true
        assertEquals(17, repo().stations().size)
    }

    @Test
    fun nearestUsesTheCachedList() = runTest {
        assertEquals("ZD", repo().nearest(52.4380, 4.8270)?.station?.code)
        clock += 1.hours
        assertEquals(1, api.stationsCalls)
    }
}
