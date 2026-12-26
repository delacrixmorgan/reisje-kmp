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

/** Everything Route shows. */
data class RouteUiState(
    /** Null when the favourite was deleted: the screen goes back. */
    val subject: RouteSubject?,
    val content: RouteContent,
    /** True while a pull to refresh (or Retry) is running: the spinner shows. */
    val refreshing: Boolean = false,
)

/** Route for one favourite, or its temporary reversed view ([temporary]). */
@OptIn(ExperimentalCoroutinesApi::class)
class RouteViewModel(
    val favouriteId: String,
    val temporary: Boolean,
    private val favourites: FavouritesRepository,
    private val departures: DepartureRepository,
    private val undoDelete: UndoDelete,
    private val clock: Clock,
) : ViewModel() {

    private val subject: StateFlow<RouteSubject?> = favourites.favourites
        .map { list -> list.firstOrNull { it.id == favouriteId }?.let { if (temporary) RouteSubject.reversedOf(it) else RouteSubject.of(it) } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, currentSubject())

    private val pages = MutableStateFlow(LaterPages())

    private val data: StateFlow<RouteDepartures> = subject
        .map { it?.route }
        .distinctUntilChanged()
        .flatMapLatest { route -> if (route == null) flowOf(RouteDepartures()) else departures.observe(route) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), RouteDepartures())

    /** A StateFlow of its own, so [uiState] never waits for departures. [uiState] adds the 5 s grace. */
    private val content: StateFlow<RouteContent> = combine(data, pages, ::Pair)
        .flatMapLatest { (d, p) -> ticking(clock, { now -> RouteContent.build(d, p, now) }, { now -> RouteContent.nextChange(d, p, now) }) }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), RouteContent.build(RouteDepartures(), LaterPages(), clock.now()))

    private val pulling = MutableStateFlow(false)

    val uiState: StateFlow<RouteUiState> = combine(subject, content, pulling, ::RouteUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RouteUiState(subject.value, content.value))

    private fun currentSubject(): RouteSubject? = favourites.favourites.value.firstOrNull { it.id == favouriteId }
        ?.let { if (temporary) RouteSubject.reversedOf(it) else RouteSubject.of(it) }

    /** Where Reverse goes; null if the favourite is gone. */
    fun reverseTarget(): ReverseTarget? = reverseTarget(favourites.favourites.value, favouriteId, temporary)

    fun refresh() {
        val route = subject.value?.route ?: return
        if (pulling.value) return
        // There may be later trains by now, so "Show later trains" can ask again.
        pages.update { it.copy(endReached = false) }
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

    /** "Show later trains": shows every train known and fetches the next page. */
    fun showLater() {
        pages.update { it.copy(expanded = true) }
        val route = subject.value?.route ?: return
        if (pages.value.loading) return
        viewModelScope.launch {
            val anchor = RouteContent.pageAnchor(data.value, pages.value) ?: return@launch
            // Taken before asking: the repository adds the page to its own trains too.
            val known = (data.value.departures + pages.value.departures).map { it.plannedDeparture to it.trainType }.toSet()
            pages.update { it.copy(loading = true, error = null) }
            runCatchingNonCancellation { departures.later(route, anchor) }
                .onSuccess { page ->
                    pages.update { p ->
                        val fresh = page.filter { (it.plannedDeparture to it.trainType) !in known }
                        p.copy(departures = p.departures + fresh, loading = false, endReached = fresh.isEmpty())
                    }
                }
                .onFailure { e -> pages.update { it.copy(loading = false, error = e.toFetchError()) } }
        }
    }

    fun delete() = undoDelete.delete(favouriteId)
}
