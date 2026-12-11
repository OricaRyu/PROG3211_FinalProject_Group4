package com.example.finalprojectgroup4.features.map

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.data.location.GeoPoint
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.model.Category

/**
 * One pin on the map: a saved check-in or a nearby venue.
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class MapPin(
    val id: String, // check-in id, or Geoapify place_id
    val name: String,
    val category: Category,
    val latitude: Double,
    val longitude: Double,
    val isCheckin: Boolean // check-in (filled pin) or venue (faded pin)
)

/**
 * Everything the Map screen shows.
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class MapUiState(
    val pins: List<MapPin> = emptyList(), // after the category filter
    val selectedCategory: Category? = null, // null = All
    val selectedPin: MapPin? = null, // tapped pin, shown in a card
    val center: GeoPoint = LocationProvider.FALLBACK, // where the map starts
    val cameraTarget: GeoPoint? = null, // new location to move to; null once moved
    val isLoadingVenues: Boolean = false,
    @StringRes val venuesErrorMessage: Int? = null, // shown with Retry
    val needsLocationPermission: Boolean = false, // location not allowed: ask for it
    val locationStillDenied: Boolean = false // Allow location tapped, still not allowed
)
