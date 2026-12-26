package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.RemovedFavourite
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.OnTopSchedule
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Instant

/** Everything Edit mode shows. */
data class EditFavouritesUiState(
    val favourites: List<Favourite>,
    /** Decides whether an "on top" rule is on, for [EditFavouritesViewModel.onTopNow]. Changes on the minute, as "on top" rules start and end. */
    val now: Instant,
    /** The favourite deleted most recently, while its Undo toast shows. */
    val pendingUndo: RemovedFavourite? = null,
)

/**
 * Edit mode (`10-edit-mode.png`): reorder, delete, and choose the big countdown. That is the first
 * favourite in the manual order, pinned at the top; [onTopNow] is the one standing in for it.
 */
class EditFavouritesViewModel(
    private val favourites: FavouritesRepository,
    private val undoDelete: UndoDelete,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<EditFavouritesUiState> =
        combine(favourites.favourites, ticking(clock, { it }, ::nextMinute), undoDelete.pending, ::EditFavouritesUiState)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                EditFavouritesUiState(favourites.favourites.value, clock.now(), undoDelete.pending.value),
            )

    /** Called once a drag ends, with the new order. */
    fun reorder(ids: List<String>) = favourites.reorder(ids)

    fun delete(id: String) = undoDelete.delete(id)

    fun undo() = undoDelete.undo()

    companion object {
        /** The favourite whose "on top" hours give it the main card right now instead of the first one; null if none. */
        fun onTopNow(order: List<Favourite>, now: Instant): String? =
            OnTopSchedule.top(order, now)?.id?.takeIf { it != order.first().id }

        /** Amsterdam's offset is whole hours, so its minutes start on UTC minutes. */
        internal fun nextMinute(now: Instant): Instant = Instant.fromEpochSeconds((now.epochSeconds / 60 + 1) * 60)
    }
}
