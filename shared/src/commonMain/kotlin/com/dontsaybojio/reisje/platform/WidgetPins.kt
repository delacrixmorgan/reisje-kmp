package com.dontsaybojio.reisje.platform

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Widgets the launcher has placed after [WidgetBridge.requestPinWidget], by favourite id. The
 * request itself only opens the phone's dialog; Android's WidgetPinnedReceiver calls [onPlaced]
 * once the widget is really there, and Add a widget closes. Cancelling the dialog reports nothing.
 *
 * Nothing is replayed: a late report can't close an Add a widget screen opened afterwards.
 */
object WidgetPins {
    private val events = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val placed: SharedFlow<String> = events.asSharedFlow()

    fun onPlaced(favouriteId: String) {
        events.tryEmit(favouriteId)
    }
}
