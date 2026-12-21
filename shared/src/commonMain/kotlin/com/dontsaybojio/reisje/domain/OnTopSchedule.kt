package com.dontsaybojio.reisje.domain

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/**
 * Which favourite gets the main card ("Big countdown") right now.
 *
 * - Normally the first favourite in the manual order.
 * - A favourite whose [OnTopRule] is active overrides that.
 * - When several rules are active at once, the one highest in the manual order wins.
 */
object OnTopSchedule {

    fun top(favourites: List<Favourite>, now: Instant, zone: TimeZone = Amsterdam): Favourite? {
        val local = now.toLocalDateTime(zone)
        return favourites.firstOrNull { f -> f.onTop?.let { isActive(it, local) } == true }
            ?: favourites.firstOrNull()
    }

    /** The favourites as Home lists them: the top one first, the rest in manual order. */
    fun ordered(favourites: List<Favourite>, now: Instant, zone: TimeZone = Amsterdam): List<Favourite> {
        val top = top(favourites, now, zone) ?: return emptyList()
        return listOf(top) + favourites.filter { it.id != top.id }
    }

    fun isActive(rule: OnTopRule, now: LocalDateTime): Boolean {
        if (rule.days.isEmpty()) return false
        val day = now.date.dayOfWeek
        val time = now.time
        return when {
            rule.start == rule.end -> day in rule.days
            rule.start < rule.end -> day in rule.days && time >= rule.start && time < rule.end
            // Crosses midnight: the evening part on a chosen day, or the early-morning tail of one.
            else -> {
                val yesterday = now.date.minus(DatePeriod(days = 1)).dayOfWeek
                (day in rule.days && time >= rule.start) || (yesterday in rule.days && time < rule.end)
            }
        }
    }
}
