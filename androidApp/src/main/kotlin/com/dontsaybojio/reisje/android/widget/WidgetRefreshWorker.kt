package com.dontsaybojio.reisje.android.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.dontsaybojio.reisje.data.WidgetSync
import org.koin.mp.KoinPlatform

/**
 * Fetches the routes the widgets show (two pages each, about an hour of trains) and rewrites the
 * snapshot, without the app being opened. Runs every 15 minutes while a widget exists, and once
 * right after a widget is added or pointed at another route ([RouteWidgets]).
 */
class WidgetRefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val shown = RouteWidgets.shownFavouriteIds(applicationContext)
        if (shown.isEmpty()) return Result.success()
        val failures = KoinPlatform.getKoin().get<WidgetSync>().refresh(shown)
        // The snapshot may be unchanged (no redraw then), but the tick chain should run either way.
        WidgetTicker.scheduleNext(applicationContext)
        return if (failures > 0 && runAttemptCount < 2) Result.retry() else Result.success()
    }
}
