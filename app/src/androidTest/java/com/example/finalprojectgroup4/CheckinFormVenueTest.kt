package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.checkins.CheckinUiState
import com.example.finalprojectgroup4.features.checkins.withVenue
import com.example.finalprojectgroup4.features.checkins.withVenueName
import com.example.finalprojectgroup4.validation.ValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for #47: picking a venue from search fills the form, and typing in
 * the Venue field keeps or unlinks the picked venue. No emulator needed.
 *
 * Kind: unit test class. Owner: Track B (Ana).
 */
class CheckinFormVenueTest {

    private val mapleBistro = Venue(
        placeId = "place-123",
        name = "Maple Bistro",
        address = "123 Queen St, Waterloo",
        latitude = 43.4643,
        longitude = -80.5204,
        category = "catering.restaurant"
    )

    @Test
    fun pickingVenueFillsNameAddressIdAndPosition() {
        val form = CheckinUiState().withVenue(mapleBistro)
        assertEquals("Maple Bistro", form.venueName)
        assertEquals("123 Queen St, Waterloo", form.address)
        assertEquals("place-123", form.venueId)
        assertEquals(43.4643, form.latitude, 0.0)
        assertEquals(-80.5204, form.longitude, 0.0)
    }

    @Test
    fun pickingVenueClearsVenueError() {
        val withError = CheckinUiState(venueError = ValidationResult.Error(R.string.error_venue_required))
        assertNull(withError.withVenue(mapleBistro).venueError)
    }

    @Test
    fun venueWithoutAddressKeepsTypedAddress() {
        val form = CheckinUiState(address = "Typed address").withVenue(mapleBistro.copy(address = ""))
        assertEquals("Typed address", form.address)
    }

    @Test
    fun pickingAnotherVenueReplacesThePosition() {
        val other = mapleBistro.copy(placeId = "place-456", name = "Jazz Night", latitude = 1.0, longitude = 2.0)
        val form = CheckinUiState().withVenue(mapleBistro).withVenue(other)
        assertEquals("place-456", form.venueId)
        assertEquals(1.0, form.latitude, 0.0)
        assertEquals(2.0, form.longitude, 0.0)
    }

    @Test
    fun editingTheNameKeepsThePickedVenue() {
        val form = CheckinUiState().withVenue(mapleBistro).withVenueName("Maple Bistro Uptown")
        assertEquals("Maple Bistro Uptown", form.venueName)
        assertEquals("place-123", form.venueId)
        assertEquals(43.4643, form.latitude, 0.0)
    }

    @Test
    fun emptyingTheNameUnlinksTheVenue() {
        val form = CheckinUiState().withVenue(mapleBistro).withVenueName("")
        assertNull(form.venueId)
        assertEquals(0.0, form.latitude, 0.0)
        assertEquals(0.0, form.longitude, 0.0)
    }

    @Test
    fun typedVenueHasNoPlaceId() {
        val form = CheckinUiState().withVenueName("Corner Cafe")
        assertNull(form.venueId)
    }
}