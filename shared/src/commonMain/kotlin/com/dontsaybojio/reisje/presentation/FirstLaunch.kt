package com.dontsaybojio.reisje.presentation

import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.data.runCatchingNonCancellation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * First launch (`00-flow-map.png`, "First time?"): Welcome → Nearest station → empty Home.
 *
 * It shows until the user leaves Nearest station, by any of its buttons. An install that already has
 * favourites (from before this flow existed) never sees it. The work New favourite will need starts
 * early, so the first route can be saved quickly: the station list downloads while Welcome shows, and
 * once location is allowed the nearest station is looked up straight away.
 */
class FirstLaunch(
    private val settings: SettingsRepository,
    private val favourites: FavouritesRepository,
    private val stations: StationRepository,
    private val nearestStation: NearestStationSource,
    private val scope: CoroutineScope,
) {
    /** Read once both stores are ready. */
    fun shouldShow(): Boolean = !settings.settings.value.firstLaunchDone && favourites.favourites.value.isEmpty()

    /** Welcome is on screen: fetch the station list for New favourite's search. */
    fun started() {
        scope.launch { runCatchingNonCancellation { stations.stations() } }
    }

    /** Left Nearest station: with location allowed, or by Skip / "I'll pick stations myself". */
    fun finish(locationAllowed: Boolean) {
        settings.update { it.copy(firstLaunchDone = true) }
        if (locationAllowed) scope.launch { runCatchingNonCancellation { nearestStation.nearest() } }
    }

    /** Debug builds: see the flow again on the next start (or now, from the developer menu). */
    fun reset() = settings.update { it.copy(firstLaunchDone = false) }
}
