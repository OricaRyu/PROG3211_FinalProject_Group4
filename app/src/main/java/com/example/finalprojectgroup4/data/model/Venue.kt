package com.example.finalprojectgroup4.data.model

/**
 * A place returned by the Geoapify API.
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class Venue(
    val placeId: String,
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val category: String // Geoapify categories, comma-separated
)
