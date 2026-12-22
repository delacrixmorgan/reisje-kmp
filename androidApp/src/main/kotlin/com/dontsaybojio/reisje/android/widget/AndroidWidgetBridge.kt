package com.dontsaybojio.reisje.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.dontsaybojio.reisje.platform.WidgetBridge
import com.dontsaybojio.reisje.platform.WidgetSize
import kotlinx.coroutines.launch

/** The shared code's way to the Glance widgets: redraw after a new snapshot, and pin new ones. */
class AndroidWidgetBridge(context: Context) : WidgetBridge {
    private val context = context.applicationContext

    override fun reloadWidgets() {
        RouteWidgets.scope.launch { WidgetTicker.refresh(context, "new snapshot") }
    }

    override val canPinWidgets: Boolean
        get() = AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    /**
     * The launcher shows its own "Add to home screen" dialog. When the widget is placed,
     * [WidgetPinnedReceiver] learns its id and points it at [favouriteId].
     */
    override fun requestPinWidget(favouriteId: String, size: WidgetSize): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val receiver = if (size == WidgetSize.Medium) MediumRouteWidgetReceiver::class.java else SmallRouteWidgetReceiver::class.java
        val callback = PendingIntent.getBroadcast(
            context,
            favouriteId.hashCode(),
            Intent(context, WidgetPinnedReceiver::class.java).putExtra(WidgetPinnedReceiver.EXTRA_FAVOURITE_ID, favouriteId),
            // Mutable: the launcher adds the new widget's id to it.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        return manager.requestPinAppWidget(ComponentName(context, receiver), null, callback)
    }

    override fun removeWidgets() {
        RouteWidgets.scope.launch { RouteWidgets.removeAll(context) }
    }
}
