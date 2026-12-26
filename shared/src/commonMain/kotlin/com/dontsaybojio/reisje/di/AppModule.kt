package com.dontsaybojio.reisje.di

import androidx.compose.ui.text.intl.Locale
import com.dontsaybojio.reisje.data.AppLanguage
import com.dontsaybojio.reisje.data.AppSettings
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.data.FileStore
import com.dontsaybojio.reisje.data.DataStoreFavouritesRepository
import com.dontsaybojio.reisje.data.DirectTrainCheck
import com.dontsaybojio.reisje.data.NsApi
import com.dontsaybojio.reisje.data.ProxyNsApi
import com.dontsaybojio.reisje.data.StationRepository
import com.dontsaybojio.reisje.data.SettingsRepository
import com.dontsaybojio.reisje.data.DataStoreSettingsRepository
import com.dontsaybojio.reisje.data.LocationNearestStation
import com.dontsaybojio.reisje.data.WidgetSync
import com.dontsaybojio.reisje.data.platformFileStore
import com.dontsaybojio.reisje.presentation.AddWidgetViewModel
import com.dontsaybojio.reisje.presentation.AppReset
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.platform.currentPlatform
import com.dontsaybojio.reisje.platform.keepDataOf
import com.dontsaybojio.reisje.platform.startLanguage
import com.dontsaybojio.reisje.platform.wakeUps
import com.dontsaybojio.reisje.presentation.EditFavouritesViewModel
import com.dontsaybojio.reisje.presentation.FavouriteFormViewModel
import com.dontsaybojio.reisje.presentation.HomeViewModel
import com.dontsaybojio.reisje.presentation.NearestStationSource
import com.dontsaybojio.reisje.presentation.FirstLaunch
import com.dontsaybojio.reisje.presentation.RouteViewModel
import com.dontsaybojio.reisje.presentation.SettingsViewModel
import com.dontsaybojio.reisje.presentation.UndoDelete
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.koin.mp.KoinPlatform
import kotlin.time.Clock

fun appModule(hooks: PlatformHooks) = module {
    /** Lives as long as the app: refresh loops, favourites writes, the Undo timer. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    single<Clock> { Clock.System }
    single<NsApi> { ProxyNsApi(hooks.proxyBaseUrl) }
    single<FileStore> { platformFileStore(hooks.dataDirectory) }
    single { StationRepository(api = get(), store = get(), clock = get()) }
    single {
        DepartureRepository(
            api = get(),
            store = get(),
            clock = get(),
            scope = appScope,
            language = { appLanguage(get<SettingsRepository>().settings.value) },
            wakeUps = wakeUps(),
        )
    }
    single<FavouritesRepository> { DataStoreFavouritesRepository.create(hooks.dataDirectory, appScope) }
    single { UndoDelete(get(), appScope) }
    single { DirectTrainCheck(departures = get(), clock = get()) }
    single<SettingsRepository> {
        // A language changed in the phone's own settings counts as picked here.
        DataStoreSettingsRepository.create(hooks.dataDirectory, appScope) { it.copy(language = startLanguage(it.language)) }
    }
    single<NearestStationSource> { LocationNearestStation(hooks.location, stations = get(), clock = get(), scope = appScope) }
    single { FirstLaunch(settings = get(), favourites = get(), stations = get(), nearestStation = get(), scope = appScope) }
    single {
        WidgetSync(favourites = get(), settings = get(), departures = get(), store = get(), bridge = hooks.widgetBridge, clock = get(), scope = appScope)
    }
    single {
        AppReset(
            favourites = get(),
            settings = get(),
            undoDelete = get(),
            departures = get(),
            stations = get(),
            nearestStation = get(),
            widgetSync = if (currentPlatform.hasWidgets) get() else null,
            store = get(),
            bridge = hooks.widgetBridge,
            scope = appScope,
        )
    }
    viewModelOf(::HomeViewModel)
    viewModelOf(::EditFavouritesViewModel)
    viewModelOf(::SettingsViewModel)
    viewModel { params ->
        FavouriteFormViewModel(
            favouriteId = params.getOrNull<String>(),
            favourites = get(),
            stations = get(),
            directTrains = get(),
            nearestStation = get(),
            undoDelete = get(),
            savedState = get(),
        )
    }
    viewModel { (favouriteId: String, reversed: Boolean) ->
        RouteViewModel(favouriteId, reversed, favourites = get(), departures = get(), undoDelete = get(), clock = get())
    }
    viewModel { (favouriteId: String) ->
        AddWidgetViewModel(favouriteId, favourites = get(), departures = get(), clock = get())
    }
}

/**
 * Starts Koin once per process; later calls (an Android activity re-created) keep the first graph.
 * Android calls it from the Application, so widgets and background work share the app's graph.
 */
fun initKoin(hooks: PlatformHooks) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin { modules(listOfNotNull(appModule(hooks), hooks.debugScreens?.module)) }
    val koin = KoinPlatform.getKoin()
    if (currentPlatform.hasWidgets) {
        // The widget snapshot follows the favourites and every fetch from now on.
        koin.get<WidgetSync>().start()
    } else {
        val favourites = koin.get<FavouritesRepository>()
        CoroutineScope(Dispatchers.Default).launch {
            launch { koin.get<DepartureRepository>().deleteUnused(favourites) }
            keepDataOf(favourites)
        }
    }
}

/**
 * The language the app is in, also without a screen (background refreshes): the one picked in Settings,
 * otherwise Dutch on a Dutch phone and English on any other (PLAN.md). It goes to the proxy too, which leaves it out: nothing the app uses from NS is translated.
 */
fun appLanguage(settings: AppSettings): String = (settings.language ?: phoneLanguage()).tag

/** What the app is in until a language is picked. */
fun phoneLanguage(): AppLanguage = AppLanguage.fromTag(Locale.current.language) ?: AppLanguage.English
