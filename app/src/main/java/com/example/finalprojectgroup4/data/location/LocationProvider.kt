package com.example.finalprojectgroup4.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor

/** A latitude / longitude pair. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/** A position plus whether it is the fixed fallback rather than the user's real location. */
data class LocationResult(val point: GeoPoint, val isFallback: Boolean)

/**
 * Gives the user's current position, or a fixed fallback point when we can't get it.
 * Fallback cases: permission denied, location turned off, or no fix within a few seconds.
 * Home, the Map and venue search check hasPermission() first and load no venues without permission.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class LocationProvider(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** True when the user allowed precise or approximate location. */
    fun hasPermission(): Boolean = PERMISSIONS.any(::isGranted)

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun allowedProviders(): List<String> =
        providersFor(hasFineLocation = isGranted(Manifest.permission.ACCESS_FINE_LOCATION))

    /**
     * The user's position, or [FALLBACK] (flagged with isFallback = true) when we can't get it.
     * Never throws.
     */
    suspend fun currentOrFallback(): LocationResult {
        if (!hasPermission()) return LocationResult(FALLBACK, isFallback = true)
        val location = requestFix() ?: lastKnown()
        return if (location != null) {
            LocationResult(GeoPoint(location.latitude, location.longitude), isFallback = false)
        } else {
            LocationResult(FALLBACK, isFallback = true)
        }
    }

    /**
     * Asks each allowed, enabled provider for one fresh fix; the first one that answers wins.
     * Each provider gets its own timeout, so a silent GPS indoors can't starve the network provider.
     */
    private suspend fun requestFix(): Location? {
        for (provider in allowedProviders()) {
            // Each provider has its own try/catch so one failing doesn't stop the others
            val location = try {
                if (!locationManager.isProviderEnabled(provider)) null
                else withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { requestFrom(provider) }
            } catch (e: SecurityException) {
                null
            } catch (e: IllegalArgumentException) {
                null // provider doesn't exist on this device
            }
            if (location != null) return location
        }
        return null
    }

    private suspend fun requestFrom(provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                locationManager, provider, signal, Executor { it.run() }
            ) { location -> continuation.resumeWith(Result.success(location)) }
        }

    /** Older position the phone already knows, used if a fresh fix doesn't arrive in time. */
    private fun lastKnown(): Location? =
        allowedProviders().mapNotNull { provider ->
            try {
                locationManager.getLastKnownLocation(provider)
            } catch (e: SecurityException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        }.maxByOrNull { it.time }

    companion object {
        /**
         * Providers the app may use with the permission it holds: GPS needs precise (fine) location,
         * while NETWORK works with approximate (coarse) location too. Asking for GPS with
         * coarse-only permission throws SecurityException.
         */
        internal fun providersFor(hasFineLocation: Boolean): List<String> =
            if (hasFineLocation) {
                listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            } else {
                listOf(LocationManager.NETWORK_PROVIDER)
            }

        val PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        /** Used when location is unavailable: downtown Toronto. */
        val FALLBACK = GeoPoint(43.6532, -79.3832)

        private const val PROVIDER_TIMEOUT_MS = 3_000L
    }
}
