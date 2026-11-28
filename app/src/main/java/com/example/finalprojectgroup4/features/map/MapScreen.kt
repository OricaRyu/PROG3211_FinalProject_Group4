package com.example.finalprojectgroup4.features.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.rememberCameraPositionState

// Fixed starting point for now: downtown Toronto. Later centred on the user's location.
private val DEFAULT_CENTER = LatLng(43.6532, -79.3832)
private const val DEFAULT_ZOOM = 14f

/**
 * Google Map with check-in and nearby venue pins.
 * Skeleton for now: shows the map centred on a fixed point. Track D adds the pins.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun MapScreen(
    onOpenApiCheck: () -> Unit,
    onCheckinClick: (String) -> Unit, // Used once pins open their check-in
    modifier: Modifier = Modifier
) {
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
                cameraPositionState = cameraState
            )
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
