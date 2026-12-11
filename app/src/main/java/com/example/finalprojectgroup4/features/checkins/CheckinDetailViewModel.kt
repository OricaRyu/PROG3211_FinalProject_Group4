package com.example.finalprojectgroup4.features.checkins

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import com.example.finalprojectgroup4.navigation.Routes
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Loads one check-in for the Detail screen and deletes it.
 *
 * Kind: class extending AndroidViewModel. Owner: Track A (Sébastien), data from Track B.
 */
class CheckinDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)

    private val checkinId: String = savedStateHandle[Routes.ARG_ID] ?: "" // from the route checkin/{id}

    // true once Delete is confirmed
    private val _isDeleting = MutableStateFlow(false)

    // true once the delete is saved
    private val _isDeleted = MutableStateFlow(false)

    // the screen goes back when this turns true
    val isDeleted: StateFlow<Boolean> = _isDeleted.asStateFlow()

    // last check-in shown, kept on screen while it is being deleted
    private var lastLoaded: Checkin? = null

    val uiState: StateFlow<CheckinDetailUiState> =
        combine(repository.observe(checkinId), _isDeleting) { checkin, isDeleting ->
            val shown = lastLoaded
            when {
                checkin != null && !isDeleting -> {
                    lastLoaded = checkin
                    CheckinDetailUiState.Loaded(checkin)
                }
                isDeleting && shown != null -> CheckinDetailUiState.Loaded(shown)
                else -> CheckinDetailUiState.NotFound
            }
        }
            // kept while the screen is visible, and 5 s after (rotation)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CheckinDetailUiState.Loading
            )

    // deletes this check-in, after the user confirms
    fun delete() {
        if (_isDeleting.value) return // already deleting; ignore repeat taps
        _isDeleting.value = true
        viewModelScope.launch {
            // finishes even if the screen closes; a database error counts as not deleted
            val ok = runCatching {
                withContext(NonCancellable) { repository.delete(checkinId) }
            }.getOrDefault(false)
            if (ok) _isDeleted.value = true // go back
            else _isDeleting.value = false  // stay, so the user can retry
        }
    }
}