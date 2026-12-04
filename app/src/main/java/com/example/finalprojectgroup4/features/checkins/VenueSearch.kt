package com.example.finalprojectgroup4.features.checkins

import com.example.finalprojectgroup4.data.model.Venue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest

/** What the venue search box shows under it. */
sealed interface VenueSearchResult {
    /** Nothing typed yet, or too short to search. */
    data object Idle : VenueSearchResult

    /** Text changed and a request is pending or running; older results are hidden meanwhile. */
    data object Searching : VenueSearchResult

    /** Matches; an empty list means "no venues found". */
    data class Found(val venues: List<Venue>) : VenueSearchResult

    /** The request failed (network, API key, parsing). */
    data object Failed : VenueSearchResult
}

/** Wait this long after the last keystroke before searching. */
internal const val SEARCH_DEBOUNCE_MS = 400L

/** Shorter text gives too many random matches, so no request is made. */
internal const val SEARCH_MIN_LENGTH = 3

/**
 * Turns what the user types into search results, without a request per keystroke:
 * - a valid new text shows [VenueSearchResult.Searching] at once, so results for the old text
 *   never stay under the new one, then waits [debounceMs]
 * - text shorter than [minLength] gives [VenueSearchResult.Idle] with no request
 * - the same text (after trimming) as the previous one is ignored
 * - a newer request cancels the running one, so an old slow response can never replace the
 *   results of newer text
 *
 * [search] does the request; any exception it throws becomes [VenueSearchResult.Failed].
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun Flow<String>.toVenueSearchResults(
    debounceMs: Long = SEARCH_DEBOUNCE_MS,
    minLength: Int = SEARCH_MIN_LENGTH,
    search: suspend (String) -> List<Venue>
): Flow<VenueSearchResult> =
    map { it.trim() }
        .distinctUntilChanged()
        .transformLatest { text ->
            if (text.length < minLength) {
                emit(VenueSearchResult.Idle)
                return@transformLatest
            }
            emit(VenueSearchResult.Searching)
            // transformLatest cancels this wait when the next keystroke arrives: that is the debounce
            delay(debounceMs)
            try {
                emit(VenueSearchResult.Found(search(text)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emit(VenueSearchResult.Failed)
            }
        }
