package com.example.finalprojectgroup4.features.checkins

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.repository.CheckinRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Holds the Check-ins list and filters it by the selected category.
 *
 * Kind: class extending AndroidViewModel. Owner: Track A (Sébastien), data from Track B.
 */
class CheckinListViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repository = CheckinRepository.getInstance(application)

    // selected chip, kept if the app is closed in the background; null = All
    private val selectedCategory: StateFlow<Category?> =
        savedStateHandle.getStateFlow(KEY_CATEGORY, null)

    // rebuilt when the check-ins or the chip change
    val uiState: StateFlow<CheckinListUiState> =
        combine(repository.checkins, selectedCategory) { all, category ->
            CheckinListUiState(
                checkins = if (category == null) all else all.filter { it.category == category },
                selectedCategory = category,
                hasAnyCheckins = all.isNotEmpty(),
                isLoading = false
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            // loading, with the saved chip selected
            initialValue = CheckinListUiState(
                selectedCategory = selectedCategory.value,
                isLoading = true
            )
        )

    // filter chip tapped; null = All
    fun selectCategory(category: Category?) {
        savedStateHandle[KEY_CATEGORY] = category
    }

    private companion object {
        const val KEY_CATEGORY = "selectedCategory"
    }
}