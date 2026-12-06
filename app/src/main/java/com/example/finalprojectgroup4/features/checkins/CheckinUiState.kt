package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.validation.ValidationResult

/**
 * Everything the New / Edit check-in form needs to draw itself.
 * CheckinViewModel creates it; NewCheckinScreen only reads it.
 *
 * @property isEditing true on the Edit screen, false on New check-in
 * @property isLoading true while the check-in being edited is read from the database
 * @property loadFailed true when reading the check-in hit a database error; the screen offers Retry
 * @property notFound true when the check-in to edit doesn't exist anymore (for example, it was
 *   deleted before or while the form was open)
 * @property isSaving true while the save runs; the Save button is disabled meanwhile
 * @property saveFailed true when the database hit an error while saving; the form stays open to retry
 * @property categoryChosenByUser true once the user taps a category chip (or on Edit), so
 *  picking a venue afterward doesn't replace their choice with the suggested one (#48)
 * @property rating 0 means no star picked yet
 * @property pickedVenue the venue the form is linked to: picked from search on New, or the saved
 *   check-in's venue on Edit. null when the venue was typed by hand.
 * @property venueId the place id saved with the check-in: pickedVenue's id while the typed name
 *   matches it, otherwise null. latitude and longitude follow the same rule (0.0 when not linked).
 * @property venueError the error shown under its field, or null when the field is fine
 *   (same for ratingError and noteError)
 *
 * Kind: data class. Owner: Track B (Ana).
 */
data class CheckinUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val loadFailed: Boolean = false,
    val notFound: Boolean = false,
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,

    // What the user enters
    val venueName: String = "",
    val address: String = "",
    val category: Category = Category.RESTAURANT,
    val categoryChosenByUser: Boolean = false,
    val rating: Int = 0,
    val note: String = "",

    // Filled when a venue is picked from search (#47), not typed by the user
    val pickedVenue: Venue? = null,
    val venueId: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,

    // Inline errors, shown after Save is tapped
    val venueError: ValidationResult.Error? = null,
    val ratingError: ValidationResult.Error? = null,
    val noteError: ValidationResult.Error? = null
)

/**
 * #47: fills the form from a venue picked in the search. Name, address, place id and
 * position all come from the venue; if the venue has no address, what was typed is kept.
 * A result with no name is ignored, so the form is never linked to a venue it can't name.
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
 * A change typed in the Venue field. The check-in stays linked to [CheckinUiState.pickedVenue]
 * only while the name matches it (ignoring spaces at the ends and upper/lower case).
 * Any other name unlinks it, so a typed venue never gets another venue's position, and
 * typing the picked name again links it back (for example, after clearing the field by mistake).
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withVenueName(value: String): CheckinUiState {
    // The picked venue, but only if the typed name still matches it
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
 * The user tapped a category chip. Their choice is kept even if a venue is picked afterward (#48).
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withCategory(value: Category): CheckinUiState =
    copy(category = value, categoryChosenByUser = true)