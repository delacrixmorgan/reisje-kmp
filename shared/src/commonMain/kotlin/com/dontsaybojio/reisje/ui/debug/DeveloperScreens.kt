package com.dontsaybojio.reisje.ui.debug

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.dontsaybojio.reisje.Screen
import com.dontsaybojio.reisje.platform.DebugScreens
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.ui.gallery.ComponentGalleryScreen
import com.dontsaybojio.reisje.ui.gallery.GallerySettings
import com.dontsaybojio.reisje.ui.gallery.HomeMockScreen
import com.dontsaybojio.reisje.ui.gallery.RouteMockScreen
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/**
 * The real [DebugScreens], for debug builds. Only the hosts name this object, never the shared code: that
 * is what keeps these screens out of the web's download.
 */
object DeveloperScreens : DebugScreens {
    override val module: Module = module { viewModelOf(::DataDebugViewModel) }

    /** Picked in the gallery, and used by its Home and Route too. */
    private var gallery by mutableStateOf(GallerySettings())

    @Composable
    override fun Content(screen: Screen.Developer, hooks: PlatformHooks, open: (Screen) -> Unit, onBack: () -> Unit, onReplayFirstLaunch: () -> Unit) {
        when (screen) {
            Screen.Debug -> DebugHomeScreen(hooks, open, onBack, onReplayFirstLaunch)
            Screen.Trips -> DebugTripsScreen(hooks, onBack)
            Screen.Data -> DataDebugScreen(onBack)
            is Screen.NavDepth -> NavigationSpikeScreen(depth = screen.depth, onDeeper = { open(Screen.NavDepth(screen.depth + 1)) }, onBack = onBack)
            Screen.Gallery -> ComponentGalleryScreen(
                settings = gallery,
                onSettingsChange = { gallery = it },
                onBack = onBack,
                onOpenHome = { open(Screen.GalleryHome) },
                onOpenRoute = { open(Screen.GalleryRoute) },
            )
            Screen.GalleryHome -> HomeMockScreen(gallery)
            Screen.GalleryRoute -> RouteMockScreen(gallery, onBack)
        }
    }
}
