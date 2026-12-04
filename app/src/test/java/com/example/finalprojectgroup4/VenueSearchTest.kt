package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.checkins.VenueSearchRequest
import com.example.finalprojectgroup4.features.checkins.VenueSearchResult
import com.example.finalprojectgroup4.features.checkins.toVenueSearchResults
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VenueSearchTest {

    private fun venue(name: String) = Venue("id-$name", name, "", 0.0, 0.0, "")

    @Test
    fun oneRequestAfterTypingStops() = runTest {
        val queries = mutableListOf<String>()
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(debounceMs = 400, minLength = 3) { queries += it; listOf(venue(it)) }
                .collect { results += it }
        }
        runCurrent()

        // Keystrokes 100 ms apart: each restarts the wait
        for (text in listOf("pi", "piz", "pizz", "pizza")) {
            typed.emit(VenueSearchRequest(text))
            advanceTimeBy(100)
        }
        assertEquals(emptyList<String>(), queries) // nothing sent while typing

        advanceTimeBy(400)
        runCurrent()
        assertEquals(listOf("pizza"), queries)
        assertEquals(VenueSearchResult.Found(listOf(venue("pizza"))), results.last())
        job.cancel()
    }

    @Test
    fun textShorterThanMinimumNeverCallsTheApi() = runTest {
        var calls = 0
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(400, 3) { calls++; emptyList() }.collect { results += it }
        }
        runCurrent()
        typed.emit(VenueSearchRequest("pi"))
        advanceTimeBy(1000)
        assertEquals(0, calls)
        assertEquals(listOf<VenueSearchResult>(VenueSearchResult.Idle), results)
        job.cancel()
    }

    @Test
    fun slowOldResponseNeverReplacesNewerResults() = runTest {
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(400, 3) { text ->
                if (text == "pizza") delay(5_000) // slow request
                listOf(venue(text))
            }.collect { results += it }
        }
        runCurrent()
        typed.emit(VenueSearchRequest("pizza"))
        advanceTimeBy(500) // request for "pizza" is now running
        typed.emit(VenueSearchRequest("sushi"))
        advanceTimeBy(500)
        advanceTimeBy(10_000)
        runCurrent()
        assertEquals(VenueSearchResult.Found(listOf(venue("sushi"))), results.last())
        assertEquals(false, results.contains(VenueSearchResult.Found(listOf(venue("pizza")))))
        job.cancel()
    }

    @Test
    fun failedRequestBecomesFailedAndLaterSearchesStillWork() = runTest {
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(400, 3) { text ->
                if (text == "bad") error("HTTP 500") else listOf(venue(text))
            }.collect { results += it }
        }
        runCurrent()
        typed.emit(VenueSearchRequest("bad"))
        advanceTimeBy(500)
        assertEquals(VenueSearchResult.Failed, results.last())
        typed.emit(VenueSearchRequest("good"))
        advanceTimeBy(500)
        assertEquals(VenueSearchResult.Found(listOf(venue("good"))), results.last())
        job.cancel()
    }

    @Test
    fun sameTextCanBeRetriedAfterAFailure() = runTest {
        var online = false
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(400, 3) { text ->
                if (!online) error("offline") else listOf(venue(text))
            }.collect { results += it }
        }
        runCurrent()
        typed.emit(VenueSearchRequest("pizza"))
        advanceTimeBy(500)
        assertEquals(VenueSearchResult.Failed, results.last())

        online = true
        typed.emit(VenueSearchRequest("pizza ")) // same text after trimming: ignored
        advanceTimeBy(500)
        assertEquals(VenueSearchResult.Failed, results.last())

        typed.emit(VenueSearchRequest("pizza", attempt = 1, immediate = true)) // Retry
        runCurrent() // no typing pause for an explicit retry
        assertEquals(VenueSearchResult.Found(listOf(venue("pizza"))), results.last())
        job.cancel()
    }

    @Test
    fun oldResultsAreHiddenAsSoonAsTheTextChanges() = runTest {
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(400, 3) { listOf(venue(it)) }.collect { results += it }
        }
        runCurrent()
        typed.emit(VenueSearchRequest("pizza"))
        advanceTimeBy(500)
        assertEquals(VenueSearchResult.Found(listOf(venue("pizza"))), results.last())

        typed.emit(VenueSearchRequest("sushi"))
        runCurrent() // well inside the 400 ms pause
        assertEquals(VenueSearchResult.Searching, results.last())
        job.cancel()
    }

    @Test
    fun typingASpaceAfterTheSearchKeyDoesNotSearchAgain() = runTest {
        var calls = 0
        val typed = MutableSharedFlow<VenueSearchRequest>()
        val results = mutableListOf<VenueSearchResult>()
        val job = launch {
            typed.toVenueSearchResults(400, 3) { calls++; listOf(venue(it)) }.collect { results += it }
        }
        runCurrent()
        typed.emit(VenueSearchRequest("cafe", attempt = 1, immediate = true)) // Search key
        runCurrent()
        typed.emit(VenueSearchRequest("cafe ", attempt = 1, immediate = false)) // trailing space
        advanceTimeBy(1000)
        assertEquals(1, calls)
        assertEquals(VenueSearchResult.Found(listOf(venue("cafe"))), results.last())
        job.cancel()
    }
}
