package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.map.MapPin
import com.example.finalprojectgroup4.features.map.checkinPins
import com.example.finalprojectgroup4.features.map.filterPins
import com.example.finalprojectgroup4.features.map.venuePins
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests building and filtering the map's pins.
 *
 * Kind: unit test class. Owner: Track D (Daniel).
 */
class MapPinsTest {

    private fun checkin(id: String, lat: Double, lon: Double) = Checkin(
        id = id, userId = "u", venueName = "Venue $id", latitude = lat, longitude = lon,
        category = Category.EVENT, rating = 4, createdAt = 0L, updatedAt = 0L
    )

    private fun pin(id: String, category: Category) =
        MapPin(id, id, category, 43.65, -79.38, isCheckin = false)

    @Test
    fun checkinWithoutPositionIsLeftOut() {
        val pins = checkinPins(listOf(checkin("a", 43.65, -79.38), checkin("b", 0.0, 0.0)))
        assertEquals(listOf("a"), pins.map { it.id })
        assertTrue(pins.single().isCheckin)
    }

    @Test
    fun venueGetsCategoryFromGeoapify() {
        val venue = Venue("p1", "Blue Door", "1 Main St", 43.65, -79.38, "catering.restaurant")
        val pin = venuePins(listOf(venue)).single()
        assertEquals("p1", pin.id)
        assertEquals(Category.RESTAURANT, pin.category)
        assertFalse(pin.isCheckin)
    }

    @Test
    fun allKeepsEveryPin() {
        val pins = listOf(pin("r", Category.RESTAURANT), pin("e", Category.EVENT))
        assertEquals(pins, filterPins(pins, null))
    }

    @Test
    fun categoryKeepsOnlyThatCategory() {
        val pins = listOf(pin("r", Category.RESTAURANT), pin("e", Category.EVENT), pin("o", Category.OTHER))
        assertEquals(listOf("e"), filterPins(pins, Category.EVENT).map { it.id })
    }
}
