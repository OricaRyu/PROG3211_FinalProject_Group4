package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.remote.GeoapifyClient
import com.example.finalprojectgroup4.data.remote.IpLocation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests reading Geoapify JSON into venues and addresses.
 *
 * Kind: unit test class. Owner: Track D (Daniel).
 */
class GeoapifyClientParseTest {

    private val client = GeoapifyClient(apiKey = "test")

    private fun feature(props: String) = """{"type":"Feature","properties":$props}"""
    private fun collection(vararg features: String) =
        """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""

    @Test
    fun parsesAllFieldsOfAValidFeature() {
        val json = collection(
            feature(
                """{"place_id":"abc","name":"Blue Door","lat":43.65,"lon":-79.38,
                    "formatted":"1 Main St, Toronto","categories":["catering.restaurant","catering"]}"""
            )
        )
        val venue = client.parseVenues(json).single()
        assertEquals("abc", venue.placeId)
        assertEquals("Blue Door", venue.name)
        assertEquals(43.65, venue.latitude, 0.0)
        assertEquals(-79.38, venue.longitude, 0.0)
        assertEquals("1 Main St, Toronto", venue.address)
        assertEquals("catering.restaurant,catering", venue.category) // all categories, in order
    }

    @Test
    fun skipsFeaturesWithMissingNameIdOrCoordinates() {
        val json = collection(
            feature("""{"place_id":"1","lat":1.0,"lon":2.0}"""),            // no name
            feature("""{"name":"X","lat":1.0,"lon":2.0}"""),                // no place_id
            feature("""{"place_id":"3","name":"X","lon":2.0}"""),           // no lat
            feature("""{"place_id":"4","name":"Good","lat":1.0,"lon":2.0}""")
        )
        assertEquals(listOf("4"), client.parseVenues(json).map { it.placeId })
    }

    @Test
    fun missingOptionalFieldsGiveEmptyStrings() {
        val venue = client.parseVenues(
            collection(feature("""{"place_id":"1","name":"X","lat":1.0,"lon":2.0}"""))
        ).single()
        assertEquals("", venue.address)
        assertEquals("", venue.category)
    }

    @Test
    fun noFeaturesGivesEmptyList() {
        assertTrue(client.parseVenues("""{"type":"FeatureCollection"}""").isEmpty())
        assertTrue(client.parseVenues(collection()).isEmpty())
    }

    @Test
    fun jsonNullNameIsSkippedNotShownAsTheTextNull() {
        val json = collection(
            feature("""{"place_id":"1","name":null,"lat":1.0,"lon":2.0}"""),
            feature("""{"place_id":"2","name":"Good","lat":1.0,"lon":2.0,"formatted":null,"categories":[null]}""")
        )
        val venues = client.parseVenues(json)
        assertEquals(listOf("2"), venues.map { it.placeId })
        assertEquals("", venues.single().address)
        assertEquals("", venues.single().category)
    }

    @Test
    fun oneBadEntryDoesNotDropTheValidOnes() {
        val json = """{"features":[null, 5, {"properties":null},
            ${feature("""{"place_id":"ok","name":"Good","lat":1.0,"lon":2.0}""")}]}"""
        assertEquals(listOf("ok"), client.parseVenues(json).map { it.placeId })
    }

    // search results: one "category", some without a "name"
    @Test
    fun parsesAutocompleteFeatures() {
        val json = collection(
            feature(
                """{"datasource":{"sourcename":"openstreetmap"},"name":"Starbucks","country":"Canada",
                    "lon":-79.3801,"lat":43.6561,"formatted":"Starbucks, 100 Queen St W, Toronto, ON, Canada",
                    "address_line1":"Starbucks","address_line2":"100 Queen St W, Toronto, ON, Canada",
                    "place_id":"autocomplete-1"}"""
            ),
            // street address, not a venue
            feature("""{"lon":-79.38,"lat":43.65,"formatted":"100 Queen St W","place_id":"autocomplete-2"}""")
        )
        val venue = client.parseVenues(json, preferAddressLine2 = true).single()
        assertEquals("Starbucks", venue.name)
        // address that comes with a named venue
        assertEquals("100 Queen St W, Toronto, ON, Canada", venue.address)
        assertEquals("", venue.category)
    }

    @Test
    fun autocompleteCategoryIsKept() {
        val json = collection(
            feature("""{"place_id":"a1","name":"Maple Bistro","lat":1.0,"lon":2.0,"category":"catering.restaurant"}""")
        )
        assertEquals("catering.restaurant", client.parseVenues(json, preferAddressLine2 = true).single().category)
    }

    @Test
    fun addressFallsBackToFormattedWithoutAddressLine2() {
        val venue = client.parseVenues(
            collection(feature("""{"place_id":"1","name":"X","lat":1.0,"lon":2.0,"formatted":"X, 1 Main St"}""")),
            preferAddressLine2 = true
        ).single()
        assertEquals("X, 1 Main St", venue.address)
    }

    @Test
    fun nearbyVenuesKeepTheFullFormattedAddress() {
        val venue = client.parseVenues(
            collection(
                feature(
                    """{"place_id":"1","name":"X","lat":1.0,"lon":2.0,"formatted":"X, 1 Main St, Toronto","address_line2":"Toronto"}"""
                )
            )
        ).single()
        assertEquals("X, 1 Main St, Toronto", venue.address)
    }

    // address at a point

    @Test
    fun addressIsStreetAndCity() {
        val json = collection(
            feature("""{"address_line1":"220 Yonge Street","city":"Toronto","formatted":"220 Yonge Street, Toronto, ON M5B 2H1, Canada"}""")
        )
        assertEquals("220 Yonge Street, Toronto", client.parseAddress(json))
    }

    @Test
    fun addressSkipsCityAlreadyInLine1() {
        val json = collection(feature("""{"address_line1":"Toronto","city":"Toronto"}"""))
        assertEquals("Toronto", client.parseAddress(json))
    }

    @Test
    fun addressFallsBackToFormatted() {
        val json = collection(feature("""{"address_line1":null,"formatted":"Lake Ontario"}"""))
        assertEquals("Lake Ontario", client.parseAddress(json))
    }

    @Test
    fun addressIsNullWithoutResults() {
        assertEquals(null, client.parseAddress(collection()))
        assertEquals(null, client.parseAddress(collection(feature("""{"formatted":""}"""))))
    }

    // IP location

    @Test
    fun ipLocationHasPositionAndCity() {
        val json = """{"ip":"1.2.3.4","city":{"name":"Ottawa"},
            "location":{"latitude":45.42,"longitude":-75.69}}"""
        assertEquals(IpLocation(45.42, -75.69, "Ottawa"), client.parseIpLocation(json))
    }

    @Test
    fun ipLocationWithoutCityHasNullCity() {
        val json = """{"location":{"latitude":45.42,"longitude":-75.69}}"""
        assertEquals(IpLocation(45.42, -75.69, null), client.parseIpLocation(json))
        val nullName = """{"city":{"name":null},"location":{"latitude":45.42,"longitude":-75.69}}"""
        assertEquals(null, client.parseIpLocation(nullName)?.city)
    }

    @Test
    fun ipLocationIsNullWithoutPosition() {
        assertEquals(null, client.parseIpLocation("""{"city":{"name":"Ottawa"}}"""))
        assertEquals(null, client.parseIpLocation("""{"location":{"latitude":45.42}}"""))
    }
}
