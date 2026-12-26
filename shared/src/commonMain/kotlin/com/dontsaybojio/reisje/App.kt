package com.dontsaybojio.reisje

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.background
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.ui.NavDisplay
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.platform.DebugScreens
import com.dontsaybojio.reisje.platform.FollowBrowserHistory
import com.dontsaybojio.reisje.platform.LaunchFlags
import com.dontsaybojio.reisje.platform.Platform
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.platform.screensToRestore
import com.dontsaybojio.reisje.presentation.FirstLaunch
import com.dontsaybojio.reisje.ui.firstlaunch.NearestStationScreen
import com.dontsaybojio.reisje.ui.firstlaunch.WelcomeScreen
import androidx.compose.runtime.LaunchedEffect
import com.dontsaybojio.reisje.di.initKoin
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.platform.StatusBarIcons
import com.dontsaybojio.reisje.presentation.AddWidgetViewModel
import com.dontsaybojio.reisje.presentation.AppReset
import com.dontsaybojio.reisje.presentation.FavouriteFormViewModel
import com.dontsaybojio.reisje.platform.DeepLink
import com.dontsaybojio.reisje.platform.DeepLinks
import com.dontsaybojio.reisje.platform.WidgetPins
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import com.dontsaybojio.reisje.ui.widget.AddWidgetScreen
import com.dontsaybojio.reisje.ui.widget.WidgetHost
import com.dontsaybojio.reisje.presentation.RouteViewModel
import com.dontsaybojio.reisje.ui.edit.EditFavouritesScreen
import com.dontsaybojio.reisje.ui.favourite.FavouriteFormScreen
import com.dontsaybojio.reisje.ui.home.HomeScreen
import com.dontsaybojio.reisje.ui.motion.LocalSharedTransitionScope
import com.dontsaybojio.reisje.ui.motion.RouteTransitionMetadata
import com.dontsaybojio.reisje.ui.motion.rememberBackSwipeCornersNavEntryDecorator
import com.dontsaybojio.reisje.ui.route.RouteScreen
import com.dontsaybojio.reisje.ui.theme.FavouriteColor
import com.dontsaybojio.reisje.ui.settings.GlossaryScreen
import com.dontsaybojio.reisje.ui.settings.MethodologyScreen
import com.dontsaybojio.reisje.ui.settings.SettingsScreen
import com.dontsaybojio.reisje.ui.settings.StyleGuideScreen
import com.dontsaybojio.reisje.ui.splash.LocalSplash
import com.dontsaybojio.reisje.ui.splash.SplashExit
import com.dontsaybojio.reisje.ui.splash.SplashOverlay
import com.dontsaybojio.reisje.ui.splash.rememberSplashState
import com.dontsaybojio.reisje.ui.theme.AppAppearance
import com.dontsaybojio.reisje.ui.theme.ReisjeTheme
import com.dontsaybojio.reisje.ui.theme.rememberFontsReady
import com.dontsaybojio.reisje.ui.theme.windowLayout
import com.dontsaybojio.reisje.ui.ui
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/**
 * The screens, as Navigation 3 keys. Serializable, so the back stack outlives the activity
 * ([rememberBackStack]): every new screen needs `@Serializable` too.
 */
@Serializable
sealed interface Screen : NavKey {
    /** First launch (`00-flow-map.png`): Welcome, then Nearest station, then the empty Home. */
    @Serializable
    data object Welcome : Screen
    @Serializable
    data object NearestStation : Screen

    @Serializable
    data object Home : Screen

    /** A favourite's Route screen, or its temporary reversed view. */
    @Serializable
    data class Route(val favouriteId: String, val reversed: Boolean = false) : Screen

    @Serializable
    data object NewFavourite : Screen

    /** Add a widget (`05a`–`05d`); [justSaved] after New favourite shows "… is saved.". */
    @Serializable
    data class AddWidget(val favouriteId: String, val justSaved: Boolean = false) : Screen

    /** Edit mode: reorder and delete. */
    @Serializable
    data object EditFavourites : Screen
    @Serializable
    data class EditFavourite(val favouriteId: String) : Screen

    /** Home's top right button, and the pages it opens. */
    @Serializable
    data object Settings : Screen
    @Serializable
    data object Glossary : Screen
    @Serializable
    data object Methodology : Screen
    @Serializable
    data object StyleGuide : Screen

    /** Debug builds only ([DebugScreens]): touch and hold the logo on Home. */
    @Serializable
    sealed interface Developer : Screen
    @Serializable
    data object Debug : Developer
    @Serializable
    data object Trips : Developer
    @Serializable
    data object Data : Developer
    @Serializable
    data class NavDepth(val depth: Int) : Developer
    @Serializable
    data object Gallery : Developer
    @Serializable
    data object GalleryHome : Developer
    @Serializable
    data object GalleryRoute : Developer
}

@Composable
fun App(hooks: PlatformHooks) {
    remember(hooks) { initKoin(hooks) }
    val favourites = remember { KoinPlatform.getKoin().get<FavouritesRepository>() }
    val settings = remember { KoinPlatform.getKoin().get<SettingsRepository>() }

    val settingsReady by settings.ready.collectAsStateWithLifecycle()
    val appSettings by settings.settings.collectAsStateWithLifecycle()

    AppAppearance(appSettings) {
        val favouritesReady by favourites.ready.collectAsStateWithLifecycle()
        val fontsReady = rememberFontsReady()
        val splash = rememberSplashState()
        CompositionLocalProvider(LocalSplash provides splash) {
            Box(Modifier.fillMaxSize().background(ReisjeTheme.colors.background)) {
                // The stored favourites and settings take a moment to read; until then, the splash only
                // (no empty Home or Welcome flash before the right screen). On the web, Figtree does too.
                if (favouritesReady && settingsReady && fontsReady) {
                    AppNavigation(hooks, favourites)
                } else {
                    StatusBarIcons(light = ReisjeTheme.colors.isDark && !splash.coversStatusBar)
                }
                SplashOverlay(splash)
            }
        }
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

/**
 * The first part of [screens], a back stack from the browser's history, that can still be shown. First
 * launch and the rest of the app don't mix: neither leads back to the other. A route that was deleted
 * since is gone, with everything that was on top of it. What's left is never empty.
 */
internal fun openableScreens(screens: List<Screen>, firstLaunch: Boolean, favouriteIds: Set<String>): List<Screen> {
    val start = if (firstLaunch) Screen.Welcome else Screen.Home
    if (screens.firstOrNull() != start) return listOf(start)
    return screens.takeWhile { screen ->
        when (screen) {
            Screen.Welcome, Screen.NearestStation -> firstLaunch
            is Screen.Route -> screen.favouriteId in favouriteIds
            is Screen.EditFavourite -> screen.favouriteId in favouriteIds
            is Screen.AddWidget -> screen.favouriteId in favouriteIds
            else -> !firstLaunch
        }
    }
}

/** Replaces the whole back stack with [screen], never leaving it empty. */
private fun MutableList<Screen>.resetTo(screen: Screen) {
    add(screen)
    while (size > 1) removeAt(0)
}

/** [Screen] is sealed, so its own serializer knows every screen: no `SerializersModule` to keep in step. */
internal val BackStackSerializer: KSerializer<NavBackStack<Screen>> = NavBackStackSerializer(Screen.serializer())

/**
 * The back stack, kept when Android recreates the activity (rotation, folding, a dark mode or
 * language change) or brings the app back after ending its process. [start] is only asked for when
 * there's nothing to restore.
 */
@Composable
private fun rememberBackStack(start: () -> List<Screen>): NavBackStack<Screen> =
    rememberSerializable(serializer = BackStackSerializer) { NavBackStack(*start().toTypedArray()) }

@Composable
private fun AppNavigation(hooks: PlatformHooks, favourites: FavouritesRepository) {
    val firstLaunch = remember { KoinPlatform.getKoin().get<FirstLaunch>() }
    val openable = { screens: List<Screen> ->
        openableScreens(screens, firstLaunch.shouldShow(), favourites.favourites.value.map { it.id }.toSet())
    }
    val backStack = rememberBackStack { screensToRestore()?.let(openable) ?: listOf(startScreen(hooks, favourites, firstLaunch)) }
    FollowBrowserHistory(backStack, openable)
    val back: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
    // Closes [screen] only if it's still on top, so a double tap can't close the screen beneath too.
    val pop: (Screen) -> Unit = { screen -> if (backStack.size > 1 && backStack.last() == screen) backStack.removeAt(backStack.lastIndex) }

    // A widget tap: its route on top of Home. Ignored during first launch (no widget can exist yet).
    val link by DeepLinks.pending.collectAsStateWithLifecycle()
    LaunchedEffect(link) {
        val l = link ?: return@LaunchedEffect
        DeepLinks.consume()
        if (backStack.first() == Screen.Welcome || backStack.first() == Screen.NearestStation) return@LaunchedEffect
        val target = (l as? DeepLink.Route)?.favouriteId?.takeIf { id -> favourites.favourites.value.any { it.id == id } }
        if (target != null && backStack.last() == Screen.Route(target)) return@LaunchedEffect
        backStack.resetTo(Screen.Home)
        if (target != null) backStack.add(Screen.Route(target))
    }
    // Settings › Reset app is done: start over, like a new install.
    val appReset = remember { KoinPlatform.getKoin().get<AppReset>() }
    val resetFinished by appReset.finished.collectAsStateWithLifecycle()
    LaunchedEffect(resetFinished) {
        if (!resetFinished) return@LaunchedEffect
        appReset.consume()
        backStack.resetTo(Screen.Welcome)
    }
    // The splash plays over the first screen. A widget tap has opened its route by then.
    val splash = LocalSplash.current
    val reduceMotion = ReisjeTheme.reduceMotion
    LaunchedEffect(splash) {
        splash.play(reduceMotion) {
            when (backStack.last()) {
                Screen.Home -> SplashExit.IntoLogo
                Screen.Welcome -> SplashExit.Depart
                else -> SplashExit.Fade
            }
        }
    }
    val widgetHost = when {
        currentPlatform == Platform.Ios -> WidgetHost.IOS
        hooks.widgetBridge.canPinWidgets -> WidgetHost.AndroidPin
        else -> WidgetHost.AndroidManual
    }
    val addWidget: ((String) -> Unit)? = if (currentPlatform.hasWidgets) ({ backStack.add(Screen.AddWidget(it)) }) else null

    run {
        val dark = ReisjeTheme.colors.isDark
        val favouriteList by favourites.favourites.collectAsStateWithLifecycle()
        val top = backStack.last()
        val twoPane = ReisjeTheme.windowLayout.twoPane
        // The Route whose coloured header has scrolled away, leaving the background behind the status bar.
        var scrolledRoute by remember { mutableStateOf<Screen.Route?>(null) }
        StatusBarIcons(
            light = !splash.coversStatusBar && when (top) {
                // Ink on yellow, in both themes.
                Screen.Welcome -> false
                // Ink text on orange, so dark icons there; white text on the other colours.
                // In two panes the header is a card below the status bar.
                is Screen.Route -> if (twoPane || top == scrolledRoute) dark else favouriteList.firstOrNull { it.id == top.favouriteId }?.color?.ui?.let { it != FavouriteColor.Orange } ?: dark
                Screen.GalleryRoute -> true
                else -> dark
            },
        )

        // Home's cards grow into Route's header (ui/motion/SharedTransitions.kt).
        SharedTransitionLayout {
            CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                NavDisplay(
                    backStack = backStack,
                    onBack = back,
                    entryDecorators = listOfNotNull(
                        rememberSaveableStateHolderNavEntryDecorator(),
                        rememberViewModelStoreNavEntryDecorator(),
                        // Only Android shrinks the page: on iOS it slides away, and a browser has no such gesture.
                        if (currentPlatform == Platform.Android) rememberBackSwipeCornersNavEntryDecorator() else null,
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
                                    // Only from Home on top: a double tap can't open the route twice.
                                    onOpenRoute = { if (backStack.last() == screen) backStack.add(Screen.Route(it.id)) },
                                    onNewFavourite = { backStack.add(Screen.NewFavourite) },
                                    onEdit = { backStack.add(Screen.EditFavourites) },
                                    onEditFavourite = { backStack.add(Screen.EditFavourite(it)) },
                                    onAddWidget = addWidget,
                                    onOpenSettings = { if (backStack.last() == screen) backStack.add(Screen.Settings) },
                                    onOpenDebug = if (hooks.isDebugBuild) ({ backStack.add(Screen.Debug) }) else null,
                                )
                            }
                            is Screen.Route -> NavEntry(screen, metadata = RouteTransitionMetadata) {
                                val vm = koinViewModel<RouteViewModel> { parametersOf(screen.favouriteId, screen.reversed) }
                                RouteScreen(
                                    vm = vm,
                                    onBack = { if (backStack.lastOrNull() == screen) back() },
                                    // Reverse swaps this screen for the other direction; Back still goes Home.
                                    onReverse = { target -> backStack[backStack.lastIndex] = Screen.Route(target.favouriteId, target.temporary) },
                                    onEditFavourite = { backStack.add(Screen.EditFavourite(it)) },
                                    onAddWidget = addWidget,
                                    onHeaderAtTop = { atTop ->
                                        if (!atTop) scrolledRoute = screen else if (scrolledRoute == screen) scrolledRoute = null
                                    },
                                )
                            }
                            Screen.NewFavourite -> NavEntry(screen) {
                                val vm = koinViewModel<FavouriteFormViewModel>()
                                FavouriteFormScreen(
                                    vm,
                                    onClose = { pop(screen) },
                                    // Saved: Add a widget takes New favourite's place, and Done goes back to where it was opened.
                                    // Without widgets it goes back at once.
                                    onDone = { id ->
                                        if (currentPlatform.hasWidgets && backStack.last() == screen) backStack[backStack.lastIndex] = Screen.AddWidget(id, justSaved = true) else pop(screen)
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
                            Screen.Settings -> NavEntry(screen) {
                                SettingsScreen(
                                    links = hooks.links,
                                    version = hooks.version,
                                    onBack = { pop(screen) },
                                    // Only from Settings on top: a double tap can't open a page twice.
                                    onOpen = { page -> if (backStack.last() == screen) backStack.add(page) },
                                )
                            }
                            Screen.Glossary -> NavEntry(screen) { GlossaryScreen(onBack = { pop(screen) }) }
                            Screen.Methodology -> NavEntry(screen) { MethodologyScreen(hooks.links, onBack = { pop(screen) }) }
                            Screen.StyleGuide -> NavEntry(screen) { StyleGuideScreen(onBack = { pop(screen) }) }
                            is Screen.Developer -> NavEntry(screen) {
                                hooks.debugScreens?.Content(
                                    screen,
                                    hooks,
                                    open = { backStack.add(it) },
                                    onBack = back,
                                    onReplayFirstLaunch = {
                                        firstLaunch.reset()
                                        backStack.resetTo(Screen.Welcome)
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}
