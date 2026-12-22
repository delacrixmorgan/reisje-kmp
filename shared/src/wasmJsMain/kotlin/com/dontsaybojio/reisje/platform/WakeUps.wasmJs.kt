package com.dontsaybojio.reisje.platform

import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.w3c.dom.events.Event

internal actual fun wakeUps(): Flow<Unit> = callbackFlow {
    val online: (Event) -> Unit = { trySend(Unit) }
    val visibility: (Event) -> Unit = { if (documentIsVisible()) trySend(Unit) }
    window.addEventListener("online", online)
    document.addEventListener("visibilitychange", visibility)
    awaitClose {
        window.removeEventListener("online", online)
        document.removeEventListener("visibilitychange", visibility)
    }
}

private fun documentIsVisible(): Boolean = js("document.visibilityState === 'visible'")
