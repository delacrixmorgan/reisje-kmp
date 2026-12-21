package com.dontsaybojio.reisje.domain

import com.dontsaybojio.reisje.testing.ams
import kotlinx.datetime.toLocalDateTime
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes

class WidgetContentTest {

    /** A train leaving at [planned] (Amsterdam time), [delay] minutes late. */
    private fun item(planned: String, delay: Int = 0, type: String = "IC"): WidgetSnapshot.Item {
        val p = ams(planned)
        return WidgetSnapshot.Item((p + delay.minutes).epochSeconds, p.epochSeconds, 11, type)
    }

    private val morning = listOf(
        item("2026-12-21T08:14"),
        item("2026-12-21T08:19", type = "SPR"),
        item("2026-12-21T08:23"),
        item("2026-12-21T08:29", type = "SPR"),
        item("2026-12-21T08:33"),
    )

    @Test
    fun nextTrainBigThenThreeInThePanel() {
        val c = assertIs<WidgetContent.Trains>(WidgetCountdown.content(morning, ams("2026-12-21T08:12:30")))
        assertEquals(1, c.next.minutesLeft)
        assertEquals(ams("2026-12-21T08:14"), c.next.departure)
        assertEquals(listOf(6, 10, 16), c.later.map { it.minutesLeft })
        assertEquals(listOf("SPR", "IC", "SPR"), c.later.map { it.trainType })
    }

    @Test
    fun countsToTheActualDeparture() {
        val c = assertIs<WidgetContent.Trains>(WidgetCountdown.content(listOf(item("2026-12-21T08:14", delay = 3)), ams("2026-12-21T08:12")))
        assertEquals(4, c.next.minutesLeft)
    }

    @Test
    fun nowForAMinuteAfterDepartureThenTheNextMovesUp() {
        val leaving = assertIs<WidgetContent.Trains>(WidgetCountdown.content(morning, ams("2026-12-21T08:14:30")))
        assertEquals(0, leaving.next.minutesLeft)
        val moved = assertIs<WidgetContent.Trains>(WidgetCountdown.content(morning, ams("2026-12-21T08:15")))
        assertEquals(ams("2026-12-21T08:19"), moved.next.departure)
    }

    @Test
    fun firstTrainTomorrowAfterTheLastOneTonight() {
        val items = listOf(item("2026-12-22T05:58", type = "SPR"))
        val c = assertIs<WidgetContent.FirstTomorrow>(WidgetCountdown.content(items, ams("2026-12-22T01:12")))
        assertEquals(ams("2026-12-22T05:58"), c.train.departure)
    }

    @Test
    fun noTimesWhenEveryKnownTrainHasLeft() {
        assertEquals(WidgetContent.NoTimes, WidgetCountdown.content(morning, ams("2026-12-21T09:00")))
        assertEquals(WidgetContent.NoTimes, WidgetCountdown.content(emptyList(), ams("2026-12-21T09:00")))
    }

    @Test
    fun nextChangeIsTheNextMinuteBoundaryOfAnyTrain() {
        assertEquals(ams("2026-12-21T08:13"), WidgetCountdown.nextChange(morning, ams("2026-12-21T08:12:30")))
        assertNull(WidgetCountdown.nextChange(morning, ams("2026-12-21T09:00")))
    }

    @Test
    fun smallWidgetThenLineNeverWraps() {
        fun then(vararg minutes: Int) = WidgetCountdown.thenMinutes(minutes.map { WidgetTrain(ams("2026-12-21T08:00"), "IC", 11, it) })
        assertEquals(listOf(7, 11), then(7, 11, 17))
        assertEquals(listOf(3, 8), then(3, 8))
        // "then 13, 21" wrapped in 09-widgets.png: only the first one fits.
        assertEquals(listOf(13), then(13, 21))
        assertEquals(listOf(45), then(45, 75))
        assertEquals(emptyList(), then(75))
        assertEquals(emptyList(), then())
    }

    @Test
    fun ringFillsAsDepartureNears() {
        assertEquals(0f, WidgetCountdown.ringProgress(45))
        assertEquals(0f, WidgetCountdown.ringProgress(30))
        assertEquals(0.5f, WidgetCountdown.ringProgress(15))
        assertEquals(1f, WidgetCountdown.ringProgress(0))
    }

    @Test
    fun newerListWinsWhereTheyOverlapAndTheOlderOneExtendsIt() {
        val older = listOf(item("2026-12-21T08:14"), item("2026-12-21T08:19"), item("2026-12-21T08:29"), item("2026-12-21T08:44"))
        // A fresh first page: 08:19 is now 2 minutes late and 08:29 was cancelled.
        val newer = listOf(item("2026-12-21T08:19", delay = 2), item("2026-12-21T08:23"), item("2026-12-21T08:33"))
        val merged = WidgetCountdown.merge(newer, older)
        assertEquals(
            listOf("08:21", "08:23", "08:33", "08:44"),
            merged.map { it.departure.toLocalDateTime(Amsterdam).time.toString().take(5) },
        )
        assertEquals(emptyList(), WidgetCountdown.merge(emptyList(), older), "an empty answer is the truth")
        assertEquals(newer, WidgetCountdown.merge(newer, emptyList()))
    }

    @Test
    fun pruneDropsTrainsThatHaveLeftButKeepsNow() {
        val pruned = WidgetCountdown.prune(morning, ams("2026-12-21T08:19:30"))
        assertEquals(ams("2026-12-21T08:19"), pruned.first().departure, "still \"Now\"")
        assertEquals(4, pruned.size)
    }

    @Test
    fun snapshotFileHasEveryFieldForSwift() {
        val snapshot = WidgetSnapshot(
            writtenAtEpochSeconds = 1,
            routes = listOf(WidgetSnapshot.Route("work", "ZD", "ASD", "Zaandam", "Amsterdam C.", color = "blue", departures = morning.take(1))),
        )
        val text = WidgetSnapshot.encode(snapshot)
        assertContains(text, "\"version\":2")
        assertContains(text, "\"name\":\"\"")
        assertEquals(snapshot, WidgetSnapshot.decode(text))
        assertNull(WidgetSnapshot.decode(text.replace("\"version\":2", "\"version\":1")), "older files are ignored")
        assertNull(WidgetSnapshot.decode("{not json"))
        assertEquals(FavouriteColorId.Blue, snapshot.routes.single().colorId)
    }
}
