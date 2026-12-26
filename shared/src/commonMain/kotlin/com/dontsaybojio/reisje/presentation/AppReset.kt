package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.AppSettings
import com.dontsaybojio.reisje.data.DataStoreFavouritesRepository
import com.dontsaybojio.reisje.data.DataStoreSettingsRepository
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.FileStore
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.data.WidgetSync
import com.dontsaybojio.reisje.data.runCatchingNonCancellation
import com.dontsaybojio.reisje.platform.WidgetBridge
import com.dontsaybojio.reisje.platform.clearPlatformData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Settings › Reset app: deletes everything the app has stored and takes its widgets away (where the
 * phone allows that), so it's like a new install. It runs in [scope], so leaving Settings or a
 * rotation can't stop it halfway. The navigation waits for [finished], opens Welcome and calls [consume].
 *
 * Permissions are the phone's, not ours: location stays allowed if it was.
 */
class AppReset(
    private val favourites: FavouritesRepository,
    private val settings: SettingsRepository,
    private val undoDelete: UndoDelete,
    private val departures: DepartureRepository,
    private val stations: StationRepository,
    private val nearestStation: NearestStationSource,
    /** Null where there are no widgets, so no snapshot to empty. */
    private val widgetSync: WidgetSync?,
    private val store: FileStore,
    private val bridge: WidgetBridge,
    private val scope: CoroutineScope,
) {
    private val state = MutableStateFlow(false)
    val finished: StateFlow<Boolean> = state.asStateFlow()
    private var running: Job? = null

    /** Call it from the main thread. Does nothing while a reset is still running. */
    fun start() {
        if (running?.isActive == true) return
        undoDelete.forget()
        favourites.clear()
        // Before the settings: without a language of its own, the app asks the platform for one.
        clearPlatformData()
        settings.update { AppSettings() }
        val departuresCleared = departures.clear()
        // Not waited for: a slow download may be holding the list. Welcome asks for a new one after this.
        scope.launch { runCatchingNonCancellation { stations.clear() } }
        running = scope.launch {
            // One step that fails doesn't keep the others from running.
            departuresCleared.join()
            runCatchingNonCancellation { nearestStation.forget() }
            runCatchingNonCancellation { deleteOtherFiles() }
            runCatchingNonCancellation { widgetSync?.restart() }
            bridge.removeWidgets()
            state.value = true
        }
    }

    fun consume() {
        state.value = false
    }

    /** Whatever else is in the data folder, such as the trains the iOS widget fetched itself. */
    private suspend fun deleteOtherFiles() {
        store.names()
            // DataStore writes these two itself; they're already back to their defaults.
            .filterNot { it.startsWith(DataStoreFavouritesRepository.FILE_NAME) || it.startsWith(DataStoreSettingsRepository.FILE_NAME) }
            .forEach { store.delete(it) }
    }
}
