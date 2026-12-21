package com.dontsaybojio.reisje.platform

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private val LOCATION_PERMISSIONS = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

/** Precise or approximate: either is enough (approximate may just not give a confident suggestion). */
internal fun hasLocationPermission(context: Context): Boolean =
    LOCATION_PERMISSIONS.any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }

/**
 * The system prompt asks for precise and approximate together, so the user can pick either. Android
 * shows no text of ours in it: the Nearest station screen before it is the rationale. If the user has
 * already said no twice, Android answers "no" without a prompt, and the app simply goes on.
 */
@Composable
actual fun rememberLocationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        currentOnResult(grants.values.any { it } || hasLocationPermission(context))
    }
    return remember(launcher, context) {
        { if (hasLocationPermission(context)) currentOnResult(true) else launcher.launch(LOCATION_PERMISSIONS) }
    }
}

/**
 * Fused Location: a reading up to 2 minutes old, or a new one at "balanced" accuracy (about 100 m,
 * from Wi-Fi and cell towers, so it's quick indoors and needs no GPS). On a phone without Google Play
 * services it falls back to Android's own LocationManager. Gives up after [TIMEOUT].
 */
class AndroidLocationProvider(context: Context) : LocationProvider {
    private val app = context.applicationContext

    override fun isAllowed(): Boolean = hasLocationPermission(app)

    override suspend fun currentLocation(): GeoFix? {
        if (!isAllowed()) return null
        return withTimeoutOrNull(TIMEOUT) { fused() ?: platform() }?.toFix()
    }

    @SuppressLint("MissingPermission") // checked in currentLocation
    private suspend fun fused(): Location? = try {
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_AGE.inWholeMilliseconds)
            .setDurationMillis(FUSED_DURATION.inWholeMilliseconds)
            .build()
        val cancel = CancellationTokenSource()
        LocationServices.getFusedLocationProviderClient(app).getCurrentLocation(request, cancel.token).await(cancel)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // No Google Play services, or it failed: try the platform.
        null
    }

    @SuppressLint("MissingPermission") // checked in currentLocation
    private suspend fun platform(): Location? {
        val manager = app.getSystemService(LocationManager::class.java) ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        providers.firstNotNullOfOrNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()?.takeIf { it.ageMillis() < MAX_AGE.inWholeMilliseconds }
        }?.let { return it }
        val provider = providers.firstOrNull() ?: return null
        return suspendCancellableCoroutine { cont ->
            val signal = CancellationSignal()
            cont.invokeOnCancellation { signal.cancel() }
            runCatching {
                LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(app)) { location ->
                    if (cont.isActive) cont.resume(location)
                }
            }.onFailure { if (cont.isActive) cont.resume(null) }
        }
    }

    private fun Location.ageMillis(): Long = (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000

    private fun Location.toFix() = GeoFix(latitude, longitude, if (hasAccuracy()) accuracy.toDouble() else null)

    private companion object {
        val MAX_AGE = 2.minutes
        val FUSED_DURATION = 8.seconds
        val TIMEOUT = 10.seconds
    }
}
