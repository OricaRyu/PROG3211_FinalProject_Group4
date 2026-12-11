package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Checkin

/**
 * Everything the Check-ins list shows.
 *
 * Kind: data class. Owner: Track A (Sébastien).
 */
data class CheckinListUiState(
    val checkins: List<Checkin> = emptyList(), // already filtered
    val selectedCategory: Category? = null, // null = All
    val hasAnyCheckins: Boolean = false, // false when the user has none at all
    val isLoading: Boolean = false // until the first list arrives
)
