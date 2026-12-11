package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.validation.ValidationResult

/**
 * Everything the New / Edit check-in form shows.
 *
 * Kind: data class. Owner: Track B (Ana).
 */
data class CheckinUiState(
    val isEditing: Boolean = false, // Edit screen, not New
    val isLoading: Boolean = false, // reading the check-in to edit
    val loadFailed: Boolean = false, // reading failed; Retry shown
    val notFound: Boolean = false, // check-in to edit no longer exists
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false, // saving failed; form stays open

    // what the user enters
    val venueName: String = "",
    val address: String = "",
    val category: Category = Category.RESTAURANT,
    val categoryChosenByUser: Boolean = false, // a picked venue won't change the category
    val rating: Int = 0, // 0 = no star yet
    val note: String = "",

    // venue picked from search; venueId and position only while the name still matches
    val pickedVenue: Venue? = null,
    val venueId: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,

    // errors under each field, shown after Save
    val venueError: ValidationResult.Error? = null,
    val ratingError: ValidationResult.Error? = null,
    val noteError: ValidationResult.Error? = null
)

/**
 * Fills the form from a venue picked in the search. A venue without a name is ignored.
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withVenue(venue: Venue): CheckinUiState =
    if (venue.name.isBlank()) {
        this
    } else {
        copy(
            venueName = venue.name,
            address = venue.address.ifBlank { address },
            category = if (categoryChosenByUser || venue.category.isBlank()) category
            else Category.suggestedFor(venue.category),
            pickedVenue = venue,
            venueId = venue.placeId,
            latitude = venue.latitude,
            longitude = venue.longitude,
            venueError = null
        )
    }

/**
 * Venue name typed. Stays linked to the picked venue only while the name matches it.
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withVenueName(value: String): CheckinUiState {
    // same name, ignoring case and spaces at the ends
    val linked = pickedVenue?.takeIf { value.trim().equals(it.name.trim(), ignoreCase = true) }
    return copy(
        venueName = value,
        venueError = null,
        venueId = linked?.placeId,
        latitude = linked?.latitude ?: 0.0,
        longitude = linked?.longitude ?: 0.0
    )
}


/**
 * Category chip tapped. The choice is kept even if a venue is picked afterward.
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withCategory(value: Category): CheckinUiState =
    copy(category = value, categoryChosenByUser = true)