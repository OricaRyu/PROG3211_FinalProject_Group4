package com.example.finalprojectgroup4.features.map

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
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
 * Temporary screen that proves both API keys work: it calls Geoapify and shows the venues
 * it got back, and it shows a Google Map that reports when its tiles load.
 * Remove (or keep behind a debug flag) once the real Map and Home screens use the APIs.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun ApiCheckScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val client = remember { GeoapifyClient() }
    var state by remember { mutableStateOf<GeoapifyState>(GeoapifyState.Idle) }
    var mapLoaded by remember { mutableStateOf(false) }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(TEST_LAT, TEST_LNG), 14f)
    }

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

            Text(stringResource(R.string.api_check_maps), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(
                    if (mapLoaded) R.string.api_check_maps_ok else R.string.api_check_maps_waiting
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            GoogleMap(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                cameraPositionState = cameraState,
                onMapLoaded = { mapLoaded = true }
            )
        }
    }
}
