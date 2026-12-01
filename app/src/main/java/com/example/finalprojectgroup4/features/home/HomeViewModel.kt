package com.example.finalprojectgroup4.features.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Holds Home's state and survives screen rotation.
 *
 * Latest check-ins come from CheckinRepository, so they are the signed-in user's real ones
 * and update as soon as one is added, edited or deleted.
 *
 * It is an AndroidViewModel because CheckinRepository needs the app's Context to open the database.
 *
 * Kind: class extending AndroidViewModel. Owner: Track A (Sébastien), with Track D.
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)

    val uiState: StateFlow<HomeUiState> =
        // The repository already sorts newest first and leaves out deleted check-ins
        repository.checkins
            .map { checkins ->
                HomeUiState(
                    // TODO (#34, Track D): load from VenueRepository with the user's location
                    nearbyVenues = HomeSampleData.nearbyVenues,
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
                    isLoadingCheckins = false
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                // Loading until the first list arrives, so "No check-ins yet" doesn't flash
                initialValue = HomeUiState(
                    nearbyVenues = HomeSampleData.nearbyVenues,
                    isSynced = true, // nothing known yet; avoids flashing "Not synced" on launch
                    isLoadingCheckins = true
                )
            )

    private companion object {
        /** How many check-ins Home shows; the Check-ins tab has the full list. */
        const val RECENT_LIMIT = 3
    }
}
