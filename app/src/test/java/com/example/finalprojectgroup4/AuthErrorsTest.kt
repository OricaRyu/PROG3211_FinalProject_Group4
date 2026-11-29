package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.features.auth.signInErrorMessage
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for the mapping from Firebase sign-in exceptions to Login error messages.
 * They run on the computer, no emulator needed.
 *
 * Kind: unit test class. Owner: Track C (Vraj).
 */
class AuthErrorsTest {

    @Test
    fun wrongPasswordAndUnknownEmailShowTheSameMessage() {
        val wrongPassword = FirebaseAuthInvalidCredentialsException("ERROR_WRONG_PASSWORD", "bad")
        val unknownUser = FirebaseAuthInvalidUserException("ERROR_USER_NOT_FOUND", "no user")
        assertEquals(R.string.error_login_wrong_credentials, signInErrorMessage(wrongPassword))
        assertEquals(R.string.error_login_wrong_credentials, signInErrorMessage(unknownUser))
    }

    @Test
    fun networkProblemShowsNetworkMessage() {
        assertEquals(R.string.error_login_network, signInErrorMessage(FirebaseNetworkException("offline")))
    }

    @Test
    fun tooManyRequestsShowsWaitMessage() {
        assertEquals(R.string.error_login_too_many, signInErrorMessage(FirebaseTooManyRequestsException("slow down")))
    }

    @Test
    fun anythingElseShowsGenericMessage() {
        assertEquals(R.string.error_login_failed, signInErrorMessage(RuntimeException("boom")))
        assertEquals(R.string.error_login_failed, signInErrorMessage(null))
    }
}
