package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.home.distanceMeters
import com.example.finalprojectgroup4.features.home.geoapifyCategory
import com.example.finalprojectgroup4.features.home.toNearbyItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests turning Geoapify venues into Home items, and distances.
 *
 * Kind: unit test class. Owner: Track D (Daniel).
 */
class NearbyVenueMapperTest {

    @Test
    fun categoryMapsFromGeoapifyPrefix() {
        assertEquals(Category.RESTAURANT, geoapifyCategory("catering.restaurant"))
        assertEquals(Category.EVENT, geoapifyCategory("entertainment.culture"))
        assertEquals(Category.OTHER, geoapifyCategory(""))
    }

    @Test
    fun onlyEventsVenueActivitiesAreEvents() {
        // other activities are Other
        assertEquals(Category.EVENT, geoapifyCategory("activity.events_venue"))
        assertEquals(Category.OTHER, geoapifyCategory("activity.community_center"))
        assertEquals(Category.OTHER, geoapifyCategory("activity.sport_club"))
    }

    @Test
    fun samePointIsZeroMeters() {
        assertEquals(0, distanceMeters(43.65, -79.38, 43.65, -79.38))
    }

    @Test
    fun oneThousandthDegreeOfLatitudeIsAbout111Meters() {
        val d = distanceMeters(43.650, -79.38, 43.651, -79.38)
        assertTrue("was $d", d in 105..117)
    }

    @Test
    fun venueMapsToItemWithDistance() {
        val venue = Venue("p1", "Blue Door", "1 Main St", 43.651, -79.38, "catering.restaurant")
        val item = venue.toNearbyItem(43.650, -79.38)
        assertEquals("p1", item.id)
        assertEquals(Category.RESTAURANT, item.category)
        assertTrue(item.distanceMeters in 105..117)
    }
}
