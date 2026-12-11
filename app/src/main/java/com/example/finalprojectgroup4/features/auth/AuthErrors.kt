package com.example.finalprojectgroup4.features.auth

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

/**
 * Turns a Firebase sign-in error into the message to show on Login.
 *
 * Kind: top-level function. Owner: Track C (Vraj).
 */
@StringRes
fun signInErrorMessage(error: Exception?): Int = when (error) {
    // wrong password and unknown email share one message
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException -> R.string.error_login_wrong_credentials
    is FirebaseNetworkException -> R.string.error_login_network
    is FirebaseTooManyRequestsException -> R.string.error_login_too_many
    else -> R.string.error_login_failed
}
