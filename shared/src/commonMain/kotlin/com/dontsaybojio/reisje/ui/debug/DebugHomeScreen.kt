package com.dontsaybojio.reisje.ui.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.SampleFavourites
import com.dontsaybojio.reisje.data.newFavouriteId
import org.koin.mp.KoinPlatform
import com.dontsaybojio.reisje.Screen
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.platform.currentPlatform

/** Debug builds only: opened by touching and holding the logo on Home. */
@Composable
internal fun DebugHomeScreen(hooks: PlatformHooks, open: (Screen) -> Unit, onBack: () -> Unit, onReplayFirstLaunch: () -> Unit) {
    DebugScaffold(title = "Reisje · debug", onBack = onBack) {
        T("$currentPlatform · proxy ${hooks.proxyBaseUrl}", size = 13, color = DebugColors.Muted)
        DebugRow("Components", "Phase 1 gallery: light, dark and largest text") { open(Screen.Gallery) }
        DebugRow("Data layer", "Phase 2: repositories, countdown, on top, station search") { open(Screen.Data) }
        DebugRow("Trips ZD → ASD", "Live call through the proxy, parsed and filtered; refresh widgets") { open(Screen.Trips) }
        DebugRow("Back gestures", "Push screens, then swipe back (iOS edge, Android predictive)") { open(Screen.NavDepth(1)) }
        val favourites = remember { KoinPlatform.getKoin().get<FavouritesRepository>() }
        val count by favourites.favourites.collectAsStateWithLifecycle()
        DebugRow("Add sample favourites", "To work, Home (on top 16:00–20:00), Airport, with new ids · ${count.size} saved now") {
            favourites.add(SampleFavourites.map { it.copy(id = newFavouriteId()) })
        }
        DebugRow("Delete all favourites", "Back to an empty Home, as on a fresh install") {
            favourites.favourites.value.forEach { favourites.delete(it.id) }
        }
        DebugRow("Replay first launch", "Phase 5: Welcome → Nearest station → Home. Favourites are kept") { onReplayFirstLaunch() }
    }
}
