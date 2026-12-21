package com.dontsaybojio.reisje.domain

import com.dontsaybojio.reisje.testing.ams
import kotlinx.datetime.DayOfWeek.FRIDAY
import kotlinx.datetime.DayOfWeek.MONDAY
import kotlinx.datetime.DayOfWeek.THURSDAY
import kotlinx.datetime.DayOfWeek.TUESDAY
import kotlinx.datetime.DayOfWeek.WEDNESDAY
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** 21 December 2026 is a Monday; the 25th a Friday, the 26th a Saturday. */
class OnTopScheduleTest {

    private fun fav(id: String, rule: OnTopRule? = null) =
        Favourite(id, StationRef("ZD", "Zaandam"), StationRef("ASD", "Amsterdam Centraal"), id, FavouriteColorId.Blue, rule)

    private fun rule(days: Set<DayOfWeek>, start: String, end: String) = OnTopRule(days, LocalTime.parse(start), LocalTime.parse(end))

    private val weekdays = setOf(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY)

    private fun topAt(favs: List<Favourite>, local: String) = OnTopSchedule.top(favs, ams(local))?.id

    @Test
    fun withoutRulesTheFirstFavouriteIsOnTop() {
        assertEquals("a", topAt(listOf(fav("a"), fav("b")), "2026-12-21T08:00"))
        assertEquals(null, topAt(emptyList(), "2026-12-21T08:00"))
    }

    @Test
    fun anActiveRuleOverridesTheManualOrder() {
        val favs = listOf(fav("home"), fav("work", rule(weekdays, "06:00", "10:00")))
        assertEquals("work", topAt(favs, "2026-12-21T06:00"))
        assertEquals("work", topAt(favs, "2026-12-21T09:59"))
        assertEquals("home", topAt(favs, "2026-12-21T10:00")) // the end is exclusive
        assertEquals("home", topAt(favs, "2026-12-21T05:59"))
        assertEquals("home", topAt(favs, "2026-12-26T08:00")) // Saturday
    }

    @Test
    fun whenRulesOverlapTheHigherFavouriteWins() {
        val favs = listOf(
            fav("default"),
            fav("a", rule(setOf(MONDAY), "07:00", "09:00")),
            fav("b", rule(setOf(MONDAY), "08:00", "12:00")),
        )
        assertEquals("a", topAt(favs, "2026-12-21T08:30"))
        assertEquals("b", topAt(favs, "2026-12-21T09:30"))
        assertEquals("default", topAt(favs, "2026-12-21T12:00"))
    }

    @Test
    fun aRangeAcrossMidnightBelongsToTheDayItStarts() {
        val favs = listOf(fav("default"), fav("late", rule(setOf(FRIDAY), "22:00", "01:00")))
        assertEquals("late", topAt(favs, "2026-12-25T23:00")) // Friday evening
        assertEquals("late", topAt(favs, "2026-12-26T00:30")) // early Saturday, still Friday's range
        assertEquals("default", topAt(favs, "2026-12-26T01:00"))
        assertEquals("default", topAt(favs, "2026-12-25T00:30")) // early Friday belongs to Thursday
        assertEquals("default", topAt(favs, "2026-12-26T23:00")) // Saturday evening
    }

    @Test
    fun equalStartAndEndCoversTheWholeDay() {
        val favs = listOf(fav("default"), fav("all", rule(setOf(MONDAY), "00:00", "00:00")))
        assertEquals("all", topAt(favs, "2026-12-21T00:00"))
        assertEquals("all", topAt(favs, "2026-12-21T23:59"))
        assertEquals("default", topAt(favs, "2026-12-22T00:00"))
    }

    @Test
    fun noDaysMeansNever() {
        val favs = listOf(fav("default"), fav("x", rule(emptySet(), "00:00", "23:59")))
        assertEquals("default", topAt(favs, "2026-12-21T12:00"))
    }

    @Test
    fun orderedPutsTheTopFirstAndKeepsTheRestInOrder() {
        val favs = listOf(fav("a"), fav("b"), fav("c", rule(DayOfWeek.entries.toSet(), "16:00", "20:00")), fav("d"))
        assertEquals(listOf("c", "a", "b", "d"), OnTopSchedule.ordered(favs, ams("2026-12-21T17:00")).map { it.id })
        assertEquals(listOf("a", "b", "c", "d"), OnTopSchedule.ordered(favs, ams("2026-12-21T08:00")).map { it.id })
    }
}
