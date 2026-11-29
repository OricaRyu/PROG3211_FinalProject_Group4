package com.example.finalprojectgroup4.features.auth

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.validation.ValidationResult

/**
 * Everything the Login screen shows: the two fields, an inline error under each,
 * the sign-in error, and whether a sign-in is running.
 *
 * @property emailError set by the validators when Log in is tapped, cleared when the email is edited.
 * @property passwordError same, for the password.
 * @property signInError strings.xml message when Firebase rejected the sign-in (wrong password, offline...).
 * @property isLoading true while Firebase is checking the credentials; the button is disabled meanwhile.
 *
 * Kind: data class. Owner: Track C (Vraj).
 */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: ValidationResult.Error? = null,
    val passwordError: ValidationResult.Error? = null,
    @param:StringRes val signInError: Int? = null,
    val isLoading: Boolean = false
)
