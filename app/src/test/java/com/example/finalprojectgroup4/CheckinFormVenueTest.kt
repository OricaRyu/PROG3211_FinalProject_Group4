package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.checkins.CheckinUiState
import com.example.finalprojectgroup4.features.checkins.withVenue
import com.example.finalprojectgroup4.features.checkins.withVenueName
import com.example.finalprojectgroup4.validation.ValidationResult
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.features.checkins.withCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Tests filling the form from a picked venue, and keeping it linked while the name matches.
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

    // form has the venue's id and position
    private fun assertLinkedTo(venue: Venue, form: CheckinUiState) {
        assertEquals(venue.placeId, form.venueId)
        assertEquals(venue.latitude, form.latitude, 0.0)
        assertEquals(venue.longitude, form.longitude, 0.0)
    }

    // form has no venue id, position 0, 0
    private fun assertNotLinked(form: CheckinUiState) {
        assertNull(form.venueId)
        assertEquals(0.0, form.latitude, 0.0)
        assertEquals(0.0, form.longitude, 0.0)
    }

    // ---------- Picking a venue ----------

    @Test
    fun pickingVenueFillsNameAddressIdAndPosition() {
        val form = CheckinUiState().withVenue(mapleBistro)
        assertEquals("Maple Bistro", form.venueName)
        assertEquals("123 Queen St, Waterloo", form.address)
        assertLinkedTo(mapleBistro, form)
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
        val jazzNight = mapleBistro.copy(placeId = "place-456", name = "Jazz Night", latitude = 1.0, longitude = 2.0)
        val form = CheckinUiState().withVenue(mapleBistro).withVenue(jazzNight)
        assertLinkedTo(jazzNight, form)
    }

    @Test
    fun venueWithNoNameIsIgnored() {
        // unnamed result
        val before = CheckinUiState(venueName = "Corner Cafe")
        val form = before.withVenue(mapleBistro.copy(name = "  "))
        assertEquals(before, form)
    }

    // ---------- Typing in the Venue field ----------

    @Test
    fun typedVenueIsNotLinked() {
        assertNotLinked(CheckinUiState().withVenueName("Corner Cafe"))
    }

    @Test
    fun replacingTheNameUnlinksTheVenue() {
        // "Corner Cafe" doesn't get Maple Bistro's position
        val form = CheckinUiState().withVenue(mapleBistro).withVenueName("Corner Cafe")
        assertNotLinked(form)
    }

    @Test
    fun emptyingTheNameUnlinksTheVenue() {
        assertNotLinked(CheckinUiState().withVenue(mapleBistro).withVenueName(""))
    }

    @Test
    fun typingThePickedNameAgainLinksItBack() {
        // cleared, then the same name typed back
        val form = CheckinUiState().withVenue(mapleBistro)
            .withVenueName("")
            .withVenueName("Maple Bistro")
        assertLinkedTo(mapleBistro, form)
    }

    @Test
    fun caseAndEndSpacesDontUnlink() {
        val form = CheckinUiState().withVenue(mapleBistro).withVenueName(" maple bistro ")
        assertLinkedTo(mapleBistro, form)
    }

    @Test
    fun savedCheckinVenueLinksBackOnEdit() {
        // Edit: retyping the saved venue's name
        val editing = CheckinUiState(isEditing = true, venueName = "Maple Bistro", pickedVenue = mapleBistro)
        val form = editing.withVenueName("").withVenueName("Maple Bistro")
        assertLinkedTo(mapleBistro, form)
    }

    // ---------- Suggested category ----------

    @Test
    fun pickingRestaurantSuggestsRestaurant() {
        val form = CheckinUiState(category = Category.OTHER).withVenue(mapleBistro)
        assertEquals(Category.RESTAURANT, form.category)
    }

    @Test
    fun pickingEventsVenueSuggestsEvent() {
        val hall = mapleBistro.copy(placeId = "place-789", name = "Concert Hall", category = "activity,activity.events_venue")
        assertEquals(Category.EVENT, CheckinUiState().withVenue(hall).category)
    }

    @Test
    fun pickingOtherPlaceSuggestsOther() {
        val shop = mapleBistro.copy(name = "Corner Store", category = "commercial.supermarket")
        assertEquals(Category.OTHER, CheckinUiState().withVenue(shop).category)
    }

    @Test
    fun userCanChangeTheSuggestedCategory() {
        val form = CheckinUiState().withVenue(mapleBistro).withCategory(Category.EVENT)
        assertEquals(Category.EVENT, form.category)
    }

    @Test
    fun categoryChosenBeforePickingIsKept() {
        // Event tapped, then a restaurant picked
        val form = CheckinUiState().withCategory(Category.EVENT).withVenue(mapleBistro)
        assertEquals(Category.EVENT, form.category)
    }

    @Test
    fun venueWithNoCategoryKeepsTheCurrentCategory() {
        // search result without a category
        val starbucks = mapleBistro.copy(name = "Starbucks", category = "")
        assertEquals(Category.RESTAURANT, CheckinUiState(category = Category.RESTAURANT).withVenue(starbucks).category)
        assertEquals(Category.EVENT, CheckinUiState(category = Category.EVENT).withVenue(starbucks).category)
    }
}