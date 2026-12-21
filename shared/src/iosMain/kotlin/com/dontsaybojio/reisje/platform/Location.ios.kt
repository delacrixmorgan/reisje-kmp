package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import platform.CoreLocation.CLLocation
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.CLLocationManagerDelegateProtocol
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse
import platform.CoreLocation.kCLAuthorizationStatusNotDetermined
import platform.CoreLocation.kCLLocationAccuracyHundredMeters
import platform.Foundation.NSError
import platform.Foundation.timeIntervalSinceNow
import platform.darwin.NSObject
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private fun CLLocationManager.allowed(): Boolean =
    authorizationStatus == kCLAuthorizationStatusAuthorizedWhenInUse || authorizationStatus == kCLAuthorizationStatusAuthorizedAlways

/** CoreLocation reports to a delegate; this one hands each answer to whoever is waiting for it. */
private class LocationDelegate : NSObject(), CLLocationManagerDelegateProtocol {
    var onLocation: ((CLLocation?) -> Unit)? = null
    var onAuthorizationChange: (() -> Unit)? = null

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        val callback = onLocation ?: return
        onLocation = null
        callback(didUpdateLocations.lastOrNull() as? CLLocation)
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        val callback = onLocation ?: return
        onLocation = null
        callback(null)
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        onAuthorizationChange?.invoke()
    }
}

/**
 * "When in use" location, asked for from the Nearest station screen. The prompt shows
 * `NSLocationWhenInUseUsageDescription` (Info.plist, English and Dutch).
 */
@Composable
actual fun rememberLocationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)
    val scope = rememberCoroutineScope()
    val authorization = remember { LocationAuthorization() }
    return remember { { scope.launch { currentOnResult(authorization.request()) } } }
}

private class LocationAuthorization {
    private val manager = CLLocationManager()
    private val delegate = LocationDelegate()

    init {
        manager.delegate = delegate
    }

    /** Shows the prompt if the user hasn't answered yet; returns whether location is allowed. */
    suspend fun request(): Boolean {
        if (manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) return manager.allowed()
        suspendCancellableCoroutine { cont ->
            // Also called once when the delegate is set; only an answer counts.
            delegate.onAuthorizationChange = {
                if (manager.authorizationStatus != kCLAuthorizationStatusNotDetermined && cont.isActive) cont.resume(Unit)
            }
            cont.invokeOnCancellation { delegate.onAuthorizationChange = null }
            manager.requestWhenInUseAuthorization()
        }
        delegate.onAuthorizationChange = null
        return manager.allowed()
    }
}

/**
 * CoreLocation: a reading up to 2 minutes old, or one new reading at about 100 m accuracy (enough to
 * tell stations apart, and quick without GPS). Gives up after 10 seconds. Runs on the main thread,
 * which CoreLocation needs for its callbacks.
 */
@OptIn(ExperimentalForeignApi::class)
class IosLocationProvider : LocationProvider {
    private val manager = CLLocationManager()
    private val delegate = LocationDelegate()
    private val mutex = Mutex()

    init {
        manager.delegate = delegate
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    override fun isAllowed(): Boolean = manager.allowed()

    override suspend fun currentLocation(): GeoFix? = withContext(Dispatchers.Main) {
        if (!manager.allowed()) return@withContext null
        manager.location?.takeIf { -it.timestamp.timeIntervalSinceNow < MAX_AGE_SECONDS }?.let { return@withContext it.toFix() }
        mutex.withLock {
            withTimeoutOrNull(10.seconds) {
                suspendCancellableCoroutine { cont ->
                    delegate.onLocation = { location -> if (cont.isActive) cont.resume(location) }
                    cont.invokeOnCancellation { delegate.onLocation = null }
                    manager.requestLocation()
                }
            }?.toFix()
        }
    }

    private fun CLLocation.toFix(): GeoFix = coordinate.useContents {
        GeoFix(latitude, longitude, horizontalAccuracy.takeIf { it >= 0 })
    }

    private companion object {
        val MAX_AGE_SECONDS = 2.minutes.inWholeSeconds.toDouble()
    }
}
