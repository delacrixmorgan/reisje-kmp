package com.dontsaybojio.reisje.android.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.dontsaybojio.reisje.android.MainActivity
import com.dontsaybojio.reisje.ui.widget.WidgetRoutePicker
import kotlinx.coroutines.launch

/**
 * The widget's settings: which route it shows. The launcher opens it when a widget is added from its
 * widget list and from "Widget settings"; a widget whose route was deleted opens it on tap.
 */
class RouteWidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        // Backing out of a new widget's settings cancels adding it.
        setResult(RESULT_CANCELED, result)

        var selected by mutableStateOf<String?>(null)
        lifecycleScope.launch { selected = RouteWidgets.chosenFavourite(this@RouteWidgetConfigActivity, appWidgetId) }

        setContent {
            WidgetRoutePicker(
                selectedId = selected,
                onPick = { favouriteId ->
                    lifecycleScope.launch {
                        RouteWidgets.assign(applicationContext, appWidgetId, favouriteId)
                        setResult(RESULT_OK, result)
                        finish()
                    }
                },
                onClose = { finish() },
                onOpenApp = {
                    startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    finish()
                },
            )
        }
    }
}
