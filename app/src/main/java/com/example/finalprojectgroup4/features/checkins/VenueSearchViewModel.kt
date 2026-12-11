package com.example.finalprojectgroup4.features.checkins

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.location.LocationResult
import com.example.finalprojectgroup4.data.repository.VenueRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * State for the venue search box in New check-in: the typed text and the results under it.
 * Results are ranked around the user (or the fallback point when location is off).
 * Without location permission it doesn't search and asks for permission instead.
 * Kept apart from CheckinViewModel so the form's own logic stays untouched.
 *
 * Kind: class extending AndroidViewModel. Owner: Track D (Daniel).
 */
class VenueSearchViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VenueRepository()
    private val locationProvider = LocationProvider(application)

    private val _query = MutableStateFlow("")

    /** What is typed in the search box. */
    val query: StateFlow<String> = _query

    val result: StateFlow<VenueSearchResult> = _query
        .toVenueSearchResults(hasPermission = locationProvider::hasPermission) { text ->
            val location = currentLocation()
            // A fallback centre is only a guess: rank by it, but don't hide venues elsewhere
            repository.search(text, location.point.latitude, location.point.longitude, !location.isFallback)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, VenueSearchResult.Idle)

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /** Empties the box, for example after a venue was picked. */
    fun clear() {
        _query.value = ""
    }

    /** The user's position; a failed lookup gives the fallback instead of failing the search. */
    private suspend fun currentLocation(): LocationResult =
        try {
            locationProvider.currentOrFallback()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LocationResult(LocationProvider.FALLBACK, isFallback = true)
        }
}
