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
 * Signs in and out with Firebase Auth and knows who is signed in. Shared by the whole app.
 *
 * Kind: class extending AndroidViewModel. Owner: Track C (Vraj).
 */
class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val auth = FirebaseAuth.getInstance()
    private val checkinRepository = CheckinRepository.getInstance(application)
    private val syncManager = SyncManager.getInstance(application)

    private val _uiState = MutableStateFlow(LoginUiState())

    // what the Login screen shows
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _signedIn = MutableStateFlow(auth.currentUser != null)

    // true while a user is signed in
    val signedIn: StateFlow<Boolean> = _signedIn.asStateFlow()

    // called by Firebase on every sign-in and sign-out
    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        applyUser(firebaseAuth.currentUser?.uid)
    }

    init {
        // set the user before any screen reads check-ins
        applyUser(auth.currentUser?.uid)
        auth.addAuthStateListener(authListener)
    }

    // switches the signed-in user for the screens, the check-ins and the sync
    private fun applyUser(uid: String?) {
        _signedIn.value = uid != null
        checkinRepository.setUser(uid ?: CheckinRepository.LOCAL_USER_ID)
        syncManager.setUser(uid) // starts the sync, or stops it after logout
    }

    // email typed: clears the old errors
    fun onEmailChange(email: String) {
        _uiState.update { it.copy(email = email, emailError = null, signInError = null) }
    }

    // password typed: clears the old errors
    fun onPasswordChange(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null, signInError = null) }
    }

    // Log in tapped: checks both fields, then signs in with Firebase
    fun signIn() {
        val state = _uiState.value
        if (state.isLoading) return // already signing in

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
                    // clear the form, password included
                    _uiState.value = LoginUiState()
                    applyUser(auth.currentUser?.uid)
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, signInError = signInErrorMessage(task.exception))
                    }
                }
            }
    }

    // signs out and empties the form
    fun logout() {
        auth.signOut()
        applyUser(null)
        _uiState.value = LoginUiState()
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authListener)
    }
}
