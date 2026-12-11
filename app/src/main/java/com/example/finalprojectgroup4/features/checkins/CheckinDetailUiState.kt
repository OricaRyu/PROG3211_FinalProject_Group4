package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.model.Checkin

/**
 * What the Detail screen can be showing: loading, not found, or the check-in.
 *
 * Kind: sealed interface. Owner: Track A (Sébastien).
 */
sealed interface CheckinDetailUiState {

    // still looking the check-in up
    data object Loading : CheckinDetailUiState

    // no check-in with this id (e.g. it was deleted)
    data object NotFound : CheckinDetailUiState

    // the check-in to show
    data class Loaded(val checkin: Checkin) : CheckinDetailUiState
}
