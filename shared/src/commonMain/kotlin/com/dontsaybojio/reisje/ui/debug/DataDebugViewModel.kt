package com.dontsaybojio.reisje.ui.debug

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.domain.Countdown
import com.dontsaybojio.reisje.domain.CountdownState
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.FavouriteColorId
import com.dontsaybojio.reisje.domain.NearbyStation
import com.dontsaybojio.reisje.domain.OnTopRule
import com.dontsaybojio.reisje.domain.OnTopSchedule
import com.dontsaybojio.reisje.domain.Station
import com.dontsaybojio.reisje.domain.StationRef
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Clock

/**
 * Debug only: drives the phase 2 data layer with three hard-coded favourites, so the repositories,
 * countdown and on-top rules can be watched on a real device before Home exists (phase 3).
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class DataDebugViewModel(
    private val departures: DepartureRepository,
    private val stations: StationRepository,
    private val clock: Clock,
) : ViewModel() {

    data class RouteRow(val favourite: Favourite, val data: RouteDepartures, val countdown: CountdownState, val onTop: Boolean)

    data class UiState(
        val rows: List<RouteRow> = emptyList(),
        val query: String = "",
        val stationStatus: String = "Station list: not loaded",
        val results: List<Station> = emptyList(),
        val nearest: Pair<String, NearbyStation?>? = null,
    )

    private val favourites = listOf(
        Favourite(
            "work", StationRef("ZD", "Zaandam"), StationRef("ASD", "Amsterdam Centraal"), "To work", FavouriteColorId.Blue,
            OnTopRule(setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY), LocalTime(6, 0), LocalTime(10, 0)),
        ),
        Favourite(
            "home", StationRef("ASD", "Amsterdam Centraal"), StationRef("ZD", "Zaandam"), "Home", FavouriteColorId.Orange,
            OnTopRule(DayOfWeek.entries.toSet(), LocalTime(16, 0), LocalTime(23, 0)),
        ),
        // No direct trains (PLAN.md's example): should always show "nothing known".
        Favourite("haarlem", StationRef("ZD", "Zaandam"), StationRef("HLM", "Haarlem"), "No direct trains", FavouriteColorId.Green),
    )

    /** Ticks on every minute so the on-top choice is re-evaluated. */
    private val minuteTicks = flow {
        while (true) {
            val now = clock.now()
            emit(now)
            val ms = now.toEpochMilliseconds()
            delay(60_000 - ms % 60_000)
        }
    }

    private val rows: StateFlow<List<RouteRow>> = run {
        val perRoute = favourites.map { f ->
            val data = departures.observe(f.route)
            val countdown = Countdown.states(data.map { it.departures }.distinctUntilChanged(), clock)
            combine(data, countdown) { d, c -> f to (d to c) }
        }
        combine(combine(perRoute) { it.toList() }, minuteTicks) { list, now ->
            val top = OnTopSchedule.top(favourites, now)
            OnTopSchedule.ordered(favourites, now).map { f ->
                val (d, c) = list.first { it.first.id == f.id }.second
                RouteRow(f, d, c, onTop = f.id == top?.id)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())

    fun refresh(f: Favourite) {
        viewModelScope.launch { departures.refresh(f.route) }
    }

    // Station search and nearest station

    private val query = MutableStateFlow("")
    private val stationStatus = MutableStateFlow(UiState().stationStatus)
    private val results: StateFlow<List<Station>> = query
        .debounce(150)
        .mapLatest { q -> runCatching { stations.search(q, limit = 8) }.getOrDefault(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), emptyList())
    private val nearest = MutableStateFlow<Pair<String, NearbyStation?>?>(null)

    val uiState: StateFlow<UiState> = combine(rows, query, stationStatus, results, nearest, ::UiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    init {
        viewModelScope.launch {
            val started = clock.now()
            stationStatus.value = runCatching { stations.stations() }.fold(
                { "Station list: ${it.size} stations (${it.count { s -> s.isDutch }} NL), ${(clock.now() - started).inWholeMilliseconds} ms" },
                { "Station list failed: ${it::class.simpleName}: ${it.message}" },
            )
        }
    }

    fun setQuery(text: String) {
        query.value = text
    }

    fun findNearest(label: String, lat: Double, lng: Double) {
        viewModelScope.launch { nearest.value = label to runCatching { stations.nearest(lat, lng) }.getOrNull() }
    }
}
