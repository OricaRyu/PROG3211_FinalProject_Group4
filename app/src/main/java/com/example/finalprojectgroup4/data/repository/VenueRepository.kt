package com.example.finalprojectgroup4.data.repository

import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.data.remote.GeoapifyClient

/**
 * Single source of venues for the ViewModels: wraps GeoapifyClient.
 * TODO (#36): cache results in SQLite.
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class VenueRepository(private val client: GeoapifyClient = GeoapifyClient()) {

    /** Venues near the point. Throws on network or API errors; the caller decides what to show. */
    suspend fun nearby(latitude: Double, longitude: Double): List<Venue> =
        client.nearbyVenues(latitude, longitude)

    // street address at the point, or null; throws on network or API errors
    suspend fun addressAt(latitude: Double, longitude: Double): String? =
        client.addressAt(latitude, longitude)

    // Venues matching the text, nearest first; limitToArea keeps them within 25 km
    suspend fun search(
        text: String,
        latitude: Double,
        longitude: Double,
        limitToArea: Boolean = true
    ): List<Venue> =
        client.searchVenues(text, latitude, longitude, radiusMeters = if (limitToArea) 25_000 else null)
}
