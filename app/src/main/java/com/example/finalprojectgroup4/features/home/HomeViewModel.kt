package com.example.finalprojectgroup4.features.home

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.model.Venue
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
import kotlinx.coroutines.launch

/**
 * Holds Home's state: the latest check-ins and the venues near the user.
 *
 * Kind: class extending AndroidViewModel. Owner: Track A (Sébastien), with Track D.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)
    private val venueRepository = VenueRepository()
    private val locationProvider = LocationProvider(application)

    private val nearbyVenues = MutableStateFlow<List<NearbyVenueItem>>(emptyList())

    // true at first, so "No venues found" doesn't flash
    private val isLoadingVenues = MutableStateFlow(true)
    private val venuesErrorMessage = MutableStateFlow<Int?>(null)
    private val needsLocationPermission = MutableStateFlow(false)
    private val locationStillDenied = MutableStateFlow(false)
    private val location = MutableStateFlow<HomeLocation?>(null)

    private var loadJob: Job? = null

    // the venues shown, with every field (Check in fills the form from them)
    private var loadedVenues: List<Venue> = emptyList()

    // a shown venue by its id, or null
    fun venue(id: String): Venue? = loadedVenues.firstOrNull { it.placeId == id }

    // venues loaded around the real location
    private var loadedRealLocation = false

    // permission dialog already shown
    private var permissionRequested = false

    // true while the first permission dialog is open
    private var waitingForFirstAnswer = false

    // true when Home should show the permission dialog
    fun shouldAskForPermission(): Boolean = !permissionRequested && !locationProvider.hasPermission()

    // called right before the dialog opens
    fun markPermissionRequested() {
        permissionRequested = true
        waitingForFirstAnswer = true
    }

    // result of the first permission dialog
    fun onFirstPermissionResult() {
        waitingForFirstAnswer = false
        loadNearbyVenues()
    }

    // result of the dialog opened by the Allow location button
    fun onAllowLocationResult() {
        locationStillDenied.value = !locationProvider.hasPermission()
        loadNearbyVenues()
    }

    // loads venues around the user, or around the fallback point if location is off;
    // without permission, shows the permission message instead
    fun loadNearbyVenues() {
        // wait for the first dialog's answer
        if (waitingForFirstAnswer) return
        if (!locationProvider.hasPermission()) {
            loadJob?.cancel()
            loadedRealLocation = false
            nearbyVenues.value = emptyList()
            venuesErrorMessage.value = null
            isLoadingVenues.value = false
            needsLocationPermission.value = true
            location.value = null
            return
        }
        needsLocationPermission.value = false
        locationStillDenied.value = false
        if (loadJob?.isActive == true || loadedRealLocation) return

        loadJob = viewModelScope.launch {
            isLoadingVenues.value = true
            venuesErrorMessage.value = null
            val result = locationProvider.currentOrFallback()
            val point = result.point
            // an IP fallback already knows its city
            location.value = HomeLocation(name = result.city, isFallback = result.isFallback)
            try {
                loadedVenues = venueRepository.nearby(point.latitude, point.longitude)
                nearbyVenues.value = loadedVenues
                    .map { it.toNearbyItem(point.latitude, point.longitude) }
                    .sortedBy { it.distanceMeters }
                // with the fallback point, try again on the next resume
                loadedRealLocation = !result.isFallback
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(TAG, "Loading nearby venues failed", e)
                nearbyVenues.value = emptyList()
                venuesErrorMessage.value = venueErrorMessage(e)
            }
            isLoadingVenues.value = false
            if (!result.isFallback) {
                location.value = HomeLocation(addressAt(point.latitude, point.longitude), isFallback = false)
            }
        }
    }

    // street address of the point, or null if the lookup fails
    private suspend fun addressAt(latitude: Double, longitude: Double): String? =
        try {
            venueRepository.addressAt(latitude, longitude)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Finding the address failed", e)
            null
        }

    // Home is back on screen: picks up a permission granted in Settings
    fun onResume() {
        if (permissionRequested || locationProvider.hasPermission()) loadNearbyVenues()
    }

    // check-ins and venues combined into the screen state
    private val baseUiState =
        combine(
            repository.checkins, nearbyVenues, isLoadingVenues, venuesErrorMessage, needsLocationPermission
        ) { checkins, venues, loadingVenues, error, needsPermission ->
            HomeUiState(
                nearbyVenues = venues,
                recentCheckins = checkins.take(RECENT_LIMIT).map { checkin ->
                    RecentCheckinItem(
                        id = checkin.id,
                        venueName = checkin.venueName,
                        category = checkin.category,
                        note = checkin.note.orEmpty(),
                        createdAt = checkin.createdAt
                    )
                },
                // synced only when every check-in reached Firestore
                isSynced = checkins.all { it.synced },
                isLoadingCheckins = false,
                isLoadingVenues = loadingVenues,
                venuesErrorMessage = error,
                needsLocationPermission = needsPermission
            )
        }

    // adds the last two values (combine takes at most 5)
    val uiState: StateFlow<HomeUiState> =
        combine(baseUiState, locationStillDenied, location) { state, stillDenied, place ->
            state.copy(locationStillDenied = stillDenied, location = place)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            // loading until the first list arrives
            initialValue = HomeUiState(
                isSynced = true, // nothing known yet
                isLoadingCheckins = true,
                isLoadingVenues = true
            )
        )

    private companion object {
        // how many check-ins Home shows
        const val RECENT_LIMIT = 3
        const val TAG = "HomeViewModel"
    }
}
