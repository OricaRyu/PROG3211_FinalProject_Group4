package com.example.finalprojectgroup4.data.remote

import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.model.Venue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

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
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            val code = connection.responseCode
            if (code != HttpURLConnection.HTTP_OK) {
                val reason = connection.errorStream?.bufferedReader()?.use { it.readText() }
                error("HTTP $code ${reason.orEmpty().take(120)}")
            }
            parseVenues(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    // Map Venue objects from Geoapify responses in JSON format
    // Skip responses with missing fields
    internal fun parseVenues(json: String): List<Venue> {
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
                address = props.stringOrEmpty("formatted"),
                category = props.optJSONArray("categories")?.let { categories ->
                    if (categories.isNull(0)) "" else categories.optString(0)
                }.orEmpty()
            )
        }
    }

    // On Android, optString returns the text "null" for a JSON null, so check isNull first
    private fun JSONObject.stringOrEmpty(key: String): String =
        if (isNull(key)) "" else optString(key)
}
