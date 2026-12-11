package com.example.finalprojectgroup4.features.home

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.data.location.LocationProvider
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
 * Holds Home's state and survives screen rotation.
 *
 * Latest check-ins come from CheckinRepository, so they are the signed-in user's real ones
 * and update as soon as one is added, edited or deleted.
 * Nearby venues come from VenueRepository (Geoapify), around the user's location or the fallback point.
 * Without location permission no venues are loaded and Home asks for permission instead.
 *
 * It is an AndroidViewModel because the repositories and LocationProvider need the app's Context.
 *
 * Kind: class extending AndroidViewModel. Owner: Track A (Sébastien), with Track D.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)
    private val venueRepository = VenueRepository()
    private val locationProvider = LocationProvider(application)

    private val nearbyVenues = MutableStateFlow<List<NearbyVenueItem>>(emptyList())

    // Starts true so "No venues found" doesn't flash before the first load (or during the permission dialog)
    private val isLoadingVenues = MutableStateFlow(true)
    private val venuesErrorMessage = MutableStateFlow<Int?>(null)
    private val needsLocationPermission = MutableStateFlow(false)
    private val locationStillDenied = MutableStateFlow(false)
    private val location = MutableStateFlow<HomeLocation?>(null)

    private var loadJob: Job? = null

    /** True once venues were loaded around the user's real location. */
    private var loadedRealLocation = false

    /** True once the permission dialog was launched, so a rotation doesn't launch it again. */
    private var permissionRequested = false

    // true while the first permission dialog is open
    private var waitingForFirstAnswer = false

    /** True when Home should show the permission dialog. */
    fun shouldAskForPermission(): Boolean = !permissionRequested && !locationProvider.hasPermission()

    /** Call right before launching the dialog. */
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

    /**
     * Loads venues around the user. Without location permission it loads nothing and Home asks
     * for permission instead. If location is off or there is no fix, the fallback point is used.
     *
     * Safe to call often (permission result, screen resume, Retry button):
     * - without permission: clears the venues and shows the permission message
     * - does nothing while a load is running, or after a load around the real location
     * - runs again if only the fallback point was available, or after a failure
     */
    fun loadNearbyVenues() {
        // nothing until the first dialog is answered, so the message doesn't show behind it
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
            location.value = HomeLocation(name = null, isFallback = result.isFallback)
            try {
                nearbyVenues.value = venueRepository.nearby(point.latitude, point.longitude)
                    .map { it.toNearbyItem(point.latitude, point.longitude) }
                    .sortedBy { it.distanceMeters }
                // fallback point (location off, no fix): the next resume or Retry tries again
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

    // street address of the point; null if the lookup fails, so the venues still show
    private suspend fun addressAt(latitude: Double, longitude: Double): String? =
        try {
            venueRepository.addressAt(latitude, longitude)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) Log.e(TAG, "Finding the address failed", e)
            null
        }

    /** Home came back to the foreground: pick up a permission granted in Settings, or retry a failure. */
    fun onResume() {
        if (permissionRequested || locationProvider.hasPermission()) loadNearbyVenues()
    }

    private val baseUiState =
        // The repository already sorts newest first and leaves out deleted check-ins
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
                        note = checkin.note.orEmpty(), // note is optional in the model
                        createdAt = checkin.createdAt
                    )
                },
                // Synced only when every check-in has reached Firestore, so Home never says
                // "Synced" while Detail says "Not synced" for one of them.
                // TODO (#45, Track C): also reflect pushes in progress and network state
                isSynced = checkins.all { it.synced },
                isLoadingCheckins = false,
                isLoadingVenues = loadingVenues,
                venuesErrorMessage = error,
                needsLocationPermission = needsPermission
            )
        }

    // combine takes at most 5 flows, so the still-denied flag and location are added here
    val uiState: StateFlow<HomeUiState> =
        combine(baseUiState, locationStillDenied, location) { state, stillDenied, place ->
            state.copy(locationStillDenied = stillDenied, location = place)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            // Loading until the first list arrives, so "No check-ins yet" doesn't flash
            initialValue = HomeUiState(
                isSynced = true, // nothing known yet; avoids flashing "Not synced" on launch
                isLoadingCheckins = true,
                isLoadingVenues = true
            )
        )

    private companion object {
        /** How many check-ins Home shows; the Check-ins tab has the full list. */
        const val RECENT_LIMIT = 3
        const val TAG = "HomeViewModel"
    }
}
