package com.example.finalprojectgroup4.features.map

import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finalprojectgroup4.BuildConfig
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.location.GeoPoint
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.ui.components.CategoryChips
import com.example.finalprojectgroup4.ui.components.GeoapifyAttribution
import com.example.finalprojectgroup4.ui.components.LocationPermissionMessage
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.components.VenuesError
import com.example.finalprojectgroup4.ui.components.labelRes
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.example.finalprojectgroup4.ui.theme.Spacing
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.delay

private const val DEFAULT_ZOOM = 14f
private const val MAP_LOAD_TIMEOUT_MS = 8_000L
private const val TAG = "MapScreen"

// Venue pins are faded so check-ins stand out
private const val VENUE_PIN_ALPHA = 0.5f

/**
 * Google Map with the user's check-ins (filled pins) and nearby venues (faded pins).
 * Gets the ViewModel and reads its state; MapContent below only draws it.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun MapScreen(
    onCheckinClick: (checkinId: String) -> Unit,
    onVenueCheckIn: (venueId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // load venues whatever the user answers; still denied shows the message again
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.onAllowLocationResult() }

    // Coming back after a failed load, or after location was allowed, reloads venues
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    MapContent(
        uiState = uiState,
        onSelectCategory = viewModel::selectCategory,
        onSelectPin = viewModel::selectPin,
        onClearSelection = viewModel::clearSelection,
        onRetryVenues = viewModel::loadVenues,
        onAllowLocation = { permissionLauncher.launch(LocationProvider.PERMISSIONS) },
        onCameraMoved = viewModel::onCameraMoved,
        onCheckinClick = onCheckinClick,
        onVenueCheckIn = onVenueCheckIn,
        modifier = modifier
    )
}

/**
 * Draws the Map from a MapUiState: chips, map with pins, preview card and attribution.
 * If the map has not loaded after a few seconds (missing key, no network), a message says so.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun MapContent(
    uiState: MapUiState,
    onSelectCategory: (Category?) -> Unit,
    onSelectPin: (MapPin) -> Unit,
    onClearSelection: () -> Unit,
    onRetryVenues: () -> Unit,
    onAllowLocation: () -> Unit,
    onCameraMoved: () -> Unit,
    onCheckinClick: (String) -> Unit,
    onVenueCheckIn: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var mapLoaded by remember { mutableStateOf(false) }
    var loadTimedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(MAP_LOAD_TIMEOUT_MS)
        loadTimedOut = true
        // Developer hint stays in Logcat; the banner below is written for users
        if (BuildConfig.DEBUG && !mapLoaded) {
            Log.w(TAG, "Map not loaded after ${MAP_LOAD_TIMEOUT_MS / 1000} s: check the connection and MAPS_API_KEY in secret.properties")
        }
    }

    val cameraState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(uiState.center.toLatLng(), DEFAULT_ZOOM)
    }
    // move only to a newly loaded location; returning to the Map keeps pan and zoom
    LaunchedEffect(uiState.cameraTarget) {
        val target = uiState.cameraTarget ?: return@LaunchedEffect
        cameraState.position = CameraPosition.fromLatLngZoom(target.toLatLng(), DEFAULT_ZOOM)
        onCameraMoved()
    }

    Scaffold(
        modifier = modifier,
        topBar = { SpotTopBar(title = stringResource(R.string.title_map)) }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            CategoryChips(
                selected = uiState.selectedCategory,
                onSelect = onSelectCategory,
                modifier = Modifier.padding(vertical = Spacing.SmallGap),
                contentPadding = PaddingValues(horizontal = Spacing.ScreenPadding)
            )
            if (uiState.isLoadingVenues) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            if (uiState.needsLocationPermission) {
                LocationPermissionMessage(
                    onAllowLocation = onAllowLocation,
                    stillDenied = uiState.locationStillDenied,
                    modifier = Modifier.padding(horizontal = Spacing.ScreenPadding, vertical = Spacing.SmallGap)
                )
            }
            uiState.venuesErrorMessage?.let { message ->
                VenuesError(
                    message = message,
                    onRetry = onRetryVenues,
                    modifier = Modifier.padding(horizontal = Spacing.ScreenPadding)
                )
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraState,
                    onMapClick = { onClearSelection() },
                    onMapLoaded = { mapLoaded = true }
                ) {
                    uiState.pins.forEach { pin ->
                        // keeps each marker tied to its pin when the list changes
                        key(pin.id) {
                            Marker(
                                state = rememberUpdatedMarkerState(LatLng(pin.latitude, pin.longitude)),
                                contentDescription = pin.name,
                                icon = BitmapDescriptorFactory.defaultMarker(pin.category.pinHue()),
                                alpha = if (pin.isCheckin) 1f else VENUE_PIN_ALPHA,
                                // check-ins drawn above venues
                                zIndex = if (pin.isCheckin) 1f else 0f,
                                onClick = {
                                    onSelectPin(pin)
                                    false
                                }
                            )
                        }
                    }
                }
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
            }

            uiState.selectedPin?.let { pin ->
                PinPreviewCard(
                    pin = pin,
                    onDetails = { onCheckinClick(pin.id) },
                    onCheckIn = { onVenueCheckIn(pin.id) },
                    modifier = Modifier.padding(Spacing.ScreenPadding)
                )
            }
            if (uiState.pins.any { !it.isCheckin }) {
                GeoapifyAttribution(
                    modifier = Modifier.padding(horizontal = Spacing.ScreenPadding, vertical = 4.dp)
                )
            }
        }
    }
}

/** The tapped pin: name, category and Details (check-in) or Check in (venue). */
@Composable
private fun PinPreviewCard(
    pin: MapPin,
    onDetails: () -> Unit,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(Spacing.ScreenPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.ItemGap)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = pin.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.format_subtitle,
                        stringResource(if (pin.isCheckin) R.string.map_pin_checkin else R.string.map_pin_venue),
                        stringResource(pin.category.labelRes())
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (pin.isCheckin) {
                Button(onClick = onDetails) { Text(stringResource(R.string.action_details)) }
            } else {
                Button(onClick = onCheckIn) { Text(stringResource(R.string.action_check_in)) }
            }
        }
    }
}

// Pin colour for each category
private fun Category.pinHue(): Float = when (this) {
    Category.RESTAURANT -> BitmapDescriptorFactory.HUE_ORANGE
    Category.EVENT -> BitmapDescriptorFactory.HUE_VIOLET
    Category.OTHER -> BitmapDescriptorFactory.HUE_AZURE
}

private fun GeoPoint.toLatLng() = LatLng(latitude, longitude)

private val previewPins = listOf(
    MapPin("1", "Pizzeria Libretto", Category.RESTAURANT, 43.65, -79.38, isCheckin = true),
    MapPin("2", "Massey Hall", Category.EVENT, 43.654, -79.379, isCheckin = false)
)

@Preview(showBackground = true)
@Composable
private fun MapContentPreview() {
    FinalProjectGroup4Theme {
        MapContent(
            uiState = MapUiState(pins = previewPins, selectedPin = previewPins[1]),
            onSelectCategory = {}, onSelectPin = {}, onClearSelection = {}, onRetryVenues = {}, onAllowLocation = {},
            onCameraMoved = {}, onCheckinClick = {}, onVenueCheckIn = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MapContentErrorPreview() {
    FinalProjectGroup4Theme {
        MapContent(
            uiState = MapUiState(venuesErrorMessage = R.string.error_venues_no_network),
            onSelectCategory = {}, onSelectPin = {}, onClearSelection = {}, onRetryVenues = {}, onAllowLocation = {},
            onCameraMoved = {}, onCheckinClick = {}, onVenueCheckIn = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MapContentNoLocationPreview() {
    FinalProjectGroup4Theme {
        MapContent(
            uiState = MapUiState(pins = previewPins.filter { it.isCheckin }, needsLocationPermission = true),
            onSelectCategory = {}, onSelectPin = {}, onClearSelection = {}, onRetryVenues = {}, onAllowLocation = {},
            onCameraMoved = {}, onCheckinClick = {}, onVenueCheckIn = {}
        )
    }
}
