@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.data

import com.dontsaybojio.reisje.domain.Countdown
import com.dontsaybojio.reisje.domain.CountdownState
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.testing.FakeNsApi
import com.dontsaybojio.reisje.testing.InMemoryFileStore
import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.trip
import com.dontsaybojio.reisje.testing.tripsOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class DepartureRepositoryTest {

    private val route = RouteKey("ZD", "ASD")
    private val start = ams("2026-12-21T08:12")
    private val api = FakeNsApi()
    private val store = InMemoryFileStore()

    private fun TestScope.repo(scope: CoroutineScope = backgroundScope, language: String = "en") =
        DepartureRepository(api, store, VirtualClock(start, testScheduler), scope, { language })

    /** Advances virtual time by [d] and runs whatever became due. */
    private fun TestScope.after(d: Duration) {
        advanceTimeBy(d)
        runCurrent()
    }

    private fun TestScope.observeIn(repo: DepartureRepository, into: MutableList<RouteDepartures>) =
        backgroundScope.launch { repo.observe(route).collect { into += it } }

    @Test
    fun opensWithAFetchAndOnlyDirectRunningTrainsComeThrough() = runTest {
        api.tripsResults += Result.success(
            tripsOf(
                trip("2026-12-21T08:14", cancelled = true),
                trip("2026-12-21T08:16", transfers = 1),
                trip("2026-12-21T08:19", type = "SPR"),
                trip("2026-12-21T08:29"),
            ),
        )
        val seen = mutableListOf<RouteDepartures>()
        observeIn(repo(language = "nl"), seen)
        runCurrent()

        val state = seen.last()
        assertEquals(listOf(ams("2026-12-21T08:19"), ams("2026-12-21T08:29")), state.departures.map { it.departure })
        assertEquals(start, state.fetchedAt)
        assertNull(state.error)
        assertEquals(FakeNsApi.TripsCall("ZD", "ASD", "nl", null), api.tripsCalls.single())

        // The cancelled 08:14 and the 08:16 with a transfer never appear: the 08:19 is next.
        val countdown = assertIs<CountdownState.Trains>(Countdown.state(state.departures, start))
        assertEquals(6, countdown.trains.first().minutesLeft)
        assertEquals("SPR", countdown.trains.first().departure.trainType)
    }

    @Test
    fun refreshesEveryMinuteWhileObservedAndStopsWhenNot() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        val job = observeIn(repo(), mutableListOf())
        runCurrent()
        assertEquals(1, api.tripsCalls.size)

        after(59.seconds)
        assertEquals(1, api.tripsCalls.size)
        after(1.seconds)
        assertEquals(2, api.tripsCalls.size)
        after(60.seconds)
        assertEquals(3, api.tripsCalls.size)

        job.cancel()
        after(10.minutes)
        assertEquals(3, api.tripsCalls.size, "no refreshes while no screen is visible")
    }

    @Test
    fun twoScreensOnTheSameRouteShareOneRefreshLoop() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        val repo = repo()
        observeIn(repo, mutableListOf())
        observeIn(repo, mutableListOf())
        runCurrent()
        after(60.seconds)
        assertEquals(2, api.tripsCalls.size)
    }

    @Test
    fun theFileCacheRecordsTheFetchTimeAndSurvivesARestart() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T08:29", delayMinutes = 2)))
        repo().refresh(route)
        val file = store.files.getValue(DepartureRepository.fileName(route))
        assertTrue(""""fetchedAtEpochSeconds":${start.epochSeconds}""" in file)

        // A new process 10 s later: the cache shows at once, with its fetch time, and isn't refetched yet.
        after(10.seconds)
        val fresh = repo()
        val cached = fresh.cached(route)
        assertEquals(start, cached.fetchedAt)
        assertEquals(listOf(ams("2026-12-21T08:19"), ams("2026-12-21T08:31")), cached.departures.map { it.departure })

        val seen = mutableListOf<RouteDepartures>()
        observeIn(fresh, seen)
        runCurrent()
        assertEquals(start, seen.first().fetchedAt)
        assertEquals(1, api.tripsCalls.size, "younger than 30 s: no fetch on open")
        after(50.seconds) // 60 s after the cached fetch
        assertEquals(2, api.tripsCalls.size)
    }

    @Test
    fun aCacheOlderThan30sIsRefetchedOnOpen() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        repo().refresh(route)
        after(40.seconds)
        observeIn(repo(), mutableListOf())
        runCurrent()
        assertEquals(2, api.tripsCalls.size)
    }

    @Test
    fun backsOffOnErrorsAndKeepsTheLastGoodTrains() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        api.tripsResults += Result.failure(IOException("offline"))
        val seen = mutableListOf<RouteDepartures>()
        observeIn(repo(), seen)
        runCurrent() // t = 0: success

        // From t = 60 every attempt fails: retries after 15 s, 30 s, 1 min, 2 min, 5 min, 5 min.
        val expectedCallTimes = listOf(60, 75, 105, 165, 285, 585, 885)
        var t = 0
        for ((i, at) in expectedCallTimes.withIndex()) {
            after((at - t - 1).seconds)
            assertEquals(i + 1, api.tripsCalls.size, "no call just before ${at}s")
            after(1.seconds)
            assertEquals(i + 2, api.tripsCalls.size, "a call at ${at}s")
            t = at
        }

        val state = seen.last()
        assertEquals(FetchError.Offline, state.error)
        assertEquals(7, state.failures)
        assertEquals(start, state.fetchedAt, "still the last good fetch")
        assertEquals(1, state.departures.size)
        assertEquals(false, state.refreshing)
    }

    @Test
    fun aSuccessAfterErrorsClearsTheErrorAndTheBackOff() = runTest {
        api.tripsResults += Result.failure(IOException("offline"))
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        val seen = mutableListOf<RouteDepartures>()
        observeIn(repo(), seen)
        runCurrent()
        assertEquals(FetchError.Offline, seen.last().error)

        after(15.seconds)
        assertNull(seen.last().error)
        assertEquals(0, seen.last().failures)
        after(59.seconds)
        assertEquals(2, api.tripsCalls.size)
        after(1.seconds)
        assertEquals(3, api.tripsCalls.size)
    }

    @Test
    fun pullToRefreshFetchesNowAndRestartsTheTimer() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        val repo = repo()
        val seen = mutableListOf<RouteDepartures>()
        observeIn(repo, seen)
        runCurrent()

        after(30.seconds)
        val result = repo.refresh(route)
        runCurrent()
        assertEquals(2, api.tripsCalls.size)
        assertEquals(start + 30.seconds, result.fetchedAt)
        assertEquals(start + 30.seconds, seen.last().fetchedAt, "observers see the pulled result")

        after(30.seconds) // t = 60: the old timer would have fired here
        assertEquals(2, api.tripsCalls.size)
        after(30.seconds) // t = 90: 60 s after the pull
        assertEquals(3, api.tripsCalls.size)
    }

    @Test
    fun laterTrainsPageFromTheLastShownDeparture() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44"), trip("2026-12-21T08:59", cancelled = true)))
        val later = repo().later(route, after = ams("2026-12-21T08:29"))
        assertEquals(listOf(ams("2026-12-21T08:44")), later.map { it.departure })
        assertEquals(ams("2026-12-21T08:29"), api.tripsCalls.single().dateTime)
        assertTrue(store.files.isEmpty(), "later trains aren't cached")
    }

    @Test
    fun aCorruptCacheFileIsIgnored() = runTest {
        store.files[DepartureRepository.fileName(route)] = "{oops"
        assertNull(repo().cached(route).fetchedAt)
    }

    @Test
    fun observeEmitsTheCacheBeforeTheNetworkAnswers() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        repo().refresh(route)
        after(5.minutes)
        api.tripsResults.clear()
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:29")))

        val first = repo().observe(route).first()
        assertEquals(listOf(ams("2026-12-21T08:19")), first.departures.map { it.departure })
    }
}
