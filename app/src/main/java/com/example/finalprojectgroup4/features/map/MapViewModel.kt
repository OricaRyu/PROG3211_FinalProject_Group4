package com.example.finalprojectgroup4.features.map

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.remote.venueErrorMessage
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import com.example.finalprojectgroup4.data.repository.VenueRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Pins, selected pin and category filter for the map.
 * Check-in pins come from CheckinRepository; venue pins from Geoapify around the user's
 * location, or the fallback point. The Map doesn't ask for location permission: Home does.
 *
 * Kind: class extending AndroidViewModel. Owner: Track D (Daniel).
 */
class MapViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)
    private val venueRepository = VenueRepository()
    private val locationProvider = LocationProvider(application)

    private val venues = MutableStateFlow<List<MapPin>>(emptyList())
    // centre, camera target, loading and error; pins and selection are added in uiState
    private val loadState = MutableStateFlow(MapUiState())
    private val selectedCategory = MutableStateFlow<Category?>(null)
    private val selectedPinId = MutableStateFlow<String?>(null)

    private var loadJob: Job? = null

    // true when the last load used the fallback point
    private var loadedFromFallback = false

    init {
        loadVenues()
    }

    /** Loads venues around the user. Also used by the Retry button. */
    fun loadVenues() {
        if (loadJob?.isActive == true) return
        loadJob = viewModelScope.launch {
            loadState.update { it.copy(isLoadingVenues = true, venuesErrorMessage = null) }
            try {
                val result = locationProvider.currentOrFallback()
                loadedFromFallback = result.isFallback
                // camera moves only to a new point, so a reload at the same place keeps pan and zoom
                loadState.update {
                    it.copy(
                        center = result.point,
                        cameraTarget = if (result.point != it.center) result.point else it.cameraTarget
                    )
                }
                venues.value = venuePins(venueRepository.nearby(result.point.latitude, result.point.longitude))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Loading map venues failed", e)
                venues.value = emptyList()
                loadState.update { it.copy(venuesErrorMessage = venueErrorMessage(e)) }
            } finally {
                loadState.update { it.copy(isLoadingVenues = false) }
            }
        }
    }

    /** Map came back to the foreground: reload after a failed load, or if the last load used the fallback but location is now allowed. */
    fun onResume() {
        val failed = loadState.value.venuesErrorMessage != null
        if (failed || (loadedFromFallback && locationProvider.hasPermission())) loadVenues()
    }

    /** Called once the camera has moved to cameraTarget. */
    fun onCameraMoved() {
        loadState.update { it.copy(cameraTarget = null) }
    }

    /** Called when a filter chip is tapped. null selects "All". */
    fun selectCategory(category: Category?) {
        selectedCategory.value = category
    }

    /** Called when a pin is tapped. */
    fun selectPin(pin: MapPin) {
        selectedPinId.value = pin.id
    }

    /** Called when the map itself is tapped. */
    fun clearSelection() {
        selectedPinId.value = null
    }

    // all pins before the filter
    private val allPins = combine(repository.checkins, venues) { checkins, venuePins ->
        checkinPins(checkins) + venuePins
    }

    val uiState: StateFlow<MapUiState> =
        combine(allPins, selectedCategory, selectedPinId, loadState) { pins, category, pinId, load ->
            val shown = filterPins(pins, category)
            load.copy(
                pins = shown,
                selectedCategory = category,
                // a pin hidden by the filter closes its card
                selectedPin = shown.firstOrNull { it.id == pinId }
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MapUiState()
        )

    private companion object {
        const val TAG = "MapViewModel"
    }
}
