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

/**
 * Calls the Geoapify Places REST API and parses the JSON into [Venue] objects.
 * The key comes from BuildConfig (secret.properties), never from source code.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class GeoapifyClient(private val apiKey: String = BuildConfig.GEOAPIFY_API_KEY) {

    /**
     * Restaurants within [radiusMeters] of the given point.
     * Throws an Exception on network, HTTP (401 = bad key) or parsing errors.
     */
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

     // Venues matching [text] (Geoapify autocomplete), closest to the point first; [radiusMeters] limits
     // the distance, null only biases the ranking. Throws on network, HTTP or parsing errors.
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
                // Ask for extra: parseVenues drops unnamed features, then we cut back to [limit]
                "&limit=${limit * 2}" +
                "&apiKey=$apiKey"
        )
        parseVenues(getJson(url), preferAddressLine2 = true).take(limit)
    }

    // Street address at the point (Geoapify reverse geocoding), or null if none. Throws like the others.
    suspend fun addressAt(latitude: Double, longitude: Double): String? = withContext(Dispatchers.IO) {
        val url = URL(
            "https://api.geoapify.com/v1/geocode/reverse" +
                "?lat=$latitude&lon=$longitude" +
                "&limit=1" +
                "&apiKey=$apiKey"
        )
        parseAddress(getJson(url))
    }

    // GET the URL and return the body; throws on any HTTP status other than 200.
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
            // not handled: a Wi-Fi sign-in page returns HTML with 200, which fails as bad JSON
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    // Maps Geoapify JSON to Venues, skipping features with missing fields.
    // preferAddressLine2: use the address without the venue name (search); else the full "formatted" one.
    internal fun parseVenues(json: String, preferAddressLine2: Boolean = false): List<Venue> {
        val features = JSONObject(json).optJSONArray("features") ?: return emptyList()
        return (0 until features.length()).mapNotNull { i ->
            // optJSONObject returns null for a null / non-object entry instead of throwing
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
                // Places results have a "categories" list; autocomplete (search) results have one
                // "category" instead. Keep all of them, comma-separated ("catering,catering.restaurant"),
                // so Category.suggestedFor can find the relevant one wherever it is (#48)
                category = props.optJSONArray("categories")?.let { categories ->
                    (0 until categories.length())
                        .filterNot { categories.isNull(it) }
                        .joinToString(",") { categories.optString(it) }
                } ?: props.stringOrEmpty("category")
            )
        }
    }

    // "220 Yonge Street, Toronto" from the first result; the full address if those parts are missing
    internal fun parseAddress(json: String): String? {
        val props = JSONObject(json).optJSONArray("features")
            ?.optJSONObject(0)?.optJSONObject("properties") ?: return null
        val line1 = props.stringOrEmpty("address_line1")
        val city = props.stringOrEmpty("city")
        val short = listOf(line1, city).filter { it.isNotBlank() }.distinct().joinToString(", ")
        return short.ifBlank { props.stringOrEmpty("formatted") }.ifBlank { null }
    }

    // On Android, optString returns the text "null" for a JSON null, so check isNull first
    private fun JSONObject.stringOrEmpty(key: String): String =
        if (isNull(key)) "" else optString(key)
}
