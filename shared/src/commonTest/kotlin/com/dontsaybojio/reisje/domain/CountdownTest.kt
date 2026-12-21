package com.dontsaybojio.reisje.domain

import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.train
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class CountdownTest {

    private fun minutes(departure: String, now: String) = Countdown.minutesLeft(ams(departure), ams(now))

    private fun trains(state: CountdownState): List<Pair<Instant, Int>> =
        assertIs<CountdownState.Trains>(state).trains.map { it.departure.departure to it.minutesLeft }

    @Test
    fun roundsDown() {
        assertEquals(7, minutes("2026-12-21T08:20", "2026-12-21T08:12:40"))
        assertEquals(7, minutes("2026-12-21T08:20", "2026-12-21T08:12:01"))
        // Each number starts on its boundary: exactly 8 minutes before, it already shows 7.
        assertEquals(7, minutes("2026-12-21T08:20", "2026-12-21T08:12:00"))
        assertEquals(8, minutes("2026-12-21T08:20", "2026-12-21T08:11:59"))
        assertEquals(64, minutes("2026-12-21T09:20", "2026-12-21T08:15:30"))
    }

    @Test
    fun lastMinuteIsNow() {
        assertEquals(1, minutes("2026-12-21T08:20", "2026-12-21T08:18:59"))
        assertEquals(0, minutes("2026-12-21T08:20", "2026-12-21T08:19:00"))
        assertEquals(0, minutes("2026-12-21T08:20", "2026-12-21T08:19:59"))
        assertEquals(0, minutes("2026-12-21T08:20", "2026-12-21T08:20:30"))
    }

    @Test
    fun staysNowForAMinuteAfterDepartureThenTheNextTrainMovesUp() {
        val list = listOf(train("2026-12-21T08:20"), train("2026-12-21T08:25"))

        val leaving = assertIs<CountdownState.Trains>(Countdown.state(list, ams("2026-12-21T08:20:59")))
        assertEquals(true, leaving.trains.first().isLeavingNow)
        assertEquals(2, leaving.trains.size)

        assertEquals(listOf(ams("2026-12-21T08:25") to 3), trains(Countdown.state(list, ams("2026-12-21T08:21:00"))))
    }

    @Test
    fun countsToTheActualDepartureWhenDelayed() {
        val delayed = train("2026-12-21T08:20", delayMinutes = 4)
        assertEquals(listOf(ams("2026-12-21T08:24") to 11), trains(Countdown.state(listOf(delayed), ams("2026-12-21T08:12:30"))))
        // Two minutes after its planned time it hasn't left: still counting, not dropped.
        assertEquals(listOf(ams("2026-12-21T08:24") to 1), trains(Countdown.state(listOf(delayed), ams("2026-12-21T08:22:00"))))
    }

    @Test
    fun aDelayedTrainCanFallBehindTheNextOne() {
        val late = train("2026-12-21T08:20", delayMinutes = 10, type = "IC")
        val onTime = train("2026-12-21T08:25", type = "SPR")
        val state = assertIs<CountdownState.Trains>(Countdown.state(listOf(late, onTime), ams("2026-12-21T08:15")))
        assertEquals(listOf("SPR", "IC"), state.trains.map { it.departure.trainType })
    }

    @Test
    fun countsAcrossMidnight() {
        val list = listOf(train("2026-12-22T00:05"), train("2026-12-22T00:35"))
        assertEquals(
            listOf(ams("2026-12-22T00:05") to 8, ams("2026-12-22T00:35") to 38),
            trains(Countdown.state(list, ams("2026-12-21T23:56"))),
        )
    }

    @Test
    fun afterTheLastTrainShowsTheFirstOneTomorrow() {
        // 13-home-states.png: at 01:12 the 05:58 is "the first train tomorrow".
        val first = train("2026-12-22T05:58")
        val list = listOf(train("2026-12-22T00:35"), first)
        assertEquals(CountdownState.NoMoreToday(first), Countdown.state(list, ams("2026-12-22T01:12")))
        assertEquals(CountdownState.NoMoreToday(first), Countdown.state(listOf(first), ams("2026-12-21T23:50")))
        assertEquals(CountdownState.NoMoreToday(first), Countdown.state(listOf(first), ams("2026-12-22T03:59:59")))
        // A new travel day starts at 04:00: it is now simply the next train.
        assertEquals(listOf(ams("2026-12-22T05:58") to 117), trains(Countdown.state(listOf(first), ams("2026-12-22T04:00"))))
    }

    @Test
    fun onlyTodaysTrainsAreListed() {
        val list = listOf(train("2026-12-22T00:35"), train("2026-12-22T05:58"))
        assertEquals(listOf(ams("2026-12-22T00:35") to 22), trains(Countdown.state(list, ams("2026-12-22T00:12"))))
    }

    @Test
    fun nothingKnownWhenEmptyOrEveryTrainHasLeft() {
        assertEquals(CountdownState.NothingKnown, Countdown.state(emptyList(), ams("2026-12-21T08:00")))
        assertEquals(CountdownState.NothingKnown, Countdown.state(listOf(train("2026-12-21T08:00")), ams("2026-12-21T08:01")))
    }

    @Test
    fun springForwardCountsRealMinutes() {
        // 29 March 2026: 02:00 CET jumps to 03:00 CEST. 01:55 → 03:05 is 10 minutes, not 70.
        val now = Instant.parse("2026-03-29T00:55:00Z") // 01:55 +01:00
        val dep = Instant.parse("2026-03-29T01:05:00Z") // 03:05 +02:00
        assertEquals(9, Countdown.minutesLeft(dep, now))
        val state = Countdown.state(listOf(train("2026-03-29T03:05")), now)
        assertEquals(listOf(dep to 9), trains(state))
    }

    @Test
    fun fallBackCountsRealMinutes() {
        // 25 October 2026: 03:00 CEST falls back to 02:00 CET, so 02:10 happens twice.
        val now = Instant.parse("2026-10-25T00:50:00Z") // 02:50 +02:00, the first time round
        val dep = Instant.parse("2026-10-25T01:10:00Z") // 02:10 +01:00, the second time round
        val d = Departure(dep, null, dep + 11.minutes, null, 11, "IC", null)
        assertEquals(listOf(dep to 19), trains(Countdown.state(listOf(d), now)))
    }

    @Test
    fun travelDayStartsAt4() {
        assertEquals(kotlinx.datetime.LocalDate(2026, 12, 21), TravelDay.of(ams("2026-12-22T03:59")))
        assertEquals(kotlinx.datetime.LocalDate(2026, 12, 22), TravelDay.of(ams("2026-12-22T04:00")))
        assertEquals(ams("2026-12-22T04:00"), TravelDay.nextStart(ams("2026-12-21T23:00")))
        assertEquals(ams("2026-12-22T04:00"), TravelDay.nextStart(ams("2026-12-22T01:00")))
        // On the day the clocks go back, 04:00 is still 04:00 local time.
        assertEquals(Instant.parse("2026-10-25T03:00:00Z"), TravelDay.nextStart(Instant.parse("2026-10-24T22:00:00Z")))
    }

    @Test
    fun nextChangeIsTheNextMinuteBoundaryOrDrop() {
        val list = listOf(train("2026-12-21T08:20"))
        assertEquals(ams("2026-12-21T08:13"), Countdown.nextChange(list, ams("2026-12-21T08:12:40")))
        assertEquals(ams("2026-12-21T08:14"), Countdown.nextChange(list, ams("2026-12-21T08:13")))
        assertEquals(ams("2026-12-21T08:21"), Countdown.nextChange(list, ams("2026-12-21T08:20:30")))
        assertEquals(null, Countdown.nextChange(list, ams("2026-12-21T08:21")))
    }
}
