package com.example.finalprojectgroup4.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.util.Log
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.remote.GeoapifyClient
import com.example.finalprojectgroup4.data.remote.IpLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor

// a latitude / longitude pair
data class GeoPoint(val latitude: Double, val longitude: Double)

// a position, whether it is a fallback instead of the real location,
// and the city of an IP fallback (null for the fixed point)
data class LocationResult(val point: GeoPoint, val isFallback: Boolean, val city: String? = null)

/**
 * Gives the user's current position. When it can't be found, gives the position of the
 * internet connection, or a fixed point if that fails too.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class LocationProvider(
    context: Context,
    private val geoapify: GeoapifyClient = GeoapifyClient()
) {

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    // true when precise or approximate location is allowed
    fun hasPermission(): Boolean = PERMISSIONS.any(::isGranted)

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    // providers allowed by the permission the app holds
    private fun allowedProviders(): List<String> =
        providersFor(hasFineLocation = isGranted(Manifest.permission.ACCESS_FINE_LOCATION))

    // the user's position, or a fallback when it can't be found; never throws
    // without permission: the fixed FALLBACK point
    suspend fun currentOrFallback(): LocationResult {
        if (!hasPermission()) return LocationResult(FALLBACK, isFallback = true)
        val location = requestFix() ?: lastKnown()
        return if (location != null) {
            LocationResult(GeoPoint(location.latitude, location.longitude), isFallback = false)
        } else {
            ipFallback()
        }
    }

    // the internet connection's position, or FALLBACK if the lookup fails
    private suspend fun ipFallback(): LocationResult {
        val ip = ipLocation() ?: return LocationResult(FALLBACK, isFallback = true)
        return LocationResult(GeoPoint(ip.latitude, ip.longitude), isFallback = true, city = ip.city)
    }

    // the IP lookup; null if it fails
    private suspend fun ipLocation(): IpLocation? =
        try {
            geoapify.locationFromIp()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "IP location lookup failed", e)
            null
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
    @RequiresPermission(anyOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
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

        // downtown Toronto, used without permission or when the IP lookup fails
        val FALLBACK = GeoPoint(43.6532, -79.3832)

        private const val PROVIDER_TIMEOUT_MS = 3_000L
        private const val TAG = "LocationProvider"
    }
}
