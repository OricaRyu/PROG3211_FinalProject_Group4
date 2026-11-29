package com.example.finalprojectgroup4.features.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.data.remote.GeoapifyClient
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import kotlinx.coroutines.launch

private sealed interface GeoapifyState {
    data object Idle : GeoapifyState
    data object Running : GeoapifyState
    data class Success(val venues: List<Venue>) : GeoapifyState
    data class Failure(val message: String) : GeoapifyState
}

// Fixed test point: downtown Toronto
private const val TEST_LAT = 43.6532
private const val TEST_LNG = -79.3832

/**
 * Temporary screen that proves the Geoapify key works: it calls the Places API and shows the
 * venues it got back. The Google Maps key is checked by the Map tab itself, which renders the map.
 * Remove (or keep behind a debug flag) once the real Map and Home screens use the API.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun ApiCheckScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val client = remember { GeoapifyClient() }
    var state by remember { mutableStateOf<GeoapifyState>(GeoapifyState.Idle) }

    Scaffold(
        modifier = modifier,
        topBar = {
            SpotTopBar(
                title = stringResource(R.string.title_api_check),
                navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                navigationContentDescription = stringResource(R.string.action_back),
                onNavigationClick = onBack
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.api_check_geoapify), style = MaterialTheme.typography.titleMedium)
            Button(
                enabled = state !is GeoapifyState.Running,
                onClick = {
                    state = GeoapifyState.Running
                    scope.launch {
                        state = try {
                            GeoapifyState.Success(client.nearbyVenues(TEST_LAT, TEST_LNG))
                        } catch (e: Exception) {
                            GeoapifyState.Failure(e.message ?: e::class.java.simpleName)
                        }
                    }
                }
            ) { Text(stringResource(R.string.api_check_run)) }
            Text(
                text = when (val s = state) {
                    GeoapifyState.Idle -> ""
                    GeoapifyState.Running -> stringResource(R.string.api_check_running)
                    is GeoapifyState.Success ->
                        stringResource(R.string.api_check_geoapify_ok, s.venues.size) +
                            s.venues.joinToString(separator = "") { "\n• ${it.name}" }
                    is GeoapifyState.Failure -> stringResource(R.string.api_check_failed, s.message)
                },
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
