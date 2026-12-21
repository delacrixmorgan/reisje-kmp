package com.dontsaybojio.reisje.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.RemovedFavourite
import com.dontsaybojio.reisje.domain.Favourite
import com.dontsaybojio.reisje.domain.OnTopSchedule
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Edit mode (`10-edit-mode.png`): reorder, delete, and the "Big countdown" badge on whichever
 * favourite has the main card right now (the top one, unless another's "on top" hours are on).
 */
class EditFavouritesViewModel(
    private val favourites: FavouritesRepository,
    private val undoDelete: UndoDelete,
    private val clock: Clock,
) : ViewModel() {

    val list: StateFlow<List<Favourite>> = favourites.favourites

    /** Which favourite has the big countdown, in the given order. Changes on the minute, as "on top" rules start and end. */
    val now: StateFlow<Instant> = ticking(clock, { it }, ::nextMinute)
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), clock.now())

    val pendingUndo: StateFlow<RemovedFavourite?> = undoDelete.pending

    /** Called once a drag ends, with the new order. */
    fun reorder(ids: List<String>) = favourites.reorder(ids)

    fun delete(id: String) = undoDelete.delete(id)

    fun undo() = undoDelete.undo()

    companion object {
        fun bigCountdownId(order: List<Favourite>, now: Instant): String? = OnTopSchedule.top(order, now)?.id

        /** Amsterdam's offset is whole hours, so its minutes start on UTC minutes. */
        internal fun nextMinute(now: Instant): Instant = Instant.fromEpochSeconds((now.epochSeconds / 60 + 1) * 60)
    }
}
