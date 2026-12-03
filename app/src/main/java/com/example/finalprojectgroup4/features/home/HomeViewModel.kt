package com.example.finalprojectgroup4.features.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import com.example.finalprojectgroup4.data.repository.VenueRepository
import kotlinx.coroutines.CancellationException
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
    private val isLoadingVenues = MutableStateFlow(false)

    /** True once venues were requested, so rotating the screen doesn't ask for permission again. */
    var venuesRequested = false
        private set

    /** True when Home should show the permission dialog (nothing loaded yet and not allowed). */
    fun shouldAskForPermission(): Boolean = !venuesRequested && !locationProvider.hasPermission()

    /**
     * Loads venues around the user. Call it once the permission dialog is answered (or skipped
     * because it was already granted). If location is denied or unavailable, the fixed fallback
     * point is used, so Home still shows venues.
     */
    fun loadNearbyVenues() {
        if (venuesRequested) return
        venuesRequested = true
        viewModelScope.launch {
            isLoadingVenues.value = true
            try {
                val point = locationProvider.currentOrFallback()
                nearbyVenues.value = venueRepository.nearby(point.latitude, point.longitude)
                    .map { it.toNearbyItem(point.latitude, point.longitude) }
                    .sortedBy { it.distanceMeters }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // TODO (#39): show a message for no network / API errors instead of an empty list
                nearbyVenues.value = emptyList()
            } finally {
                isLoadingVenues.value = false
            }
        }
    }

    val uiState: StateFlow<HomeUiState> =
        // The repository already sorts newest first and leaves out deleted check-ins
        combine(repository.checkins, nearbyVenues, isLoadingVenues) { checkins, venues, loadingVenues ->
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
                isLoadingVenues = loadingVenues
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            // Loading until the first list arrives, so "No check-ins yet" doesn't flash
            initialValue = HomeUiState(
                isSynced = true, // nothing known yet; avoids flashing "Not synced" on launch
                isLoadingCheckins = true
            )
        )

    private companion object {
        /** How many check-ins Home shows; the Check-ins tab has the full list. */
        const val RECENT_LIMIT = 3
    }
}
