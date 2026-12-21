@file:OptIn(ExperimentalCoroutinesApi::class)

package com.dontsaybojio.reisje.domain

import com.dontsaybojio.reisje.testing.VirtualClock
import com.dontsaybojio.reisje.testing.ams
import com.dontsaybojio.reisje.testing.train
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** PLAN.md phase 2 "Done when": a fake clock drives the countdown through 08:12 → "Now" → the next train. */
class CountdownClockTest {

    private fun Instant.hhmmss() = toLocalDateTime(Amsterdam).time.let {
        listOf(it.hour, it.minute, it.second).joinToString(":") { n -> n.toString().padStart(2, '0') }
    }

    private fun CountdownState.summary(): String = when (this) {
        CountdownState.NothingKnown -> "nothing"
        is CountdownState.NoMoreToday -> "tomorrow ${firstTomorrow.departure.toLocalDateTime(Amsterdam).time}"
        is CountdownState.Trains -> trains.joinToString { t ->
            "${t.departure.departure.toLocalDateTime(Amsterdam).time} ${if (t.isLeavingNow) "Now" else "${t.minutesLeft} min"}"
        }
    }

    @Test
    fun fakeClockDrivesThroughNowToTheNextTrain() = runTest {
        val clock = VirtualClock(ams("2026-12-21T08:12"), testScheduler)
        val trains = listOf(train("2026-12-21T08:14", type = "IC"), train("2026-12-21T08:19", type = "SPR"))
        val seen = mutableListOf<String>()
        backgroundScope.launch {
            Countdown.states(flowOf(trains), clock).collect { seen += "${clock.now().hhmmss()} ${it.summary()}" }
        }

        advanceTimeBy(10.minutes)
        runCurrent()

        assertEquals(
            listOf(
                "08:12:00 08:14 1 min, 08:19 6 min",
                "08:13:00 08:14 Now, 08:19 5 min",
                "08:14:00 08:14 Now, 08:19 4 min", // departed, still "Now" for a minute
                "08:15:00 08:19 3 min", // the next train has moved up
                "08:16:00 08:19 2 min",
                "08:17:00 08:19 1 min",
                "08:18:00 08:19 Now",
                "08:20:00 nothing",
            ),
            seen,
        )
    }

    @Test
    fun startsOverWhenNewDeparturesArrive() = runTest {
        val clock = VirtualClock(ams("2026-12-21T08:12:30"), testScheduler)
        val source = MutableStateFlow(listOf(train("2026-12-21T08:20")))
        val seen = mutableListOf<String>()
        backgroundScope.launch { Countdown.states(source, clock).collect { seen += "${clock.now().hhmmss()} ${it.summary()}" } }
        runCurrent()

        advanceTimeBy(10.seconds)
        source.value = listOf(train("2026-12-21T08:20", delayMinutes = 3))
        runCurrent()

        assertEquals(listOf("08:12:30 08:20 7 min", "08:12:40 08:23 10 min"), seen)
    }
}
