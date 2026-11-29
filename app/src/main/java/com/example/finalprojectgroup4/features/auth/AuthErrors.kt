package com.example.finalprojectgroup4.features.auth

import androidx.annotation.StringRes
import com.example.finalprojectgroup4.R
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

/**
 * Turns the exception Firebase Auth gave back into the strings.xml message to show on Login.
 *
 * Wrong password and unknown email get the same message on purpose, so the screen never
 * reveals which emails have an account.
 *
 * Kind: top-level function. Owner: Track C (Vraj).
 */
@StringRes
fun signInErrorMessage(error: Exception?): Int = when (error) {
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException -> R.string.error_login_wrong_credentials
    is FirebaseNetworkException -> R.string.error_login_network
    is FirebaseTooManyRequestsException -> R.string.error_login_too_many
    else -> R.string.error_login_failed
}
