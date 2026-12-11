package com.example.finalprojectgroup4.validation

import androidx.annotation.StringRes

/**
 * The result of checking one input field: Success, or Error with the message to show.
 *
 * Kind: sealed class. Owner: Track B (Ana).
 */
sealed class ValidationResult {
    data object Success : ValidationResult()
    data class Error(
        @param:StringRes val messageRes: Int,
        val formatArgs: List<Any> = emptyList() // values for the message's placeholders
    ) : ValidationResult()
}