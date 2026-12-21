package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.data.runCatchingNonCancellation
import com.dontsaybojio.reisje.data.toFetchError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Route for one favourite, or its temporary reversed view ([temporary]).
 * [subject] becomes null when the favourite is deleted; the screen then goes back.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteViewModel(
    val favouriteId: String,
    val temporary: Boolean,
    private val favourites: FavouritesRepository,
    private val departures: DepartureRepository,
    private val undoDelete: UndoDelete,
    private val clock: Clock,
) : ViewModel() {

    val subject: StateFlow<RouteSubject?> = favourites.favourites
        .map { list -> list.firstOrNull { it.id == favouriteId }?.let { if (temporary) RouteSubject.reversedOf(it) else RouteSubject.of(it) } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, currentSubject())

    private val pages = MutableStateFlow(LaterPages())

    private val data: StateFlow<RouteDepartures> = subject
        .map { it?.route }
        .distinctUntilChanged()
        .flatMapLatest { route -> if (route == null) flowOf(RouteDepartures()) else departures.observe(route) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RouteDepartures())

    val content: StateFlow<RouteContent> = combine(data, pages, ::Pair)
        .flatMapLatest { (d, p) -> ticking(clock, { now -> RouteContent.build(d, p, now) }, { now -> RouteContent.nextChange(d, p, now) }) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RouteContent.build(RouteDepartures(), LaterPages(), clock.now()))

    private val pulling = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = pulling.asStateFlow()

    private fun currentSubject(): RouteSubject? = favourites.favourites.value.firstOrNull { it.id == favouriteId }
        ?.let { if (temporary) RouteSubject.reversedOf(it) else RouteSubject.of(it) }

    /** Where Reverse goes; null if the favourite is gone. */
    fun reverseTarget(): ReverseTarget? = reverseTarget(favourites.favourites.value, favouriteId, temporary)

    fun refresh() {
        val route = subject.value?.route ?: return
        if (pulling.value) return
        viewModelScope.launch {
            pulling.value = true
            val started = clock.now()
            try {
                departures.refresh(route)
            } finally {
                val left = 600.milliseconds - (clock.now() - started)
                if (left > Duration.ZERO) delay(left)
                pulling.value = false
            }
        }
    }

    /** "Show later trains": expands the list and fetches the first page, or the next one when expanded. */
    fun showLater() {
        val wasExpanded = pages.value.expanded
        pages.update { it.copy(expanded = true) }
        if (!wasExpanded && pages.value.departures.isNotEmpty()) return
        loadNextPage()
    }

    /** "Show fewer trains". The pages stay, so expanding again doesn't fetch them again. */
    fun showFewer() = pages.update { it.copy(expanded = false) }

    fun loadNextPage() {
        val route = subject.value?.route ?: return
        if (pages.value.loading) return
        viewModelScope.launch {
            val anchor = RouteContent.pageAnchor(data.value, pages.value) ?: return@launch
            pages.update { it.copy(loading = true, error = null) }
            runCatchingNonCancellation { departures.later(route, anchor) }
                .onSuccess { page ->
                    pages.update { p ->
                        val known = (data.value.departures + p.departures).map { it.plannedDeparture to it.trainType }.toSet()
                        val fresh = page.filter { (it.plannedDeparture to it.trainType) !in known }
                        p.copy(departures = p.departures + fresh, loading = false, endReached = fresh.isEmpty())
                    }
                }
                .onFailure { e -> pages.update { it.copy(loading = false, error = e.toFetchError()) } }
        }
    }

    fun delete() = undoDelete.delete(favouriteId)
}
