package com.example.finalprojectgroup4.features.map

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay

// Fixed starting point for now: downtown Toronto. Later centred on the user's location.
private val DEFAULT_CENTER = LatLng(43.6532, -79.3832)
private const val DEFAULT_ZOOM = 14f
private const val MAP_LOAD_TIMEOUT_MS = 8_000L

/**
 * Google Map with check-in and nearby venue pins.
 * Skeleton for now: shows the map centred on a fixed point. Track D adds the pins.
 * If the map has not loaded after a few seconds (missing key, no network), a message says so.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun MapScreen(
    onOpenApiCheck: () -> Unit,
    onCheckinClick: (String) -> Unit, // Used once pins open their check-in
    modifier: Modifier = Modifier
) {
    var mapLoaded by remember { mutableStateOf(false) }
    var loadTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(MAP_LOAD_TIMEOUT_MS)
        loadTimedOut = true
        // Developer hint stays in Logcat; the banner below is written for users
        if (!mapLoaded) {
            Log.w("MapScreen", "Map not loaded after ${MAP_LOAD_TIMEOUT_MS / 1000} s: check the connection and MAPS_API_KEY in secret.properties")
        }
    }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_CENTER, DEFAULT_ZOOM)
    }

    Scaffold(
        modifier = modifier,
        topBar = { SpotTopBar(title = stringResource(R.string.title_map)) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraState,
                onMapLoaded = { mapLoaded = true }
            )
            if (loadTimedOut && !mapLoaded) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        // TalkBack reads the banner out when it appears
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Text(
                        text = stringResource(R.string.map_not_loaded),
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            // Temporary debug entry to the Geoapify test screen
            OutlinedButton(
                onClick = onOpenApiCheck,
                modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)
            ) {
                Text(stringResource(R.string.action_open_api_check))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MapScreenPreview() {
    FinalProjectGroup4Theme { MapScreen(onOpenApiCheck = {}, onCheckinClick = {}) }
}
