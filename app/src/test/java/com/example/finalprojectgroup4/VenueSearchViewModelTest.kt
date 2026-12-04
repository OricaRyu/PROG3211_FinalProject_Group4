package com.example.finalprojectgroup4

import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.features.checkins.VenueSearchResult
import com.example.finalprojectgroup4.features.checkins.VenueSearchViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VenueSearchViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    private fun venue(name: String) = Venue("id", name, "", 0.0, 0.0, "")

    @Test
    fun searchStillWorksWhenTheLocationLookupThrows() = runTest(dispatcher) {
        var usedLatitude = Double.NaN
        var usedAreaLimit: Boolean? = null
        val viewModel = VenueSearchViewModel(
            search = { text, lat, _, limit -> usedLatitude = lat; usedAreaLimit = limit; listOf(venue(text)) },
            locate = { throw SecurityException("no permission") }
        )
        val job = launch { viewModel.result.collect {} }
        viewModel.onQueryChange("cafe")
        advanceTimeBy(500)
        runCurrent()

        assertEquals(VenueSearchResult.Found(listOf(venue("cafe"))), viewModel.result.value)
        assertEquals(LocationProvider.FALLBACK.latitude, usedLatitude, 0.0)
        assertEquals(false, usedAreaLimit) // fallback centre: don't hide venues elsewhere
        job.cancel()
    }

    @Test
    fun clearEmptiesTheBoxAndTheResults() = runTest(dispatcher) {
        val viewModel = VenueSearchViewModel(
            search = { text, _, _, _ -> listOf(venue(text)) },
            locate = { throw SecurityException() }
        )
        val job = launch { viewModel.result.collect {} }
        viewModel.onQueryChange("cafe")
        advanceTimeBy(500)
        runCurrent()
        viewModel.clear()
        runCurrent()

        assertEquals("", viewModel.query.value)
        assertEquals(VenueSearchResult.Idle, viewModel.result.value)
        job.cancel()
    }
}
