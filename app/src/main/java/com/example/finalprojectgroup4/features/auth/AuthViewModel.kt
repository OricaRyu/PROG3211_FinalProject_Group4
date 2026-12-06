package com.example.finalprojectgroup4.features.auth

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import com.example.finalprojectgroup4.data.sync.SyncManager
import com.example.finalprojectgroup4.validation.ValidationResult
import com.example.finalprojectgroup4.validation.Validators
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Login state and Firebase Auth: sign in, sign out, and whether someone is signed in.
 *
 * One instance is shared by the whole app (AppNavigation creates it at the top), so Splash,
 * Login and Home's logout button all see the same signed-in state. Users are created by hand
 * in the Firebase console; there is no sign-up.
 *
 * Firebase keeps the session on the device, so [signedIn] is already true on the next launch
 * and Splash can skip Login.
 *
 * Kind: class extending AndroidViewModel. Owner: Track C (Vraj).
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = FirebaseAuth.getInstance()
    private val checkinRepository = CheckinRepository.getInstance(application)
    private val syncManager = SyncManager.getInstance(application)

    private val _uiState = MutableStateFlow(LoginUiState())

    /** What the Login screen shows. */
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _signedIn = MutableStateFlow(auth.currentUser != null)

    /** True while a user is signed in. Splash and Login navigate by it. */
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    // Firebase calls this on every sign-in, sign-out and token problem (for example the account
    // being disabled in the console), and once right after it is registered.
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        applyUser(firebaseAuth.currentUser?.uid)
    }

    init {
        // Set the repository's user before any screen reads check-ins, not only when
        // the listener fires a moment later
        applyUser(auth.currentUser?.uid)
        auth.addAuthStateListener(authListener)
    }

    /**
     * Single place where "who is signed in" changes: updates [signedIn] and tells the check-in
     * repository whose rows to read and write (#28). After sign-out it goes back to the
     * placeholder id, which owns no rows, so one user's check-ins never show for another.
     */
    private fun applyUser(uid: String?) {
        _signedIn.value = uid != null
        checkinRepository.setUser(uid ?: CheckinRepository.LOCAL_USER_ID)
        syncManager.setUser(uid) // starts the Firestore sync (#40 to #44), or stops it after logout
    }

    /** Typing in the email field. Clears the old errors, which no longer describe the text. */
    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null, signInError = null) }
    }

    /** Typing in the password field. Clears the old errors. */
    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null, signInError = null) }
    }

    /**
     * Log in was tapped. Checks both fields first and shows each error under its field;
     * only valid input is sent to Firebase.
     */
    fun signIn() {
        val state = _uiState.value
        if (state.isLoading) return // a second tap while Firebase is still answering

        val emailError = Validators.validateEmail(state.email) as? ValidationResult.Error
        val passwordError = Validators.validatePassword(state.password) as? ValidationResult.Error
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, signInError = null) }
        auth.signInWithEmailAndPassword(state.email.trim(), state.password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    // Clear the form so the password is not kept in memory or shown after a later logout
                    _uiState.value = LoginUiState()
                    applyUser(auth.currentUser?.uid)
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, signInError = signInErrorMessage(task.exception))
                    }
                }
            }
    }

    /**
     * Signs out and empties the form. [signedIn] flips to false right away (not when Firebase's
     * listener fires a moment later), so Login is never shown while still counted as signed in.
     */
    fun logout() {
        auth.signOut()
        applyUser(null)
        _uiState.value = LoginUiState()
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
    }
}
