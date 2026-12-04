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
}
