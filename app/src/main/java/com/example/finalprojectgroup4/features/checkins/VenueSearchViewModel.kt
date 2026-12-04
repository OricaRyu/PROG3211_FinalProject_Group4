package com.example.finalprojectgroup4.features.checkins

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.location.LocationResult
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.data.repository.VenueRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * State for the venue search box in New check-in: the typed text and the results under it.
 * Results are ranked around the user (or the fallback point).
 *
 * The data sources are constructor parameters so tests can pass fakes; the screen uses [factory].
 * The typed text lives in the SavedStateHandle, so it survives the app being killed like the form draft.
 * Kept apart from CheckinViewModel so the form's own logic stays untouched.
 *
 * Kind: class extending ViewModel. Owner: Track D (Daniel).
 */
class VenueSearchViewModel internal constructor(
    search: suspend (text: String, latitude: Double, longitude: Double, limitToArea: Boolean) -> List<Venue>,
    locate: suspend () -> LocationResult,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val locationCache = SearchLocationCache(locate)

    // Set by Retry / the Search key: the next search looks the location up again
    private var refreshLocation = false

    private val request = MutableStateFlow(VenueSearchRequest(savedStateHandle[KEY_QUERY] ?: ""))

    /** What is typed in the search box. */
    val query: StateFlow<String> = request
        .map { it.text }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val result: StateFlow<VenueSearchResult> = request
        .toVenueSearchResults { text ->
            val location = locationCache.current(refresh = refreshLocation)
            refreshLocation = false
            // A fallback centre is only a guess: rank by it, but don't hide venues elsewhere
            search(text, location.point.latitude, location.point.longitude, !location.isFallback)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, VenueSearchResult.Idle)

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
        request.update { it.copy(text = value, immediate = false) }
    }

    /** Searches the current text again now: Retry after a failure, or the keyboard's Search key. */
    fun searchNow() {
        refreshLocation = true
        request.update { it.copy(attempt = it.attempt + 1, immediate = true) }
    }

    /** Empties the box, for example after a venue was picked. */
    fun clear() {
        savedStateHandle[KEY_QUERY] = ""
        request.update { it.copy(text = "", immediate = false) }
    }

    companion object {
        private const val KEY_QUERY = "venueSearchQuery"

        fun factory(application: Application): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val repository = VenueRepository()
                val locationProvider = LocationProvider(application)
                VenueSearchViewModel(
                    search = { text, lat, lon, limitToArea -> repository.search(text, lat, lon, limitToArea) },
                    locate = locationProvider::currentOrFallback,
                    savedStateHandle = createSavedStateHandle()
                )
            }
        }
    }
}
