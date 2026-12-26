package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.RouteDepartures
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.WidgetContent
import com.dontsaybojio.reisje.domain.WidgetCountdown
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** The live preview on Add a widget: the favourite's own trains, ticking like the real widget. */
data class WidgetPreview(
    val content: WidgetContent,
    /** For the Lock Screen preview's clock. */
    val now: Instant,
    /** No trains known yet: the preview shows sample trains, so the layout is still clear. */
    val sample: Boolean,
) {
    companion object {
        fun of(data: RouteDepartures, now: Instant): WidgetPreview {
            if (data.fetchedAt == null && data.departures.isEmpty()) {
                return WidgetPreview(WidgetCountdown.content(sampleTrains(now), now), now, sample = true)
            }
            val items = data.departures.map(WidgetSnapshot.Item::of)
            return WidgetPreview(WidgetCountdown.content(items, now), now, sample = false)
        }

        fun nextChange(data: RouteDepartures, now: Instant): Instant {
            val nextMinute = Instant.fromEpochSeconds((now.epochSeconds / 60 + 1) * 60)
            val items = if (data.departures.isEmpty()) sampleTrains(now) else data.departures.map(WidgetSnapshot.Item::of)
            return listOfNotNull(nextMinute, WidgetCountdown.nextChange(items, now)).min()
        }

        /** 2, 7, 11 and 17 minutes from now, as in `09-widgets.png`. */
        fun sampleTrains(now: Instant): List<WidgetSnapshot.Item> {
            val minute = Instant.fromEpochSeconds(now.epochSeconds / 60 * 60)
            return listOf(2 to "IC", 7 to "SPR", 11 to "IC", 17 to "SPR").map { (m, type) ->
                val at = (minute + (m + 1).minutes).epochSeconds
                WidgetSnapshot.Item(at, at, if (type == "IC") 11 else 14, type)
            }
        }
    }
}

/** Everything Add a widget shows. */
data class AddWidgetUiState(
    /** Null when the favourite was deleted: the screen closes. */
    val favourite: Favourite?,
    val preview: WidgetPreview,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AddWidgetViewModel(
    val favouriteId: String,
    favourites: FavouritesRepository,
    departures: DepartureRepository,
    clock: Clock,
) : ViewModel() {

    private val favourite: StateFlow<Favourite?> = favourites.favourites
        .map { list -> list.firstOrNull { it.id == favouriteId } }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, favourites.favourites.value.firstOrNull { it.id == favouriteId })

    /** A StateFlow of its own, so [uiState] never waits for departures. [uiState] adds the 5 s grace. */
    private val preview: StateFlow<WidgetPreview> = favourite
        .map { it?.route }
        .distinctUntilChanged()
        .flatMapLatest { route -> if (route == null) flowOf(RouteDepartures()) else departures.observe(route) }
        .flatMapLatest { data -> ticking(clock, { now -> WidgetPreview.of(data, now) }, { now -> WidgetPreview.nextChange(data, now) }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), WidgetPreview.of(RouteDepartures(), clock.now()))

    val uiState: StateFlow<AddWidgetUiState> = combine(favourite, preview, ::AddWidgetUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddWidgetUiState(favourite.value, preview.value))
}
