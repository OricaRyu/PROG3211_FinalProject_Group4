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
 * State for the venue search box: the typed text and the results, nearest to the user first.
 *
 * Kind: class extending AndroidViewModel. Owner: Track D (Daniel).
 */
class VenueSearchViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = VenueRepository()
    private val locationProvider = LocationProvider(application)

    private val _query = MutableStateFlow("")

    // what is typed in the search box
    val query: StateFlow<String> = _query

    val result: StateFlow<VenueSearchResult> = _query
        .toVenueSearchResults { text ->
            val location = currentLocation()
            // with the fallback point, don't limit the distance
            repository.search(text, location.point.latitude, location.point.longitude, !location.isFallback)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, VenueSearchResult.Idle)

    // text typed
    fun onQueryChange(value: String) {
        _query.value = value
    }

    // empties the box
    fun clear() {
        _query.value = ""
    }

    // the user's position, or the fallback
    private suspend fun currentLocation(): LocationResult =
        try {
            locationProvider.currentOrFallback()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LocationResult(LocationProvider.FALLBACK, isFallback = true)
        }
}
