package com.dontsaybojio.reisje.data

import kotlinx.io.IOException

internal actual inline fun <T> browserErrorsAsIo(block: () -> T): T =
    try {
        block()
    } catch (e: Exception) {
        // Already one the app knows: a timeout, an error answer, a cancelled coroutine.
        throw e
    } catch (e: Throwable) {
        // Ktor's `Error("Fail to fetch")`, or the browser's own error (`JsException`).
        throw IOException(e.message ?: "The browser refused", e)
    }
