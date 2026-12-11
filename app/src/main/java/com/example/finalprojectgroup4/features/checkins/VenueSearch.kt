package com.example.finalprojectgroup4.features.checkins

import android.util.Log
import androidx.annotation.StringRes
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.data.remote.venueErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

// What the search box shows under it
sealed interface VenueSearchResult {
    // Nothing typed, or text too short
    data object Idle : VenueSearchResult

    // Waiting to search, or searching
    data object Searching : VenueSearchResult

    // Matches; an empty list means no venues found
    data class Found(val venues: List<Venue>) : VenueSearchResult

    // The search failed, with the message to show
    data class Failed(@StringRes val message: Int) : VenueSearchResult
}

// Pause after the last keystroke before searching
internal const val SEARCH_DEBOUNCE_MS = 400L

// Shortest text that is searched
internal const val SEARCH_MIN_LENGTH = 3

// Logcat tag for failed searches
private const val SEARCH_TAG = "VenueSearch"

// Turns typed text into search results, one search after typing stops.
// A new text cancels the running search; a failed search gives Failed.
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<String>.toVenueSearchResults(
    debounceMs: Long = SEARCH_DEBOUNCE_MS,
    minLength: Int = SEARCH_MIN_LENGTH,
    hasPermission: () -> Boolean = { true },
    search: suspend (String) -> List<Venue>
): Flow<VenueSearchResult> =
    map { it.trim() }
        .distinctUntilChanged()
        .transformLatest { text ->
            if (text.length < minLength) {
                emit(VenueSearchResult.Idle)
                return@transformLatest
            }
            if (!hasPermission()) {
                emit(VenueSearchResult.Failed(R.string.search_venues_needs_location))
                return@transformLatest
            }
            emit(VenueSearchResult.Searching)
            // a new keystroke cancels this wait
            delay(debounceMs)
            try {
                emit(VenueSearchResult.Found(search(text)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) Log.e(SEARCH_TAG, "Venue search failed", e)
                emit(VenueSearchResult.Failed(venueErrorMessage(e)))
            }
        }
