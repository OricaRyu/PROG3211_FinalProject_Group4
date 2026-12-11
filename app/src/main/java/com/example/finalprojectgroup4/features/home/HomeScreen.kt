package com.example.finalprojectgroup4.features.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.location.LocationProvider
import com.example.finalprojectgroup4.ui.components.CheckinCard
import com.example.finalprojectgroup4.ui.components.GeoapifyAttribution
import com.example.finalprojectgroup4.ui.components.LocationPermissionMessage
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.components.SyncStatusChip
import com.example.finalprojectgroup4.ui.components.VenuesError
import com.example.finalprojectgroup4.ui.components.colors
import com.example.finalprojectgroup4.ui.components.labelRes
import com.example.finalprojectgroup4.ui.preview.ThemePreviews
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.example.finalprojectgroup4.ui.theme.Spacing

/**
 * Mandatory Home: nearby venues, latest check-ins and the FAB.
 *
 * This part gets the ViewModel and reads its state; HomeContent below only draws it.
 * Splitting them lets the preview show Home without a ViewModel.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun HomeScreen(
    onAddCheckin: () -> Unit,
    onVenueCheckIn: (venueId: String) -> Unit,
    onCheckinClick: (checkinId: String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = viewModel()
) {
    // Redraws Home whenever the ViewModel publishes a new HomeUiState.
    // Stops collecting while the app is in the background.
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Whatever the user answers, load venues: if denied, the ViewModel shows the permission message
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.loadNearbyVenues() }

    LaunchedEffect(Unit) {
        if (viewModel.shouldAskForPermission()) {
            viewModel.markPermissionRequested()
            permissionLauncher.launch(LocationProvider.PERMISSIONS)
        } else {
            viewModel.loadNearbyVenues()
        }
    }

    // dialog opened by the Allow location button
    val allowLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.onAllowLocationResult() }

    // Coming back from Settings after granting permission, or after a failed load, reloads venues
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onResume() }

    HomeContent(
        uiState = uiState,
        onRetryVenues = viewModel::loadNearbyVenues,
        onAllowLocation = { allowLocationLauncher.launch(LocationProvider.PERMISSIONS) },
        onAddCheckin = onAddCheckin,
        onVenueCheckIn = onVenueCheckIn,
        onCheckinClick = onCheckinClick,
        onLogout = onLogout,
        modifier = modifier
    )
}

/**
 * Draws Home from a HomeUiState. No ViewModel, no data loading: just layout.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun HomeContent(
    uiState: HomeUiState,
    onRetryVenues: () -> Unit,
    onAllowLocation: () -> Unit,
    onAddCheckin: () -> Unit,
    onVenueCheckIn: (venueId: String) -> Unit,
    onCheckinClick: (checkinId: String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            SpotTopBar(
                title = stringResource(R.string.title_home),
                actions = {
                    SyncStatusChip(
                        synced = uiState.isSynced,
                        modifier = Modifier.padding(end = 4.dp),
                        onTopBar = true
                    )
                    IconButton(onClick = onLogout) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(R.string.action_logout)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            // Solid brand colour so the main action stands out (default is a pale container)
            FloatingActionButton(
                onClick = onAddCheckin,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_new_checkin))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            // Extra bottom padding so the FAB never covers the last card
            contentPadding = PaddingValues(
                start = Spacing.ScreenPadding,
                end = Spacing.ScreenPadding,
                top = Spacing.SmallGap,
                bottom = Spacing.FabClearance
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.ItemGap)
        ) {
            // --- Nearby now ---
            item { SectionHeader(text = stringResource(R.string.home_nearby_now)) }

            if (uiState.needsLocationPermission) {
                item {
                    LocationPermissionMessage(
                        onAllowLocation = onAllowLocation,
                        stillDenied = uiState.locationStillDenied
                    )
                }
            } else if (uiState.isLoadingVenues) {
                item { EmptyMessage(text = stringResource(R.string.home_loading_nearby)) }
            } else if (uiState.venuesErrorMessage != null) {
                item { VenuesError(message = uiState.venuesErrorMessage, onRetry = onRetryVenues) }
            } else if (uiState.nearbyVenues.isEmpty()) {
                item { EmptyMessage(text = stringResource(R.string.home_no_nearby)) }
            }
            items(uiState.nearbyVenues, key = { "venue-${it.id}" }) { venue ->
                NearbyVenueCard(venue = venue, onCheckIn = { onVenueCheckIn(venue.id) })
            }

            if (uiState.nearbyVenues.isNotEmpty()) {
                item { GeoapifyAttribution() }
            }

            // --- Latest check-ins ---
            item {
                SectionHeader(
                    text = stringResource(R.string.home_latest_checkins),
                    modifier = Modifier.padding(top = Spacing.SmallGap)
                )
            }

            // Nothing while loading, so "No check-ins yet" doesn't flash before the list arrives
            if (uiState.recentCheckins.isEmpty() && !uiState.isLoadingCheckins) {
                item { EmptyMessage(text = stringResource(R.string.home_no_checkins)) }
            }
            items(uiState.recentCheckins, key = { "checkin-${it.id}" }) { checkin ->
                CheckinCard(
                    venueName = checkin.venueName,
                    category = checkin.category,
                    note = checkin.note,
                    createdAt = checkin.createdAt,
                    onClick = { onCheckinClick(checkin.id) }
                )
            }
        }
    }
}

/** Section title such as "Nearby now". */
@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

/** Shown in place of a section's cards when it has nothing to show. */
@Composable
private fun EmptyMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** One nearby venue: thumbnail, name, "Restaurant · 120 m" and a Check in button. */
@Composable
private fun NearbyVenueCard(
    venue: NearbyVenueItem,
    onCheckIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val categoryColors = venue.category.colors()

    OutlinedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Thumbnail in the venue's category colour until venues have photos
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(categoryColors.container, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Place,
                    contentDescription = null, // decorative
                    tint = categoryColors.content
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = venue.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        R.string.format_subtitle,
                        stringResource(venue.category.labelRes()),
                        distanceText(venue.distanceMeters)
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onCheckIn) {
                Text(stringResource(R.string.action_check_in))
            }
        }
    }
}

/** "120 m" under 1 km, otherwise "1.2 km". */
@Composable
private fun distanceText(meters: Int): String =
    if (meters < 1000) stringResource(R.string.distance_meters, meters)
    else stringResource(R.string.distance_km, meters / 1000f)

@ThemePreviews
@Composable
private fun HomeContentPreview() {
    FinalProjectGroup4Theme {
        HomeContent(
            uiState = HomeUiState(
                nearbyVenues = HomeSampleData.nearbyVenues,
                recentCheckins = HomeSampleData.recentCheckins,
                isSynced = true
            ),
            onRetryVenues = {},
            onAllowLocation = {},
            onAddCheckin = {},
            onVenueCheckIn = {},
            onCheckinClick = {},
            onLogout = {}
        )
    }
}

@ThemePreviews
@Composable
private fun HomeContentEmptyPreview() {
    FinalProjectGroup4Theme {
        HomeContent(
            uiState = HomeUiState(),
            onRetryVenues = {},
            onAllowLocation = {},
            onAddCheckin = {},
            onVenueCheckIn = {},
            onCheckinClick = {},
            onLogout = {}
        )
    }
}

@ThemePreviews
@Composable
private fun HomeContentNoLocationPreview() {
    FinalProjectGroup4Theme {
        HomeContent(
            uiState = HomeUiState(
                recentCheckins = HomeSampleData.recentCheckins,
                isSynced = true,
                needsLocationPermission = true
            ),
            onRetryVenues = {},
            onAllowLocation = {},
            onAddCheckin = {},
            onVenueCheckIn = {},
            onCheckinClick = {},
            onLogout = {}
        )
    }
}
