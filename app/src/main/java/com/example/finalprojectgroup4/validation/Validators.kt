package com.example.finalprojectgroup4.validation

import com.example.finalprojectgroup4.R

/**
 * Validation rules for the check-in form and Login. Each function checks one field.
 *
 * Kind: object. Owner: Track B (Ana), with Track C.
 */
object Validators {

    // limits used across the app
    const val MIN_RATING = 1
    const val MAX_RATING = 5
    const val MAX_NOTE_LENGTH = 200

    // venue name can't be empty
    fun validateVenue(venueName: String): ValidationResult =
        if (venueName.isBlank()) ValidationResult.Error(R.string.error_venue_required)
        else ValidationResult.Success

    // rating must be 1 to 5 (0 = none picked)
    fun validateRating(rating: Int): ValidationResult =
        if (rating in MIN_RATING..MAX_RATING) ValidationResult.Success
        else ValidationResult.Error(R.string.error_rating_range, listOf(MIN_RATING, MAX_RATING))

    // note is optional, up to 200 characters
    fun validateNote(note: String?): ValidationResult =
        if ((note?.length ?: 0) <= MAX_NOTE_LENGTH) ValidationResult.Success
        else ValidationResult.Error(R.string.error_note_too_long, listOf(MAX_NOTE_LENGTH))

    // something@something.something, no spaces
    private val EMAIL_REGEX = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""")

    // email can't be empty and must look like an email
    fun validateEmail(email: String): ValidationResult = when {
        email.isBlank() -> ValidationResult.Error(R.string.error_email_required)
        !EMAIL_REGEX.matches(email.trim()) -> ValidationResult.Error(R.string.error_email_invalid)
        else -> ValidationResult.Success
    }

    // password can't be empty (not trimmed)
    fun validatePassword(password: String): ValidationResult =
        if (password.isEmpty()) ValidationResult.Error(R.string.error_password_required)
        else ValidationResult.Success
}
