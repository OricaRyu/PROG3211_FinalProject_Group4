package com.example.finalprojectgroup4.data.remote

import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.model.Venue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

// a rough position found from the IP address, with its city if known
data class IpLocation(val latitude: Double, val longitude: Double, val city: String?)

/**
 * Calls the Geoapify API and turns the JSON into Venues.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
// key from secret.properties
class GeoapifyClient(private val apiKey: String = BuildConfig.GEOAPIFY_API_KEY) {

    // restaurants near the point; throws on network, HTTP or JSON errors
    suspend fun nearbyVenues(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int = 1000,
        limit: Int = 10
    ): List<Venue> = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.geoapify.com/v2/places" +
                "?categories=catering.restaurant" +
                "&filter=circle:$longitude,$latitude,$radiusMeters" + // Geoapify wants lon,lat
                "&bias=proximity:$longitude,$latitude" +
                "&limit=$limit" +
                "&apiKey=$apiKey"
        )
        parseVenues(getJson(url))
    }

    // venues matching the text, closest first; null radius = no distance limit
    // throws on network, HTTP or JSON errors
    suspend fun searchVenues(
        text: String,
        latitude: Double,
        longitude: Double,
        radiusMeters: Int? = 25_000,
        limit: Int = 5
    ): List<Venue> = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.geoapify.com/v1/geocode/autocomplete" +
                "?text=${URLEncoder.encode(text, "UTF-8")}" +
                "&type=amenity" +
                (if (radiusMeters != null) "&filter=circle:$longitude,$latitude,$radiusMeters" else "") +
                "&bias=proximity:$longitude,$latitude" +
                // asks for extra, since unnamed results are dropped
                "&limit=${limit * 2}" +
                "&apiKey=$apiKey"
        )
        parseVenues(getJson(url), preferAddressLine2 = true).take(limit)
    }

    // street address at the point, or null; throws on errors
    suspend fun addressAt(latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.geoapify.com/v1/geocode/reverse" +
                "?lat=$latitude&lon=$longitude" +
                "&limit=1" +
                "&apiKey=$apiKey"
        )
        parseAddress(getJson(url))
    }

    // rough position from the internet connection, or null; throws on errors
    suspend fun locationFromIp(): IpLocation? = withContext(Dispatchers.IO) {
        val url = URL("https://api.geoapify.com/v1/ipinfo?apiKey=$apiKey")
        parseIpLocation(getJson(url))
    }

    // downloads the URL; throws on any status other than 200
    private fun getJson(url: URL): String {
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                // keep the HTTP error even if the body can't be read
                val reason = try {
                    connection.errorStream?.bufferedReader()?.use { it.readText() }
                } catch (e: IOException) {
                    null
                }
                error("HTTP $code ${reason.orEmpty().take(120)}")
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    // Geoapify JSON to Venues, skipping results with missing fields
    // preferAddressLine2: address without the venue name (search results)
    internal fun parseVenues(json: String, preferAddressLine2: Boolean = false): List<Venue> {
        val features = JSONObject(json).optJSONArray("features") ?: return emptyList()
        return (0 until features.length()).mapNotNull { i ->
            val props = features.optJSONObject(i)?.optJSONObject("properties") ?: return@mapNotNull null
            val name = props.stringOrEmpty("name")
            val id = props.stringOrEmpty("place_id")
            val lat = props.optDouble("lat")
            val lon = props.optDouble("lon")
            if (name.isBlank() || id.isBlank() || lat.isNaN() || lon.isNaN()) return@mapNotNull null
            Venue(
                placeId = id,
                name = name,
                latitude = lat,
                longitude = lon,
                address = if (preferAddressLine2) {
                    props.stringOrEmpty("address_line2").ifBlank { props.stringOrEmpty("formatted") }
                } else {
                    props.stringOrEmpty("formatted")
                },
                // all categories, comma-separated (nearby results have a list, search results one)
                category = props.optJSONArray("categories")?.let { categories ->
                    (0 until categories.length())
                        .filterNot { categories.isNull(it) }
                        .joinToString(",") { categories.optString(it) }
                } ?: props.stringOrEmpty("category")
            )
        }
    }

    // short address like "220 Yonge Street, Toronto", else the full one
    internal fun parseAddress(json: String): String? {
        val props = JSONObject(json).optJSONArray("features")
            ?.optJSONObject(0)?.optJSONObject("properties") ?: return null
        val line1 = props.stringOrEmpty("address_line1")
        val city = props.stringOrEmpty("city")
        val short = listOf(line1, city).filter { it.isNotBlank() }.distinct().joinToString(", ")
        return short.ifBlank { props.stringOrEmpty("formatted") }.ifBlank { null }
    }

    // position and city from the IP lookup, or null without a position
    internal fun parseIpLocation(json: String): IpLocation? {
        val root = JSONObject(json)
        val location = root.optJSONObject("location") ?: return null
        val lat = location.optDouble("latitude")
        val lon = location.optDouble("longitude")
        if (lat.isNaN() || lon.isNaN()) return null
        val city = root.optJSONObject("city")?.stringOrEmpty("name").orEmpty()
        return IpLocation(lat, lon, city.ifBlank { null })
    }

    // empty for a missing or null value (optString would give "null")
    private fun JSONObject.stringOrEmpty(key: String): String =
        if (isNull(key)) "" else optString(key)
}
