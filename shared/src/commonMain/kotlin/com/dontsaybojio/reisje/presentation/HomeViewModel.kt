package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.RemovedFavourite
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.RouteKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

/**
 * Home: the favourites, their departures and the clock, turned into [HomeContent].
 * Collect [content] with `collectAsStateWithLifecycle`: the departure refresh loops run only while
 * Home is visible (plus [SharingStarted.WhileSubscribed]'s 5 s grace, so Route can take them over).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val favourites: FavouritesRepository,
    private val departures: DepartureRepository,
    private val undoDelete: UndoDelete,
    private val clock: Clock,
) : ViewModel() {

    val content: StateFlow<HomeContent> = run {
        val data = favourites.favourites.flatMapLatest { list -> departuresFor(list.map { it.route }) }
        combine(favourites.favourites, data, ::Pair)
            .flatMapLatest { (list, byRoute) ->
                ticking(clock, { now -> HomeContent.build(list, byRoute, now) }, { now -> HomeContent.nextChange(list, byRoute, now) })
            }
            .distinctUntilChanged()
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                HomeContent.build(favourites.favourites.value, emptyMap(), clock.now()),
            )
    }

    private val pulling = MutableStateFlow(false)

    /** True while a pull to refresh (or Retry) is running: the spinner shows. */
    val refreshing: StateFlow<Boolean> = pulling.asStateFlow()

    /** The favourite deleted most recently, while its Undo toast shows. */
    val pendingUndo: StateFlow<RemovedFavourite?> = undoDelete.pending

    private fun departuresFor(routes: List<RouteKey>): Flow<Map<RouteKey, RouteDepartures>> {
        val distinct = routes.distinct()
        if (distinct.isEmpty()) return flowOf(emptyMap())
        return combine(distinct.map { r -> departures.observe(r).map { r to it } }) { it.toMap() }
    }

    /** Pull to refresh and Retry: every route on Home, now. */
    fun refresh() {
        if (pulling.value) return
        viewModelScope.launch {
            pulling.value = true
            val started = clock.now()
            try {
                favourites.favourites.value.map(Favourite::route).distinct()
                    .map { async { departures.refresh(it) } }
                    .awaitAll()
            } finally {
                // Keep the spinner up long enough to be seen, so a fast answer doesn't flicker.
                val left = MIN_SPINNER - (clock.now() - started)
                if (left > Duration.ZERO) delay(left)
                pulling.value = false
            }
        }
    }

    /** Touch-and-hold menu (after the dialog) or a swipe: delete, with Undo. */
    fun delete(id: String) = undoDelete.delete(id)

    fun undo() = undoDelete.undo()

    private companion object {
        val MIN_SPINNER = 600.milliseconds
    }
}

/**
 * Emits [build] now, then again exactly at each [nextChange], until there is none.
 * The countdown, on-top choice and "Updated …" label all change on their own as time passes.
 */
internal fun <T> ticking(clock: Clock, build: (Instant) -> T, nextChange: (Instant) -> Instant?): Flow<T> = flow {
    while (true) {
        val now = clock.now()
        emit(build(now))
        val next = nextChange(now) ?: break
        delay((next - clock.now()).coerceAtLeast(Duration.ZERO))
    }
}
