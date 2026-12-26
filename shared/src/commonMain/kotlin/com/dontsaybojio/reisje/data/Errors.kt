package com.dontsaybojio.reisje.data

import io.ktor.client.plugins.ResponseException
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException

/** Why a fetch failed, as far as the UI cares. */
enum class FetchError {
    /** No connection, DNS, timeout: the offline banner ("No connection · times from 08:10"). */
    Offline,

    /** The proxy or NS answered with an error, or sent something we couldn't read. */
    Server,
}

fun Throwable.toFetchError(): FetchError = when (this) {
    is ResponseException -> FetchError.Server
    // Ktor's timeouts and engine errors (OkHttp, Darwin) are all kotlinx.io IOExceptions; the browser's become one (browserErrorsAsIo).
    is IOException -> FetchError.Offline
    else -> FetchError.Server
}

/** Like [runCatching], but never swallows coroutine cancellation. */
internal inline fun <T> runCatchingNonCancellation(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

/**
 * Runs [block]. In a browser, a failed fetch and a full or blocked `localStorage` throw something that
 * isn't an `Exception`, so nothing here would catch it: there it becomes an [IOException].
 * Android and iOS already throw those.
 */
internal expect inline fun <T> browserErrorsAsIo(block: () -> T): T
