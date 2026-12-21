package com.dontsaybojio.reisje.platform

import androidx.compose.runtime.Composable

/** One location reading. [accuracyMeters] is the radius the true position lies in; null when unknown. */
data class GeoFix(val lat: Double, val lng: Double, val accuracyMeters: Double?)

/**
 * The phone's location, used once to suggest the nearest station in New favourite (PLAN.md phase 5).
 * Android: Fused Location (`AndroidLocationProvider`). iOS: CoreLocation (`IosLocationProvider`).
 * Nothing here asks for permission: only "Use my location" on the Nearest station screen does,
 * through [rememberLocationPermissionRequest].
 */
interface LocationProvider {
    /** Location may be read now (the user allowed it, precise or approximate). Never asks. */
    fun isAllowed(): Boolean

    /**
     * One reading: a recent one the phone already has, or a new one within a few seconds.
     * Null when not allowed, location is off, or nothing came in time. Never asks for permission.
     */
    suspend fun currentLocation(): GeoFix?
}

/** No location at all: tests, previews. */
object NoLocation : LocationProvider {
    override fun isAllowed(): Boolean = false
    override suspend fun currentLocation(): GeoFix? = null
}

/**
 * Returns a function that shows the system's location prompt, then calls [onResult] with whether
 * location is now allowed. If the user already answered, it calls [onResult] at once without a prompt.
 * Android: precise and approximate are both requested, and either counts. iOS: "when in use".
 */
@Composable
expect fun rememberLocationPermissionRequest(onResult: (allowed: Boolean) -> Unit): () -> Unit
