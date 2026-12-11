package com.example.finalprojectgroup4.features.map

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.data.location.GeoPoint
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.model.Category

/**
 * One pin on the map: a saved check-in or a nearby Geoapify venue.
 *
 * @property id check-in id, or Geoapify place_id for a venue
 * @property isCheckin true for the user's check-ins (filled pin), false for venues (faded pin)
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class MapPin(
    val id: String,
    val name: String,
    val category: Category,
    val latitude: Double,
    val longitude: Double,
    val isCheckin: Boolean
)

/**
 * Everything the Map screen draws.
 *
 * @property pins pins left after the category filter
 * @property selectedCategory the chosen chip, or null for "All"
 * @property selectedPin the tapped pin shown in the preview card, or null
 * @property center where the map starts: the user's location or the fallback point
 * @property cameraTarget a newly loaded location the camera should move to, or null once it has
 * @property isLoadingVenues true while venue pins are loading
 * @property venuesErrorMessage message for a failed venue load (shown with Retry), or null
 * @property needsLocationPermission true when location isn't allowed: no venue pins, ask instead
 * @property locationStillDenied true when Allow location was tapped and location is still not allowed
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class MapUiState(
    val pins: List<MapPin> = emptyList(),
    val selectedCategory: Category? = null,
    val selectedPin: MapPin? = null,
    val center: GeoPoint = LocationProvider.FALLBACK,
    val cameraTarget: GeoPoint? = null,
    val isLoadingVenues: Boolean = false,
    @StringRes val venuesErrorMessage: Int? = null,
    val needsLocationPermission: Boolean = false,
    val locationStillDenied: Boolean = false
)
