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

// a latitude / longitude pair
data class GeoPoint(val latitude: Double, val longitude: Double)

// a position, and whether it is the fallback instead of the real location
data class LocationResult(val point: GeoPoint, val isFallback: Boolean)

/**
 * Gives the user's current position, or a fixed fallback point when it can't be found.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class LocationProvider(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    // true when precise or approximate location is allowed
    fun hasPermission(): Boolean = PERMISSIONS.any(::isGranted)

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    // providers allowed by the permission the app holds
    private fun allowedProviders(): List<String> =
        providersFor(hasFineLocation = isGranted(Manifest.permission.ACCESS_FINE_LOCATION))

    // the user's position, or FALLBACK when it can't be found; never throws
    suspend fun currentOrFallback(): LocationResult {
        if (!hasPermission()) return LocationResult(FALLBACK, isFallback = true)
        val location = requestFix() ?: lastKnown()
        return if (location != null) {
            LocationResult(GeoPoint(location.latitude, location.longitude), isFallback = false)
        } else {
            LocationResult(FALLBACK, isFallback = true)
        }
    }

    // asks each provider for a fresh position, each with its own timeout; first answer wins
    private suspend fun requestFix(): Location? {
        for (provider in allowedProviders()) {
            // one provider failing doesn't stop the others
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

    // one position from one provider, or null
    private suspend fun requestFrom(provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                locationManager, provider, signal, Executor { it.run() }
            ) { location -> continuation.resumeWith(Result.success(location)) }
        }

    // the newest position the phone already knows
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
        // GPS needs precise location; NETWORK also works with approximate location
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

        // downtown Toronto, used when location is unavailable
        val FALLBACK = GeoPoint(43.6532, -79.3832)

        private const val PROVIDER_TIMEOUT_MS = 3_000L
    }
}
