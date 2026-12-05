package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.validation.ValidationResult
import com.example.finalprojectgroup4.validation.Validators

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
 * @property rating 0 means no star picked yet
 * @property venueId the Geoapify place id of the venue picked from search, or null when the
 *   venue was typed by hand. latitude and longitude are that venue's position (0.0 when typed).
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
    val rating: Int = 0,
    val note: String = "",

    // Filled when a venue is picked from search (#47), not typed by the user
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
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withVenue(venue: Venue): CheckinUiState = copy(
    venueName = venue.name,
    address = venue.address.ifBlank { address },
    venueId = venue.placeId,
    latitude = venue.latitude,
    longitude = venue.longitude,
    venueError = Validators.validateVenue(venue.name) as? ValidationResult.Error
)

/**
 * A change typed in the Venue field. Editing the name (for example, fixing a typo) keeps the
 * picked venue; emptying the field unlinks it, so a typed venue never gets another one's position.
 *
 * Kind: extension function. Owner: Track B (Ana).
 */
fun CheckinUiState.withVenueName(value: String): CheckinUiState =
    if (value.isBlank()) {
        copy(venueName = value, venueError = null, venueId = null, latitude = 0.0, longitude = 0.0)
    } else {
        copy(venueName = value, venueError = null)
    }