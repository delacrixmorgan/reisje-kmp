package com.dontsaybojio.reisje.android.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.dontsaybojio.reisje.android.ReisjeApplication
import com.dontsaybojio.reisje.data.FavouritesRepository
import com.dontsaybojio.reisje.domain.WidgetContent
import com.dontsaybojio.reisje.domain.WidgetCountdown
import com.dontsaybojio.reisje.domain.WidgetSnapshot
import com.dontsaybojio.reisje.platform.WidgetPins
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.mp.KoinPlatform
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** What one widget shows. */
sealed interface WidgetView {
    data class Showing(val route: WidgetSnapshot.Route, val content: WidgetContent) : WidgetView

    /** Its favourite was deleted: tapping it opens the widget's settings to pick another. */
    data object Deleted : WidgetView

    /** No favourites at all. */
    data object NoRoutes : WidgetView

    /** The app hasn't written a snapshot yet. */
    data object NoData : WidgetView
}

/**
 * Everything the Android widgets share: their state (which favourite, when they last ticked), the
 * snapshot the app writes (`WidgetSync`), and the background refresh.
 */
object RouteWidgets {
    /** The favourite a widget shows; unset means "the first favourite". */
    val FavouriteKey = stringPreferencesKey("favourite_id")

    /** Written by [WidgetTicker]; changing it is what makes Glance recompose with a new "now". */
    val TickKey = longPreferencesKey("tick_epoch_millis")

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private const val PERIODIC_WORK = "widget-refresh"
    private const val NOW_WORK = "widget-refresh-now"

    fun snapshotFile(context: Context) =
        File(ReisjeApplication.dataDirectory(context.applicationContext as android.app.Application), WidgetSnapshot.FILE_NAME)

    fun readSnapshot(context: Context): WidgetSnapshot? =
        WidgetSnapshot.decode(runCatching { snapshotFile(context).readText() }.getOrNull())

    /** What a widget showing [favouriteId] (null: the first favourite) shows at [at]. */
    fun view(snapshot: WidgetSnapshot?, favouriteId: String?, at: Instant): WidgetView {
        snapshot ?: return WidgetView.NoData
        val route = if (favouriteId != null) snapshot.route(favouriteId) ?: return WidgetView.Deleted else snapshot.routes.firstOrNull()
        route ?: return WidgetView.NoRoutes
        return WidgetView.Showing(route, WidgetCountdown.content(route.departures, at))
    }

    suspend fun glanceIds(context: Context): List<GlanceId> =
        GlanceAppWidgetManager(context).getGlanceIds(RouteWidget::class.java)

    private fun providers(context: Context) =
        listOf(SmallRouteWidgetReceiver::class.java, MediumRouteWidgetReceiver::class.java).map { ComponentName(context, it) }

    fun hasWidgets(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return providers(context).any { manager.getAppWidgetIds(it).isNotEmpty() }
    }

    /**
     * Takes every widget off the home screen (Reset app). Only the launcher can delete a widget, but
     * Android drops the widgets of a provider that is switched off. So both are switched off until
     * their widgets are gone, then on again, so new ones can be added.
     */
    suspend fun removeAll(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(NOW_WORK)
        stop(context)
        if (!hasWidgets(context)) return
        // Which route each one shows. If a launcher keeps a widget after all, it says "No routes yet".
        runCatching { glanceIds(context).forEach { id -> updateAppWidgetState(context, id) { it.clear() } } }
            .onFailure { Log.w("ReisjeWidget", "couldn't clear the widgets' routes", it) }
        try {
            setProvidersEnabled(context, false)
            // Android hears about it a second later, or up to ten just after the phone started.
            withTimeoutOrNull(REMOVE_TIMEOUT) { while (hasWidgets(context)) delay(100.milliseconds) }
        } finally {
            setProvidersEnabled(context, true)
        }
    }

    /** At every start: if the app was stopped halfway through [removeAll], its widgets couldn't be added any more. */
    fun restoreProviders(context: Context) = setProvidersEnabled(context, true)

    private fun setProvidersEnabled(context: Context, enabled: Boolean) {
        val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DEFAULT else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        providers(context)
            .filter { context.packageManager.getComponentEnabledSetting(it) != state }
            .forEach { context.packageManager.setComponentEnabledSetting(it, state, PackageManager.DONT_KILL_APP) }
    }

    private val REMOVE_TIMEOUT = 20.seconds

    suspend fun chosenFavourite(context: Context, appWidgetId: Int): String? {
        val id = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
        return getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[FavouriteKey]
    }

    /** Points widget [appWidgetId] at [favouriteId] (widget settings, or a pin from Add a widget), redraws and refreshes it. */
    suspend fun assign(context: Context, appWidgetId: Int, favouriteId: String) {
        val id = GlanceAppWidgetManager(context).getGlanceIdBy(appWidgetId)
        updateAppWidgetState(context, id) { prefs ->
            prefs[FavouriteKey] = favouriteId
            prefs[TickKey] = System.currentTimeMillis()
        }
        RouteWidget().update(context, id)
        keepRefreshing(context)
        refreshNow(context)
    }

    /** The favourites shown on the home screen right now, for the background refresh. */
    suspend fun shownFavouriteIds(context: Context): Set<String> {
        val favourites = KoinPlatform.getKoin().get<FavouritesRepository>()
        favourites.ready.first { it }
        val first = favourites.favourites.value.firstOrNull()?.id
        return glanceIds(context).mapNotNull { id ->
            getAppWidgetState(context, PreferencesGlanceStateDefinition, id)[FavouriteKey] ?: first
        }.toSet()
    }

    /**
     * WorkManager fetches the shown routes every 15 minutes (its shortest period) while any widget
     * exists, so a widget keeps its trains without the app being opened. Needs a network.
     */
    fun keepRefreshing(context: Context) {
        val work = WorkManager.getInstance(context)
        if (!hasWidgets(context)) {
            work.cancelUniqueWork(PERIODIC_WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<WidgetRefreshWorker>(15, TimeUnit.MINUTES)
            .setConstraints(networkConstraint)
            .build()
        work.enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** One refresh as soon as there's a network: a widget was just added or pointed at another route. */
    fun refreshNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<WidgetRefreshWorker>().setConstraints(networkConstraint).build()
        WorkManager.getInstance(context).enqueueUniqueWork(NOW_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun stop(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK)
        WidgetTicker.cancel(context)
    }

    private val networkConstraint = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
}

/**
 * The result of `requestPinAppWidget` from Add a widget: the launcher placed the widget and tells us
 * its id, so it can show the favourite it was added for. Add a widget closes ([WidgetPins]).
 */
class WidgetPinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val favouriteId = intent.getStringExtra(EXTRA_FAVOURITE_ID)
        if (favouriteId == null) return
        WidgetPins.onPlaced(favouriteId)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val result = goAsync()
        RouteWidgets.scope.launch {
            try {
                RouteWidgets.assign(context, appWidgetId, favouriteId)
            } finally {
                result.finish()
            }
        }
    }

    companion object {
        const val EXTRA_FAVOURITE_ID = "com.dontsaybojio.reisje.FAVOURITE_ID"
    }
}
