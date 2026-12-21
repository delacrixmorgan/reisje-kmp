package com.dontsaybojio.reisje.di

import androidx.compose.ui.text.intl.Locale
import com.dontsaybojio.reisje.data.DepartureRepository
import com.dontsaybojio.reisje.data.DirectoryFileStore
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
import com.dontsaybojio.reisje.presentation.AddWidgetViewModel
import com.dontsaybojio.reisje.platform.PlatformHooks
import com.dontsaybojio.reisje.presentation.EditFavouritesViewModel
import com.dontsaybojio.reisje.presentation.FavouriteFormViewModel
import com.dontsaybojio.reisje.presentation.HomeViewModel
import com.dontsaybojio.reisje.presentation.NearestStationSource
import com.dontsaybojio.reisje.presentation.FirstLaunch
import com.dontsaybojio.reisje.presentation.RouteViewModel
import com.dontsaybojio.reisje.presentation.UndoDelete
import com.dontsaybojio.reisje.ui.debug.DataDebugViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
    single<FileStore> { DirectoryFileStore(hooks.dataDirectory) }
    single { StationRepository(api = get(), store = get(), clock = get()) }
    single {
        DepartureRepository(
            api = get(),
            store = get(),
            clock = get(),
            scope = appScope,
            language = ::appLanguage,
        )
    }
    single<FavouritesRepository> { DataStoreFavouritesRepository.create(hooks.dataDirectory, appScope) }
    single { UndoDelete(get(), appScope) }
    single { DirectTrainCheck(departures = get(), clock = get()) }
    single<SettingsRepository> { DataStoreSettingsRepository.create(hooks.dataDirectory, appScope) }
    single<NearestStationSource> { LocationNearestStation(hooks.location, stations = get(), clock = get(), scope = appScope) }
    single { FirstLaunch(settings = get(), favourites = get(), stations = get(), nearestStation = get(), scope = appScope) }
    single {
        WidgetSync(favourites = get(), departures = get(), store = get(), bridge = hooks.widgetBridge, clock = get(), scope = appScope)
    }
    viewModelOf(::HomeViewModel)
    viewModelOf(::EditFavouritesViewModel)
    viewModel { params ->
        FavouriteFormViewModel(
            favouriteId = params.getOrNull<String>(),
            favourites = get(),
            stations = get(),
            directTrains = get(),
            nearestStation = get(),
            undoDelete = get(),
        )
    }
    viewModel { (favouriteId: String, reversed: Boolean) ->
        RouteViewModel(favouriteId, reversed, favourites = get(), departures = get(), undoDelete = get(), clock = get())
    }
    viewModel { (favouriteId: String) ->
        AddWidgetViewModel(favouriteId, favourites = get(), departures = get(), clock = get())
    }
    viewModelOf(::DataDebugViewModel)
}

/**
 * Starts Koin once per process; later calls (an Android activity re-created) keep the first graph.
 * Android calls it from the Application, so widgets and background work share the app's graph.
 */
fun initKoin(hooks: PlatformHooks) {
    if (KoinPlatform.getKoinOrNull() != null) return
    startKoin { modules(appModule(hooks)) }
    // The widget snapshot follows the favourites and every fetch from now on.
    KoinPlatform.getKoin().get<WidgetSync>().start()
}

/** The language NS should answer in: Dutch on a Dutch phone, English otherwise (PLAN.md). */
fun appLanguage(): String = if (Locale.current.language == "nl") "nl" else "en"
