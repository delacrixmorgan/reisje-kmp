package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.DirectTrains
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.RouteKey
import com.dontsaybojio.reisje.domain.StationEnd
import com.dontsaybojio.reisje.domain.StationRef
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable

/**
 * What New favourite (`04-new-favourite.png`) and Edit favourite (`11-edit-favourite.png`) are editing.
 * Pure: every rule about what can be saved lives here and in [FavouriteForm.issue].
 * Serializable, so [FavouriteFormViewModel] can keep an unsaved one when Android ends the app's process.
 */
@Serializable
data class FavouriteForm(
    val from: StationRef? = null,
    val to: StationRef? = null,
    /** From was filled in from the phone's location: shows the "Nearest" tag. */
    val fromIsNearest: Boolean = false,
    val color: FavouriteColorId = FavouriteColorId.Blue,
    val name: String = "",
    /** New favourite only: "Also save the way back". */
    val wayBack: Boolean = true,
    /** Edit favourite only: "Put on top at set times". */
    val onTopEnabled: Boolean = false,
    val onTopDays: Set<DayOfWeek> = DefaultOnTopDays,
    val onTopStart: LocalTime = DefaultOnTopStart,
    val onTopEnd: LocalTime = DefaultOnTopEnd,
) {
    val route: RouteKey? get() = if (from != null && to != null) RouteKey(from.code, to.code) else null

    fun station(end: StationEnd): StationRef? = if (end == StationEnd.From) from else to

    fun withStation(end: StationEnd, station: StationRef): FavouriteForm =
        if (end == StationEnd.From) copy(from = station, fromIsNearest = false) else copy(to = station)

    /** The "Nearest" tag belongs to From only, so it goes once the station moves. */
    fun swapped(): FavouriteForm = copy(from = to, to = from, fromIsNearest = false)

    /** The rule as it will be saved: null when the toggle is off or no day is chosen ("no days means never"). */
    val onTopRule: OnTopRule? get() = if (onTopEnabled && onTopDays.isNotEmpty()) OnTopRule(onTopDays, onTopStart, onTopEnd) else null

    /**
     * Why the route can't be saved as it stands, before asking NS: null when it can.
     * [editingId] is the favourite being edited, which may of course keep its own route.
     */
    fun issue(existing: List<Favourite>, editingId: String?): RouteIssue? {
        val route = route ?: return RouteIssue.Incomplete
        if (route.from == route.to) return RouteIssue.SameStation
        if (existing.any { it.id != editingId && it.route == route }) return RouteIssue.AlreadySaved
        return null
    }

    /** New favourite offers the way back unless it's already a favourite. */
    fun wayBackAvailable(existing: List<Favourite>): Boolean {
        val back = route?.reversed() ?: return true
        return existing.none { it.route == back }
    }

    companion object {
        val DefaultOnTopDays: Set<DayOfWeek> = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
        val DefaultOnTopStart = LocalTime(6, 0)
        val DefaultOnTopEnd = LocalTime(10, 0)

        fun of(f: Favourite) = FavouriteForm(
            from = f.from,
            to = f.to,
            color = f.color,
            name = f.name,
            wayBack = false,
            onTopEnabled = f.onTop != null,
            onTopDays = f.onTop?.days ?: DefaultOnTopDays,
            onTopStart = f.onTop?.start ?: DefaultOnTopStart,
            onTopEnd = f.onTop?.end ?: DefaultOnTopEnd,
        )

        /** Blue for the first favourite (DESIGN.md §2.1), then the first colour not in use yet. */
        fun defaultColor(existing: List<Favourite>): FavouriteColorId {
            val used = existing.mapTo(mutableSetOf()) { it.color }
            return FavouriteColorId.entries.firstOrNull { it !in used } ?: FavouriteColorId.Blue
        }
    }
}

enum class RouteIssue {
    /** From or To is still empty: Save is off, with no message. */
    Incomplete,
    SameStation,
    AlreadySaved,
}

/** The line under the route field. */
sealed interface RouteStatus {
    data object None : RouteStatus
    data object Checking : RouteStatus
    data class Problem(val issue: RouteIssue) : RouteStatus
    data object NoDirectTrains : RouteStatus

    /** Couldn't ask NS: saving is still allowed. */
    data object CheckFailed : RouteStatus
}

/**
 * The status line and whether Save is on.
 * [check] is NS's answer for the form's route, or null while it's being asked (or not asked yet).
 * [unchanged] is an edited favourite keeping its stations: nothing to check.
 */
internal fun routeStatus(issue: RouteIssue?, check: DirectTrains?, unchanged: Boolean): RouteStatus = when {
    issue == RouteIssue.Incomplete -> RouteStatus.None
    issue != null -> RouteStatus.Problem(issue)
    unchanged -> RouteStatus.None
    check == null -> RouteStatus.Checking
    check == DirectTrains.No -> RouteStatus.NoDirectTrains
    check == DirectTrains.Unknown -> RouteStatus.CheckFailed
    else -> RouteStatus.None
}

/** Save stays on while NS is being asked: pressing it waits for the answer. */
internal fun canSave(issue: RouteIssue?, status: RouteStatus): Boolean = issue == null && status != RouteStatus.NoDirectTrains
