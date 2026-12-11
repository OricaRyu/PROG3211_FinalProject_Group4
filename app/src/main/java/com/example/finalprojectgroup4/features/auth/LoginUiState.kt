package com.example.finalprojectgroup4.features.auth

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.validation.ValidationResult

/**
 * Everything the Login screen shows.
 *
 * Kind: data class. Owner: Track C (Vraj).
 */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: ValidationResult.Error? = null, // shown under the field
    val passwordError: ValidationResult.Error? = null,
    @param:StringRes val signInError: Int? = null, // Firebase refused the sign-in
    val isLoading: Boolean = false // signing in; button disabled
)
