package com.dontsaybojio.reisje

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.platform.LaunchFlags
import com.dontsaybojio.reisje.presentation.FirstLaunch
import com.dontsaybojio.reisje.ui.firstlaunch.NearestStationScreen
import com.dontsaybojio.reisje.ui.firstlaunch.WelcomeScreen
import androidx.compose.runtime.LaunchedEffect
import com.dontsaybojio.reisje.di.initKoin
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.platform.StatusBarIcons
import com.dontsaybojio.reisje.presentation.AddWidgetViewModel
import com.dontsaybojio.reisje.presentation.FavouriteFormViewModel
import com.dontsaybojio.reisje.platform.DeepLink
import com.dontsaybojio.reisje.platform.DeepLinks
import com.dontsaybojio.reisje.platform.WidgetPins
import kotlinx.coroutines.flow.first
import com.dontsaybojio.reisje.ui.widget.AddWidgetScreen
import com.dontsaybojio.reisje.ui.widget.WidgetHost
import com.dontsaybojio.reisje.presentation.RouteViewModel
import com.dontsaybojio.reisje.ui.edit.EditFavouritesScreen
import com.dontsaybojio.reisje.ui.favourite.FavouriteFormScreen
import com.dontsaybojio.reisje.ui.debug.DataDebugScreen
import com.dontsaybojio.reisje.ui.debug.DebugHomeScreen
import com.dontsaybojio.reisje.ui.debug.DebugTripsScreen
import com.dontsaybojio.reisje.ui.debug.NavigationSpikeScreen
import com.dontsaybojio.reisje.ui.gallery.ComponentGalleryScreen
import com.dontsaybojio.reisje.ui.gallery.GallerySettings
import com.dontsaybojio.reisje.ui.gallery.HomeMockScreen
import com.dontsaybojio.reisje.ui.gallery.RouteMockScreen
import com.dontsaybojio.reisje.ui.home.HomeScreen
import com.dontsaybojio.reisje.ui.route.RouteScreen
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.ui
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

sealed interface Screen {
    /** First launch (`00-flow-map.png`): Welcome, then Nearest station, then the empty Home. */
    data object Welcome : Screen
    data object NearestStation : Screen

    data object Home : Screen

    /** A favourite's Route screen, or its temporary reversed view. */
    data class Route(val favouriteId: String, val reversed: Boolean = false) : Screen

    data object NewFavourite : Screen

    /** Add a widget (`05a`–`05d`); [justSaved] after New favourite shows "… is saved.". */
    data class AddWidget(val favouriteId: String, val justSaved: Boolean = false) : Screen

    /** Edit mode: reorder and delete. */
    data object EditFavourites : Screen
    data class EditFavourite(val favouriteId: String) : Screen

    /** Debug builds only: touch and hold the logo on Home. */
    data object Debug : Screen
    data object Trips : Screen
    data object Data : Screen
    data class NavDepth(val depth: Int) : Screen
    data object Gallery : Screen
    data object GalleryHome : Screen
    data object GalleryRoute : Screen
}

@Composable
fun App(hooks: PlatformHooks) {
    remember(hooks) { initKoin(hooks) }
    val favourites = remember { KoinPlatform.getKoin().get<FavouritesRepository>() }
    val settings = remember { KoinPlatform.getKoin().get<SettingsRepository>() }

    ReisjeTheme {
        val favouritesReady by favourites.ready.collectAsState()
        val settingsReady by settings.ready.collectAsState()
        // The stored favourites and settings take a moment to read; until then, the background only
        // (no empty Home or Welcome flash before the right screen).
        if (!favouritesReady || !settingsReady) {
            StatusBarIcons(light = isSystemInDarkTheme())
            Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background))
            return@ReisjeTheme
        }
        AppNavigation(hooks, favourites)
    }
}

/** Which screen the app opens on: Welcome the first time, Home after that. Debug launch flags first. */
private fun startScreen(hooks: PlatformHooks, favourites: FavouritesRepository, firstLaunch: FirstLaunch): Screen {
    if (hooks.isDebugBuild) {
        if (LaunchFlags.FIRST_LAUNCH in hooks.launchFlags) {
            favourites.favourites.value.forEach { favourites.delete(it.id) }
            firstLaunch.reset()
        } else if (LaunchFlags.SKIP_FIRST_LAUNCH in hooks.launchFlags) {
            return Screen.Home
        }
    }
    return if (firstLaunch.shouldShow()) Screen.Welcome else Screen.Home
}

/** Replaces the whole back stack with [screen], never leaving it empty. */
private fun MutableList<Screen>.resetTo(screen: Screen) {
    add(screen)
    while (size > 1) removeAt(0)
}

@Composable
private fun AppNavigation(hooks: PlatformHooks, favourites: FavouritesRepository) {
    val firstLaunch = remember { KoinPlatform.getKoin().get<FirstLaunch>() }
    val backStack = remember { mutableStateListOf(startScreen(hooks, favourites, firstLaunch)) }
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    // Closes [screen] only if it's still on top, so a double tap can't close the screen beneath too.
    val pop: (Screen) -> Unit = { screen -> if (backStack.size > 1 && backStack.last() == screen) backStack.removeAt(backStack.lastIndex) }
    var gallery by remember { mutableStateOf(GallerySettings()) }

    // A widget tap: its route on top of Home. Ignored during first launch (no widget can exist yet).
    val link by DeepLinks.pending.collectAsState()
    LaunchedEffect(link) {
        val l = link ?: return@LaunchedEffect
        DeepLinks.consume()
        if (backStack.first() == Screen.Welcome || backStack.first() == Screen.NearestStation) return@LaunchedEffect
        val target = (l as? DeepLink.Route)?.favouriteId?.takeIf { id -> favourites.favourites.value.any { it.id == id } }
        if (target != null && backStack.last() == Screen.Route(target)) return@LaunchedEffect
        backStack.resetTo(Screen.Home)
        if (target != null) backStack.add(Screen.Route(target))
    }
    val widgetHost = when {
        hooks.isIos -> WidgetHost.IOS
        hooks.widgetBridge.canPinWidgets -> WidgetHost.AndroidPin
        else -> WidgetHost.AndroidManual
    }

    run {
        val dark = isSystemInDarkTheme()
        val favouriteList by favourites.favourites.collectAsState()
        val top = backStack.last()
        StatusBarIcons(
            light = when (top) {
                // Ink on yellow, in both themes.
                Screen.Welcome -> false
                // Ink text on orange, so dark icons there; white text on the other colours.
                is Screen.Route -> favouriteList.firstOrNull { it.id == top.favouriteId }?.color?.ui?.let { it != FavouriteColor.Orange } ?: dark
                Screen.GalleryRoute -> true
                else -> dark
            },
        )

        NavDisplay(
            backStack = backStack,
            onBack = back,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = { screen ->
                when (screen) {
                    Screen.Welcome -> NavEntry(screen) {
                        LaunchedEffect(Unit) { firstLaunch.started() }
                        WelcomeScreen(onGetStarted = { if (backStack.last() == screen) backStack.add(Screen.NearestStation) })
                    }
                    Screen.NearestStation -> NavEntry(screen) {
                        NearestStationScreen(
                            onDone = { allowed ->
                                firstLaunch.finish(locationAllowed = allowed)
                                backStack.resetTo(Screen.Home)
                            },
                        )
                    }
                    Screen.Home -> NavEntry(screen) {
                        HomeScreen(
                            onOpenRoute = { backStack.add(Screen.Route(it.id)) },
                            onNewFavourite = { backStack.add(Screen.NewFavourite) },
                            onEdit = { backStack.add(Screen.EditFavourites) },
                            onEditFavourite = { backStack.add(Screen.EditFavourite(it)) },
                            onAddWidget = { backStack.add(Screen.AddWidget(it)) },
                            onOpenDebug = if (hooks.isDebugBuild) ({ backStack.add(Screen.Debug) }) else null,
                        )
                    }
                    is Screen.Route -> NavEntry(screen) {
                        val vm = koinViewModel<RouteViewModel> { parametersOf(screen.favouriteId, screen.reversed) }
                        RouteScreen(
                            vm = vm,
                            onBack = { if (backStack.lastOrNull() == screen) back() },
                            // Reverse swaps this screen for the other direction; Back still goes Home.
                            onReverse = { target -> backStack[backStack.lastIndex] = Screen.Route(target.favouriteId, target.temporary) },
                            onEditFavourite = { backStack.add(Screen.EditFavourite(it)) },
                            onAddWidget = { backStack.add(Screen.AddWidget(it)) },
                        )
                    }
                    Screen.NewFavourite -> NavEntry(screen) {
                        val vm = koinViewModel<FavouriteFormViewModel>()
                        FavouriteFormScreen(
                            vm,
                            onClose = { pop(screen) },
                            // Saved: Add a widget takes New favourite's place, and Done goes back to where it was opened.
                            onDone = {
                                val id = vm.savedFavouriteId
                                if (id != null && backStack.last() == screen) backStack[backStack.lastIndex] = Screen.AddWidget(id, justSaved = true) else pop(screen)
                            },
                            onDeleted = {},
                        )
                    }
                    is Screen.AddWidget -> NavEntry(screen) {
                        val vm = koinViewModel<AddWidgetViewModel> { parametersOf(screen.favouriteId) }
                        // Placed on the home screen: done here. Cancelling the phone's dialog keeps the screen open.
                        LaunchedEffect(screen) {
                            WidgetPins.placed.first { it == screen.favouriteId }
                            pop(screen)
                        }
                        AddWidgetScreen(
                            vm = vm,
                            justSaved = screen.justSaved,
                            host = widgetHost,
                            onPin = { size -> hooks.widgetBridge.requestPinWidget(screen.favouriteId, size) },
                            onClose = { pop(screen) },
                        )
                    }
                    Screen.EditFavourites -> NavEntry(screen) {
                        EditFavouritesScreen(
                            onDone = { pop(screen) },
                            onEditFavourite = { backStack.add(Screen.EditFavourite(it)) },
                            onNewFavourite = { backStack.add(Screen.NewFavourite) },
                        )
                    }
                    is Screen.EditFavourite -> NavEntry(screen) {
                        val vm = koinViewModel<FavouriteFormViewModel> { parametersOf(screen.favouriteId) }
                        FavouriteFormScreen(
                            vm,
                            onClose = { pop(screen) },
                            onDone = { pop(screen) },
                            // Back to where Edit favourite was opened (Home or Edit mode) with Undo;
                            // a Route for the deleted favourite goes too.
                            onDeleted = {
                                backStack.removeAll { it == screen || (it is Screen.Route && it.favouriteId == screen.favouriteId) }
                                if (backStack.isEmpty()) backStack.add(Screen.Home)
                            },
                        )
                    }
                    Screen.Debug -> NavEntry(screen) {
                        DebugHomeScreen(
                            hooks,
                            open = { backStack.add(it) },
                            onBack = back,
                            onReplayFirstLaunch = {
                                firstLaunch.reset()
                                backStack.resetTo(Screen.Welcome)
                            },
                        )
                    }
                    Screen.Trips -> NavEntry(screen) { DebugTripsScreen(hooks, onBack = back) }
                    Screen.Data -> NavEntry(screen) { DataDebugScreen(onBack = back) }
                    is Screen.NavDepth -> NavEntry(screen) {
                        NavigationSpikeScreen(
                            depth = screen.depth,
                            onDeeper = { backStack.add(Screen.NavDepth(screen.depth + 1)) },
                            onBack = back,
                        )
                    }
                    Screen.Gallery -> NavEntry(screen) {
                        ComponentGalleryScreen(
                            settings = gallery,
                            onSettingsChange = { gallery = it },
                            onBack = back,
                            onOpenHome = { backStack.add(Screen.GalleryHome) },
                            onOpenRoute = { backStack.add(Screen.GalleryRoute) },
                        )
                    }
                    Screen.GalleryHome -> NavEntry(screen) { HomeMockScreen(gallery) }
                    Screen.GalleryRoute -> NavEntry(screen) { RouteMockScreen(gallery, onBack = back) }
                }
            },
        )
    }
}
