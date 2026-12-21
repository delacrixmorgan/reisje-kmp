package com.dontsaybojio.reisje.android.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.glance.appwidget.state.updateAppWidgetState
import com.dontsaybojio.reisje.domain.WidgetCountdown
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Re-renders the widgets each time a shown minute changes (phase 0 decision (a)).
 *
 * Uses a non-wakeup RTC alarm with a short window: no exact-alarm permission needed, nothing fires
 * while the screen is off, and an overdue alarm fires as soon as the phone wakes, so the widget is
 * corrected right when someone looks at it.
 *
 * Android delivers these alarms up to about 45 s late (measured in phase 0). So the widgets count
 * from [LEAD] ahead of the real time, and a tick that lands up to [LEAD] late still never shows one
 * minute too many, which is the unsafe direction for "will I make it?". The departure time next to
 * the minutes is always exact.
 */
object WidgetTicker {
    val LEAD = 30.seconds

    private const val WINDOW_MS = 5_000L
    private const val TAG = "ReisjeWidget"

    /** Stamps "now" into every widget's state (that makes Glance recompose), then schedules the next tick. */
    suspend fun refresh(context: Context, reason: String) {
        val now = Clock.System.now()
        val ids = RouteWidgets.glanceIds(context)
        ids.forEach { id ->
            updateAppWidgetState(context, id) { it[RouteWidgets.TickKey] = now.toEpochMilliseconds() }
            RouteWidget().update(context, id)
        }
        Log.d(TAG, "refresh ($reason): ${ids.size} widgets")
        scheduleNext(context, now)
    }

    /** The next moment any widget's minutes change, minus the lead; nothing when no train is left. */
    fun scheduleNext(context: Context, now: Instant = Clock.System.now()) {
        val snapshot = RouteWidgets.readSnapshot(context)
        val ahead = now + LEAD
        val next = snapshot?.routes.orEmpty().mapNotNull { WidgetCountdown.nextChange(it.departures, ahead) }.minOrNull()
        val pending = pendingTick(context)
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (next == null || !RouteWidgets.hasWidgets(context)) {
            alarms.cancel(pending)
            Log.d(TAG, "no upcoming change: ticks stopped")
            return
        }
        // A quarter second past the change, so the recomputed minute is already the new one.
        val triggerAt = (next - LEAD).toEpochMilliseconds() + 250
        alarms.setWindow(AlarmManager.RTC, triggerAt, WINDOW_MS, pending)
    }

    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingTick(context))
    }

    private fun pendingTick(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, WidgetTickReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class WidgetTickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        RouteWidgets.scope.launch {
            try {
                WidgetTicker.refresh(context, "alarm")
            } finally {
                result.finish()
            }
        }
    }
}
