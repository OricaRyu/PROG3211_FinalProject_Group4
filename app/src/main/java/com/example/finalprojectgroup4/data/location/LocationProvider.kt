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

/**
 * Gives the user's current position, or a fixed fallback point when we can't get it.
 * Fallback cases: permission denied, location turned off, or no fix within a few seconds.
 * That way the app keeps working whatever the user decides.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class LocationProvider(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** True when the user allowed precise or approximate location. */
    fun hasPermission(): Boolean = PERMISSIONS.any {
        ContextCompat.checkSelfPermission(appContext, it) == PackageManager.PERMISSION_GRANTED
    }

    /** The user's position, or [FALLBACK] when we can't get it. Never throws. */
    suspend fun currentOrFallback(): GeoPoint {
        if (!hasPermission()) return FALLBACK
        return try {
            val location = withTimeoutOrNull(FIX_TIMEOUT_MS) { requestFix() } ?: lastKnown()
            if (location != null) GeoPoint(location.latitude, location.longitude) else FALLBACK
        } catch (e: SecurityException) {
            // Permission revoked between the check and the request
            FALLBACK
        }
    }

    /** Asks the best enabled provider for one fresh fix. */
    private suspend fun requestFix(): Location? {
        val provider = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .firstOrNull { locationManager.isProviderEnabled(it) } ?: return null
        return suspendCancellableCoroutine { continuation ->
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                locationManager, provider, signal, Executor { it.run() }
            ) { location -> continuation.resumeWith(Result.success(location)) }
        }
    }

    /** Older position the phone already knows, used if a fresh fix doesn't arrive in time. */
    private fun lastKnown(): Location? =
        locationManager.getProviders(true)
            .mapNotNull { locationManager.getLastKnownLocation(it) }
            .maxByOrNull { it.time }

    companion object {
        val PERMISSIONS = arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        /** Used when location is unavailable: downtown Toronto (same point as the API check screen). */
        val FALLBACK = GeoPoint(43.6532, -79.3832)

        private const val FIX_TIMEOUT_MS = 5_000L
    }
}
