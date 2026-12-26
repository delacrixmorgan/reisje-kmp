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
import kotlinx.coroutines.flow.MutableSharedFlow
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
        assertTrue(store.files.isEmpty(), "a page that follows on from nothing isn't cached")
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

    private suspend fun DepartureRepository.times() = cached(route).departures.map { it.departure }

    @Test
    fun laterTrainsAreKeptForOfflineAndSurviveARestart() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T08:29")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44"), trip("2026-12-21T08:59")))
        val repo = repo()
        repo.refresh(route)
        repo.later(route, after = ams("2026-12-21T08:29"))
        val all = listOf("08:19", "08:29", "08:44", "08:59").map { ams("2026-12-21T$it") }
        assertEquals(all, repo.times())
        assertEquals(all, repo().times(), "from the file")
        assertEquals(start, repo.cached(route).fetchedAt)

        // Offline at 08:40: both first-page trains have left, and there's still a countdown.
        api.tripsResults.clear()
        api.tripsResults += Result.failure(IOException("offline"))
        after(28.minutes)
        val offline = repo.refresh(route)
        assertEquals(FetchError.Offline, offline.error)
        val countdown = assertIs<CountdownState.Trains>(Countdown.state(offline.departures, start + 28.minutes))
        assertEquals(ams("2026-12-21T08:44"), countdown.trains.first().departure.departure)
    }

    @Test
    fun aNewFirstPageReplacesWhatItCoversAndNeverBringsBackACancelledTrain() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44"), trip("2026-12-21T08:59")))
        val repo = repo()
        repo.refresh(route)
        repo.later(route, after = ams("2026-12-21T08:19"))

        // The 08:29 is now late, and the last one in NS's answer, the 08:44, is cancelled.
        api.tripsResults.clear()
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T08:29", delayMinutes = 2), trip("2026-12-21T08:44", cancelled = true)))
        repo.refresh(route)
        assertEquals(listOf("08:19", "08:31", "08:59").map { ams("2026-12-21T$it") }, repo.times())

        // An answer without any trips leaves nothing.
        api.tripsResults.clear()
        api.tripsResults += Result.success(tripsOf())
        assertTrue(repo.refresh(route).departures.isEmpty())
    }

    @Test
    fun aPageThatDoesNotFollowOnIsNotKept() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-22T08:04")))
        val repo = repo()
        repo.refresh(route)
        assertEquals(1, repo.later(route, after = ams("2026-12-22T07:59")).size)
        assertEquals(listOf(ams("2026-12-21T08:19")), repo.times(), "or everything between would look like no trains")
    }

    @Test
    fun aSecondPageRenewsTheTrainsItCovers() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29"), trip("2026-12-21T08:44")))
        val repo = repo()
        repo.refresh(route)
        repo.later(route, after = ams("2026-12-21T08:19"))
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:29", cancelled = true), trip("2026-12-21T08:44", delayMinutes = 5)))
        repo.later(route, after = ams("2026-12-21T08:19"))
        assertEquals(listOf("08:19", "08:49").map { ams("2026-12-21T$it") }, repo.times())
    }

    private fun laterCalls() = api.tripsCalls.count { it.dateTime != null }

    @Test
    fun fetchesAheadOnlyWhenTrainsRunOutSoonAndAtMostEveryTenMinutes() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T08:29")))
        api.laterResult = Result.failure(IOException("offline"))
        val repo = repo()
        repo.fetchAhead(route)
        assertEquals(0, api.tripsCalls.size, "nothing known yet")

        repo.refresh(route)
        repo.fetchAhead(route)
        assertEquals(1, laterCalls())
        assertEquals(ams("2026-12-21T08:29"), api.tripsCalls.last().dateTime)
        assertNull(repo.cached(route).error, "a failed second page isn't an error on screen")

        after(5.minutes)
        repo.refresh(route)
        repo.fetchAhead(route)
        assertEquals(1, laterCalls(), "not again within 10 minutes, though it failed")

        after(5.minutes)
        repo.fetchAhead(route)
        assertEquals(1, laterCalls(), "the first page is 5 minutes old")
        api.laterResult = Result.success(tripsOf(trip("2026-12-21T08:44"), trip("2026-12-21T09:14")))
        repo.refresh(route)
        repo.fetchAhead(route)
        assertEquals(2, laterCalls())

        after(10.minutes) // 08:32, known until 09:14 (42 minutes): it asks again, from NS's last first page.
        repo.refresh(route)
        repo.fetchAhead(route)
        assertEquals(3, laterCalls())
        assertEquals(ams("2026-12-21T08:29"), api.tripsCalls.last().dateTime)
    }

    @Test
    fun doesNotFetchAheadWithEnoughTrains() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19"), trip("2026-12-21T08:57")))
        val repo = repo()
        repo.refresh(route)
        repo.fetchAhead(route)
        assertEquals(0, laterCalls())
    }

    @Test
    fun aClockMovedBackDoesNotStopTheRefreshes() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        val clock = VirtualClock(start, testScheduler)
        val repo = DepartureRepository(api, store, clock, backgroundScope, { "en" })
        val job = observeIn(repo, mutableListOf())
        runCurrent()
        job.cancel()
        runCurrent()

        clock.changed = (-60).minutes
        observeIn(repo, mutableListOf())
        runCurrent()
        assertEquals(2, api.tripsCalls.size, "a fetch from the future isn't fresh")
        after(60.seconds)
        assertEquals(3, api.tripsCalls.size, "and it's back to once a minute")

        // The same after a failure, and with the times from the file.
        api.tripsResults.clear()
        api.tripsResults += Result.failure(IOException("offline"))
        after(60.seconds)
        assertEquals(4, api.tripsCalls.size)
        clock.changed = (-120).minutes
        after(15.seconds)
        val calls = api.tripsCalls.size
        assertTrue(calls in 5..6, "$calls: the back-off doesn't wait an hour")
        observeIn(DepartureRepository(api, store, clock, backgroundScope, { "en" }), mutableListOf())
        runCurrent()
        assertEquals(calls + 1, api.tripsCalls.size)
    }

    /** A repository that is woken up (a browser tab that's looked at again) by the returned flow. */
    private fun TestScope.wakingRepo(): Pair<DepartureRepository, MutableSharedFlow<Unit>> {
        val wakeUps = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        return DepartureRepository(api, store, VirtualClock(start, testScheduler), backgroundScope, { "en" }, wakeUps = wakeUps) to wakeUps
    }

    @Test
    fun wakingUpFetchesUnlessTheTrainsAreFresh() = runTest {
        api.tripsResults += Result.success(tripsOf(trip("2026-12-21T08:19")))
        val (repo, wakeUps) = wakingRepo()
        observeIn(repo, mutableListOf())
        runCurrent()

        after(29.seconds)
        wakeUps.emit(Unit)
        runCurrent()
        assertEquals(1, api.tripsCalls.size, "younger than 30 s")
        after(11.seconds)
        wakeUps.emit(Unit)
        runCurrent()
        assertEquals(2, api.tripsCalls.size)
        after(59.seconds)
        assertEquals(2, api.tripsCalls.size)
        after(1.seconds)
        assertEquals(3, api.tripsCalls.size, "then once a minute again")
    }

    @Test
    fun wakingUpEndsTheBackOffAfterNoConnection() = runTest {
        api.tripsResults += Result.failure(IOException("offline"))
        val (repo, wakeUps) = wakingRepo()
        val screen = observeIn(repo, mutableListOf())
        runCurrent()
        after(5.minutes)
        val failed = api.tripsCalls.size
        after(1.seconds)
        assertEquals(failed, api.tripsCalls.size, "waiting for the back-off")
        wakeUps.emit(Unit)
        runCurrent()
        assertEquals(failed + 1, api.tripsCalls.size)

        // Also when the hidden screen had stopped, and starts again just after waking up.
        screen.cancel()
        after(20.seconds)
        wakeUps.emit(Unit)
        runCurrent()
        assertEquals(failed + 1, api.tripsCalls.size, "nothing is looking")
        observeIn(repo, mutableListOf())
        runCurrent()
        assertEquals(failed + 2, api.tripsCalls.size)
    }

    @Test
    fun wakingUpLeavesAFailingServerItsBackOff() = runTest {
        api.tripsResults += Result.failure(IllegalStateException("not an answer"))
        val (repo, wakeUps) = wakingRepo()
        observeIn(repo, mutableListOf())
        runCurrent()
        after(14.seconds)
        wakeUps.emit(Unit)
        runCurrent()
        assertEquals(1, api.tripsCalls.size)
        after(1.seconds)
        assertEquals(2, api.tripsCalls.size)
    }

    @Test
    fun deletesOnlyDepartureFilesNoFavouriteUses() = runTest {
        val names = listOf("departures-ZD-ASD.json", "departures-ASD-ZD.json", "departures-ZD-HLM.json", "stations.json", "favourites.json", "widget-snapshot.json")
        names.forEach { store.files[it] = "{}" }
        repo().deleteUnused(emptyList())
        assertEquals(names.toSet(), store.files.keys, "an empty list may be one that couldn't be read")
        repo().deleteUnused(listOf(route))
        assertEquals(names.toSet() - "departures-ZD-HLM.json", store.files.keys, "the way back stays")
    }
}
