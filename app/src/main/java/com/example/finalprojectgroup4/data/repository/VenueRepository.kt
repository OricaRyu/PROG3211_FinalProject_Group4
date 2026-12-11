package com.example.finalprojectgroup4.data.repository

import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.data.remote.GeoapifyClient

/**
 * Where the ViewModels get venues from (Geoapify).
 *
 * Kind: class. Owner: Track D (Daniel).
 */
class VenueRepository(private val client: GeoapifyClient = GeoapifyClient()) {

    // venues near the point; throws on network or API errors
    suspend fun nearby(latitude: Double, longitude: Double): List<Venue> =
        client.nearbyVenues(latitude, longitude)

    // street address at the point, or null; throws on network or API errors
    suspend fun addressAt(latitude: Double, longitude: Double): String? =
        client.addressAt(latitude, longitude)

    // venues matching the text, nearest first; limitToArea keeps them within 25 km
    suspend fun search(
        text: String,
        latitude: Double,
        longitude: Double,
        limitToArea: Boolean = true
    ): List<Venue> =
        client.searchVenues(text, latitude, longitude, radiusMeters = if (limitToArea) 25_000 else null)
}
