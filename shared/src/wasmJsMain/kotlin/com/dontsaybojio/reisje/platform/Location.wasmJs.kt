package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The browser asks by itself at the first reading, so this takes one. Needs HTTPS or localhost; without, the answer is no. */
@Composable
actual fun rememberLocationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    return remember { { BrowserLocation.request { currentOnResult(it) } } }
}

/**
 * The browser's location (`navigator.geolocation`): a reading up to 2 minutes old, or a new one within 10 seconds.
 *
 * Reading it makes the browser ask when it hasn't an answer yet, so only [request] may do that. The browser
 * is asked beforehand whether location is allowed. Safari may forget a yes after a while: then the app
 * goes on without, rather than have a question appear at New favourite.
 */
object BrowserLocation : LocationProvider {
    private var allowed = false

    /** Waiting for the user's answer. */
    private var onAnswer: ((Boolean) -> Unit)? = null

    init {
        watchPermission { state ->
            when (state) {
                "granted" -> answer(true)
                "denied" -> answer(false)
                // Taken back in the browser's settings, or not asked yet.
                else -> allowed = false
            }
        }
    }

    private fun answer(yes: Boolean) {
        allowed = yes
        onAnswer?.also { onAnswer = null }?.invoke(yes)
    }

    override fun isAllowed(): Boolean = allowed

    /** Shows the browser's question if the user hasn't answered it yet, then calls [onResult], once. */
    fun request(onResult: (allowed: Boolean) -> Unit) {
        if (allowed) return onResult(true)
        onAnswer = onResult
        readPosition(
            // Usually the permission itself is quicker (above), but not every browser reports it.
            onFix = { _, _, _ -> answer(true) },
            // Allowed, but there's no reading: that isn't a no.
            onError = { code -> answer(code != PERMISSION_DENIED) },
        )
    }

    override suspend fun currentLocation(): GeoFix? {
        if (!allowed) return null
        return suspendCancellableCoroutine { cont ->
            readPosition(
                onFix = { lat, lng, accuracy -> if (cont.isActive) cont.resume(GeoFix(lat, lng, accuracy)) },
                onError = { code ->
                    if (code == PERMISSION_DENIED) allowed = false
                    if (cont.isActive) cont.resume(null)
                },
            )
        }
    }

    private fun readPosition(onFix: (Double, Double, Double) -> Unit, onError: (Int) -> Unit) = getCurrentPosition(
        onFix,
        onError,
        maximumAge = 2.minutes.inWholeMilliseconds.toInt(),
        timeout = 10.seconds.inWholeMilliseconds.toInt(),
    )

    private const val PERMISSION_DENIED = 1
}

/** Calls [onState] with "granted", "denied" or "prompt", now and at every change. Never, in a browser that can't tell. */
private fun watchPermission(onState: (String) -> Unit) {
    js(
        """{
        if (navigator.permissions && navigator.permissions.query) {
            navigator.permissions.query({ name: 'geolocation' }).then((status) => {
                onState(status.state);
                status.onchange = () => onState(status.state);
            }, () => {});
        }
        }""",
    )
}

private fun getCurrentPosition(onFix: (Double, Double, Double) -> Unit, onError: (Int) -> Unit, maximumAge: Int, timeout: Int) {
    js(
        """{
        if (navigator.geolocation) {
            navigator.geolocation.getCurrentPosition(
                (p) => onFix(p.coords.latitude, p.coords.longitude, p.coords.accuracy),
                (e) => onError(e.code),
                { enableHighAccuracy: false, maximumAge: maximumAge, timeout: timeout }
            );
        } else {
            onError(1);
        }
        }""",
    )
}
