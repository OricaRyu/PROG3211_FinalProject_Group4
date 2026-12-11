package com.example.finalprojectgroup4.features.home

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.data.model.Category

/**
 * Everything Home needs to draw itself. HomeViewModel creates it; HomeScreen only reads it.
 *
 * Kind: data class. Owner: Track A (Sébastien).
 */
data class HomeUiState(
    val nearbyVenues: List<NearbyVenueItem> = emptyList(),
    val recentCheckins: List<RecentCheckinItem> = emptyList(),
    val isSynced: Boolean = false,
    /** True until the first list of check-ins arrives from the database. */
    val isLoadingCheckins: Boolean = false,
    /** True while nearby venues are being fetched. */
    val isLoadingVenues: Boolean = false,
    /** Message for the last failed venue request (shown with Retry), or null when it worked. */
    @StringRes val venuesErrorMessage: Int? = null,
    // true when location isn't allowed: Home asks for it instead of showing venues
    val needsLocationPermission: Boolean = false,
    // true when Allow location was tapped and location is still not allowed
    val locationStillDenied: Boolean = false,
    // where the venues are measured from; null until known
    val location: HomeLocation? = null
)

/**
 * The location Home's venues are based on, shown at the top of Home.
 *
 * @property name street address such as "220 Yonge Street, Toronto", or null if not found
 * @property isFallback true when it is the fixed fallback point, not the user's real location
 *
 * Kind: data class. Owner: Track D (Daniel).
 */
data class HomeLocation(
    val name: String?,
    val isFallback: Boolean
)

/**
 * One venue in the "Nearby now" section.
 * Built from a Geoapify Venue (see toNearbyItem).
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
 * HomeViewModel builds it from a saved Checkin.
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
