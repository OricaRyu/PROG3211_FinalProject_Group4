package com.example.finalprojectgroup4.features.home

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.data.model.Category

/**
 * Everything Home shows.
 *
 * Kind: data class. Owner: Track A (Sébastien).
 */
data class HomeUiState(
    val nearbyVenues: List<NearbyVenueItem> = emptyList(),
    val recentCheckins: List<RecentCheckinItem> = emptyList(),
    val isSynced: Boolean = false, // every check-in reached Firestore
    val isLoadingCheckins: Boolean = false, // until the first list arrives
    val isLoadingVenues: Boolean = false,
    @StringRes val venuesErrorMessage: Int? = null, // shown with Retry; null when it worked
    // location not allowed: ask for it instead of showing venues
    val needsLocationPermission: Boolean = false,
    // Allow location tapped, still not allowed
    val locationStillDenied: Boolean = false,
    // where the venues are measured from; null until known
    val location: HomeLocation? = null
)

/**
 * The location Home's venues are based on, shown at the top of Home.
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class HomeLocation(
    val name: String?, // street address, or the city of an IP fallback; null if not found
    val isFallback: Boolean // a fallback point, not the real location
)

/**
 * One venue in the "Nearby now" section.
 *
 * Kind: data class. Owner: Track A (Sébastien).
 */
data class NearbyVenueItem(
    val id: String,
    val name: String,
    val category: Category,
    val distanceMeters: Int
)

/**
 * One check-in in the "Latest check-ins" section.
 *
 * Kind: data class. Owner: Track A (Sébastien).
 */
data class RecentCheckinItem(
    val id: String,
    val venueName: String,
    val category: Category,
    val note: String,
    val createdAt: Long // epoch millis
)
