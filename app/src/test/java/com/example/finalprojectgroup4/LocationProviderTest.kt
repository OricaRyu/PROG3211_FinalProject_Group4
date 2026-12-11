package com.example.finalprojectgroup4

import android.location.LocationManager
import com.example.finalprojectgroup4.data.location.LocationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * Tests which location providers each permission allows.
 *
 * Kind: unit test class. Owner: Track D (Daniel).
 */
class LocationProviderTest {

    @Test
    fun fineLocationTriesGpsThenNetwork() {
        assertEquals(
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER),
            LocationProvider.providersFor(hasFineLocation = true)
        )
    }

    @Test
    fun coarseOnlyNeverUsesGps() {
        val providers = LocationProvider.providersFor(hasFineLocation = false)
        assertEquals(listOf(LocationManager.NETWORK_PROVIDER), providers)
        assertFalse(LocationManager.GPS_PROVIDER in providers)
    }
}
