package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.remote.venueErrorMessage
import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Tests the message shown for each failed venue request.
 *
 * Kind: unit test class. Owner: Track D (Daniel).
 */
class VenueErrorsTest {

    @Test
    fun networkOffIsNoNetwork() {
        assertEquals(R.string.error_venues_no_network, venueErrorMessage(UnknownHostException("api.geoapify.com")))
    }

    @Test
    fun timeoutIsNoNetwork() {
        assertEquals(R.string.error_venues_no_network, venueErrorMessage(SocketTimeoutException()))
    }

    @Test
    fun httpErrorIsApiError() {
        assertEquals(R.string.error_venues_api, venueErrorMessage(IllegalStateException("HTTP 401")))
    }

    @Test
    fun badJsonIsApiError() {
        assertEquals(R.string.error_venues_api, venueErrorMessage(JSONException("bad json")))
    }
}
