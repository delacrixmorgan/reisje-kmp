package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.RemovedFavourite
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Delete, then Undo (DESIGN.md §10). App-wide, because a favourite deleted on Route or Edit favourite
 * is undone on Home ("Home, with Undo" in `00-flow-map.png`), and one deleted in Edit mode is undone there.
 *
 * With a [scope], the toast's 5 seconds run here rather than on one screen, so moving from
 * Edit mode back to Home doesn't restart them. Without one (tests), call [dismiss].
 */
class UndoDelete(
    private val favourites: FavouritesRepository,
    private val scope: CoroutineScope? = null,
) {
    private val state = MutableStateFlow<RemovedFavourite?>(null)
    val pending: StateFlow<RemovedFavourite?> = state.asStateFlow()
    private var timer: Job? = null

    fun delete(favouriteId: String) {
        val removed = favourites.delete(favouriteId) ?: return
        state.value = removed
        timer?.cancel()
        timer = scope?.launch {
            delay(TOAST_MILLIS)
            dismiss(removed)
        }
    }

    fun undo() {
        state.value?.let(favourites::restore)
        state.value = null
        timer?.cancel()
    }

    /** Drops the deleted favourite without putting it back (Reset app). */
    fun forget() {
        timer?.cancel()
        state.value = null
    }

    /** The toast timed out; only clears it if no newer delete replaced it. */
    fun dismiss(removed: RemovedFavourite) {
        state.compareAndSet(removed, null)
    }

    companion object {
        const val TOAST_MILLIS = 5_000L
    }
}
