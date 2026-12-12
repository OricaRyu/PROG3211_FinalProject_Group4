package com.example.finalprojectgroup4.features.checkins

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import com.example.finalprojectgroup4.navigation.Routes
import com.example.finalprojectgroup4.validation.ValidationResult
import com.example.finalprojectgroup4.validation.Validators
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * State and logic for the New / Edit check-in form.
 *
 * Kind: class extending AndroidViewModel. Owner: Track B (Ana).
 */
class CheckinViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)

    // null on New, the check-in's id on Edit (from the route)
    private val checkinId: String? = savedStateHandle[Routes.ARG_ID]

    // the check-in being edited; fields the form doesn't show are saved unchanged
    private var original: Checkin? = null

    // true when a draft was saved before Android closed the app
    private val hasDraft: Boolean = savedStateHandle[KEY_HAS_DRAFT] ?: false

    private val _uiState = MutableStateFlow(
        restoreDraft(CheckinUiState(isEditing = checkinId != null, isLoading = checkinId != null))
    )
    val uiState: StateFlow<CheckinUiState> = _uiState.asStateFlow()

    private val _isSaved = MutableStateFlow(false)

    // the screen closes when this turns true
    val isSaved: StateFlow<Boolean> = _isSaved.asStateFlow()

    // how a save ended: saved, or the check-in is gone
    private enum class SaveResult { SAVED, GONE }

    init {
        if (checkinId != null) load(checkinId)
    }

    // ---------- Loading (Edit only) ----------

    // reads the check-in to edit and fills the form (a restored draft is kept)
    private fun load(id: String) {
        viewModelScope.launch {
            val result = runCatching { repository.getById(id) }
            result.exceptionOrNull()?.let { e ->
                if (BuildConfig.DEBUG) Log.e(TAG, "Loading check-in failed", e)
                _uiState.update { it.copy(isLoading = false, loadFailed = true) }
                return@launch
            }

            val checkin = result.getOrNull()
            original = checkin
            _uiState.update { state ->
                when {
                    checkin == null -> state.copy(isLoading = false, notFound = true)
                    hasDraft -> state.copy(isLoading = false) // keep the restored draft
                    else -> state.copy(
                        isLoading = false,
                        venueName = checkin.venueName,
                        address = checkin.address.orEmpty(),
                        category = checkin.category,
                        categoryChosenByUser = true,
                        rating = checkin.rating,
                        note = checkin.note.orEmpty(),
                        pickedVenue = checkin.toPickedVenue(),
                        venueId = checkin.venueId,
                        latitude = checkin.latitude,
                        longitude = checkin.longitude
                    )
                }
            }
        }
    }

    // Retry tapped after a load error
    fun retryLoad() {
        val id = checkinId ?: return
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        load(id)
    }

    // ---------- Field changes ----------
    // one function per form field

    fun onVenueNameChange(value: String) =
        change { it.withVenueName(value) }

    fun onAddressChange(value: String) =
        change { it.copy(address = value) }

    fun onCategoryChange(value: Category) =
        change { it.withCategory(value) }

    fun onRatingChange(value: Int) =
        change { it.copy(rating = value, ratingError = null) }

    fun onNoteChange(value: String) =
        change { it.copy(note = value, noteError = Validators.validateNote(value).errorOrNull()) }

    fun onVenueSelected(venue: Venue) =
        change { it.withVenue(venue) }

    // true once the form was filled from the venue it was opened with
    private var startVenueApplied = false

    // fills the form from the venue tapped on Home or Map, once;
    // a restored draft is kept instead
    fun startWithVenue(venue: Venue) {
        if (startVenueApplied || hasDraft) return
        startVenueApplied = true
        onVenueSelected(venue)
    }

    // applies a field change, hides "Couldn't save" and saves the draft
    private fun change(edit: (CheckinUiState) -> CheckinUiState) {
        _uiState.update { edit(it).copy(saveFailed = false) }
        saveDraft(_uiState.value)
    }

    // checks every field; saves only when all of them pass
    fun save() {
        val form = _uiState.value
        // ignore taps while loading, while saving, or after saving
        if (form.isLoading || form.loadFailed || form.notFound || form.isSaving || _isSaved.value) return

        val venueError = Validators.validateVenue(form.venueName).errorOrNull()
        val ratingError = Validators.validateRating(form.rating).errorOrNull()
        val noteError = Validators.validateNote(form.note).errorOrNull()

        if (venueError != null || ratingError != null || noteError != null) {
            _uiState.update {
                it.copy(venueError = venueError, ratingError = ratingError, noteError = noteError)
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            // finishes even if the screen closes; a database error counts as not saved
            val result = runCatching { withContext(NonCancellable) { write(form) } }
                .onFailure { e -> if (BuildConfig.DEBUG) Log.e(TAG, "Saving check-in failed", e) }
                .getOrNull()

            when (result) {
                SaveResult.SAVED -> _isSaved.value = true // close the form
                // deleted while the form was open
                SaveResult.GONE -> _uiState.update { it.copy(isSaving = false, notFound = true) }
                null -> _uiState.update { it.copy(isSaving = false, saveFailed = true) }
            }
        }
    }

    // creates or updates the check-in; empty optional fields become null
    private suspend fun write(form: CheckinUiState): SaveResult {
        val venueName = form.venueName.trim()
        val address = form.address.trim().ifEmpty { null }
        val note = form.note.trim().ifEmpty { null }
        val editing = original

        if (editing == null) {
            repository.create(
                venueName = venueName,
                category = form.category,
                rating = form.rating,
                note = note,
                venueId = form.venueId,
                address = address,
                latitude = form.latitude,
                longitude = form.longitude
            )
            return SaveResult.SAVED
        }

        // false when the check-in is missing, deleted or not the user's
        val changed = repository.update(
            editing.copy(
                venueName = venueName,
                address = address,
                category = form.category,
                rating = form.rating,
                note = note,
                venueId = form.venueId,
                latitude = form.latitude,
                longitude = form.longitude
            )
        )
        return if (changed) SaveResult.SAVED else SaveResult.GONE
    }

    // ---------- Draft (kept if Android closes the app) ----------

    // saves the form fields in the SavedStateHandle
    private fun saveDraft(state: CheckinUiState) {
        savedStateHandle[KEY_HAS_DRAFT] = true
        savedStateHandle[KEY_VENUE] = state.venueName
        savedStateHandle[KEY_ADDRESS] = state.address
        savedStateHandle[KEY_CATEGORY] = state.category.name
        savedStateHandle[KEY_RATING] = state.rating
        savedStateHandle[KEY_NOTE] = state.note
        val picked = state.pickedVenue
        savedStateHandle[KEY_PICKED_ID] = picked?.placeId
        savedStateHandle[KEY_PICKED_NAME] = picked?.name
        savedStateHandle[KEY_PICKED_ADDRESS] = picked?.address
        savedStateHandle[KEY_PICKED_LATITUDE] = picked?.latitude
        savedStateHandle[KEY_PICKED_LONGITUDE] = picked?.longitude
        savedStateHandle[KEY_PICKED_CATEGORY] = picked?.category
        savedStateHandle[KEY_CATEGORY_CHOSEN] = state.categoryChosenByUser
    }

    // fills base from the saved draft, if there is one
    private fun restoreDraft(base: CheckinUiState): CheckinUiState {
        if (!hasDraft) return base
        val note: String = savedStateHandle[KEY_NOTE] ?: ""
        val venueName: String = savedStateHandle[KEY_VENUE] ?: ""
        return base.copy(
            pickedVenue = restorePickedVenue(),
            address = savedStateHandle[KEY_ADDRESS] ?: "",
            category = Category.fromStored(savedStateHandle[KEY_CATEGORY]),
            categoryChosenByUser = savedStateHandle[KEY_CATEGORY_CHOSEN] ?: false,
            rating = savedStateHandle[KEY_RATING] ?: 0,
            note = note,
            noteError = Validators.validateNote(note).errorOrNull()
        ).withVenueName(venueName) // links back to the picked venue if the name matches
    }

    // the picked venue saved in the draft, or null
    private fun restorePickedVenue(): Venue? {
        val id: String = savedStateHandle[KEY_PICKED_ID] ?: return null
        return Venue(
            placeId = id,
            name = savedStateHandle[KEY_PICKED_NAME] ?: "",
            address = savedStateHandle[KEY_PICKED_ADDRESS] ?: "",
            latitude = savedStateHandle[KEY_PICKED_LATITUDE] ?: 0.0,
            longitude = savedStateHandle[KEY_PICKED_LONGITUDE] ?: 0.0,
            category = savedStateHandle[KEY_PICKED_CATEGORY] ?: ""
        )
    }

    // the saved check-in's venue as a picked venue (Edit); null when typed by hand
    private fun Checkin.toPickedVenue(): Venue? {
        val id = venueId ?: return null
        return Venue(
            placeId = id,
            name = venueName,
            address = address.orEmpty(),
            latitude = latitude,
            longitude = longitude,
            category = "" // not stored with the check-in
        )
    }

    // the error, or null on success
    private fun ValidationResult.errorOrNull(): ValidationResult.Error? = this as? ValidationResult.Error

    private companion object {
        const val TAG = "CheckinViewModel"
        const val KEY_HAS_DRAFT = "draft"
        const val KEY_VENUE = "draftVenueName"
        const val KEY_ADDRESS = "draftAddress"
        const val KEY_CATEGORY = "draftCategory"
        const val KEY_RATING = "draftRating"
        const val KEY_NOTE = "draftNote"
        const val KEY_PICKED_ID = "draftPickedId"
        const val KEY_PICKED_NAME = "draftPickedName"
        const val KEY_PICKED_ADDRESS = "draftPickedAddress"
        const val KEY_PICKED_LATITUDE = "draftPickedLatitude"
        const val KEY_PICKED_LONGITUDE = "draftPickedLongitude"
        const val KEY_PICKED_CATEGORY = "draftPickedCategory"
        const val KEY_CATEGORY_CHOSEN = "draftCategoryChosen"
    }
}