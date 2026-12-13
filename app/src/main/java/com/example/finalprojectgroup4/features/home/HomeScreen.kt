package com.example.finalprojectgroup4.features.home

import android.content.res.Configuration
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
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
import com.example.finalprojectgroup4.ui.components.ScrollToNewest
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.components.SyncStatusChip
import com.example.finalprojectgroup4.ui.components.VenuesError
import com.example.finalprojectgroup4.ui.components.colors
import com.example.finalprojectgroup4.ui.components.labelRes
import com.example.finalprojectgroup4.ui.preview.ThemePreviews
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.example.finalprojectgroup4.ui.theme.Spacing

// below this height or above this font size Home uses one list, even in portrait
private const val MIN_SPLIT_HEIGHT_DP = 600
private const val MAX_SPLIT_FONT_SCALE = 1.3f

/**
 * Home screen: nearby venues, latest check-ins and the + button.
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
    // paused while the app is in the background
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // first permission dialog; loads venues whatever the answer
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { viewModel.onFirstPermissionResult() }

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

    // reloads venues when Home comes back on screen (e.g. from Settings)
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
 * Draws Home from a HomeUiState.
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
            // solid brand colour
            FloatingActionButton(
                onClick = onAddCheckin,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_new_checkin))
            }
        }
    ) { innerPadding ->
        // two lists split 2 : 1 in portrait with enough room; otherwise one list
        val configuration = LocalConfiguration.current
        val useSplit = configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
            configuration.screenHeightDp >= MIN_SPLIT_HEIGHT_DP &&
            configuration.fontScale <= MAX_SPLIT_FONT_SCALE
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Spacing.ScreenPadding)
        ) {
            // --- Location the venues are based on ---
            if (!uiState.needsLocationPermission) {
                LocationBar(
                    location = uiState.location,
                    isLoading = uiState.isLoadingVenues,
                    onRetry = onRetryVenues,
                    modifier = Modifier.padding(top = Spacing.SmallGap)
                )
            }

            if (useSplit) {
                // --- Nearby now: 2/3 of the space left ---
                SectionHeader(
                    text = stringResource(R.string.home_nearby_now),
                    modifier = Modifier.padding(vertical = Spacing.SmallGap)
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(2f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.ItemGap)
                ) {
                    venueItems(this, uiState, onAllowLocation, onRetryVenues, onVenueCheckIn)
                }

                // --- Latest check-ins: 1/3 of the space left ---
                SectionHeader(
                    text = stringResource(R.string.home_latest_checkins),
                    modifier = Modifier.padding(vertical = Spacing.SmallGap)
                )
                // no check-ins: only the message, and Nearby now takes the rest of the space
                if (uiState.recentCheckins.isEmpty() && !uiState.isLoadingCheckins) {
                    Box(modifier = Modifier.padding(bottom = Spacing.FabClearance)) {
                        EmptyMessage(text = stringResource(R.string.home_no_checkins))
                    }
                } else {
                    // a new check-in at the top scrolls the list up to it
                    val latestListState = rememberLazyListState()
                    ScrollToNewest(latestListState, firstItemId = uiState.recentCheckins.firstOrNull()?.id)
                    LazyColumn(
                        state = latestListState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        // room for the + button
                        contentPadding = PaddingValues(bottom = Spacing.FabClearance),
                        verticalArrangement = Arrangement.spacedBy(Spacing.ItemGap)
                    ) {
                        checkinItems(this, uiState, onCheckinClick)
                    }
                }
            } else {
                // landscape, short screen or large font: one list with both sections
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(top = Spacing.SmallGap, bottom = Spacing.FabClearance),
                    verticalArrangement = Arrangement.spacedBy(Spacing.ItemGap)
                ) {
                    item { SectionHeader(text = stringResource(R.string.home_nearby_now)) }
                    venueItems(this, uiState, onAllowLocation, onRetryVenues, onVenueCheckIn)
                    item {
                        SectionHeader(
                            text = stringResource(R.string.home_latest_checkins),
                            modifier = Modifier.padding(top = Spacing.SmallGap)
                        )
                    }
                    if (uiState.recentCheckins.isEmpty() && !uiState.isLoadingCheckins) {
                        item { EmptyMessage(text = stringResource(R.string.home_no_checkins)) }
                    }
                    checkinItems(this, uiState, onCheckinClick)
                }
            }
        }
    }
}

// Nearby venue cards, or the permission, loading, error or empty message
private fun venueItems(
    list: LazyListScope,
    uiState: HomeUiState,
    onAllowLocation: () -> Unit,
    onRetryVenues: () -> Unit,
    onVenueCheckIn: (venueId: String) -> Unit
) {
    if (uiState.needsLocationPermission) {
        list.item {
            LocationPermissionMessage(
                onAllowLocation = onAllowLocation,
                stillDenied = uiState.locationStillDenied
            )
        }
    } else if (uiState.isLoadingVenues) {
        list.item { EmptyMessage(text = stringResource(R.string.home_loading_nearby)) }
    } else if (uiState.venuesErrorMessage != null) {
        list.item { VenuesError(message = uiState.venuesErrorMessage, onRetry = onRetryVenues) }
    } else if (uiState.nearbyVenues.isEmpty()) {
        list.item { EmptyMessage(text = stringResource(R.string.home_no_nearby)) }
    }
    list.items(uiState.nearbyVenues, key = { "venue-${it.id}" }) { venue ->
        NearbyVenueCard(venue = venue, onCheckIn = { onVenueCheckIn(venue.id) })
    }
    if (uiState.nearbyVenues.isNotEmpty()) {
        list.item { GeoapifyAttribution() }
    }
}

// Latest check-in cards
private fun checkinItems(
    list: LazyListScope,
    uiState: HomeUiState,
    onCheckinClick: (checkinId: String) -> Unit
) {
    list.items(uiState.recentCheckins, key = { "checkin-${it.id}" }) { checkin ->
        CheckinCard(
            venueName = checkin.venueName,
            category = checkin.category,
            note = checkin.note,
            createdAt = checkin.createdAt,
            onClick = { onCheckinClick(checkin.id) }
        )
    }
}

// where the venues are measured from, or a notice with Retry for the fallback point
@Composable
private fun LocationBar(
    location: HomeLocation?,
    isLoading: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    // while reloading, the fallback notice and its Retry are replaced by "Finding your location…"
    val isFallback = location?.isFallback == true && !isLoading
    val text = when {
        location == null || (location.isFallback && isLoading) -> stringResource(R.string.home_location_finding)
        isFallback && location.name != null -> stringResource(R.string.home_location_fallback_city, location.name)
        isFallback -> stringResource(R.string.home_location_fallback)
        location.name != null -> stringResource(R.string.home_location_near, location.name)
        else -> stringResource(R.string.home_location_near_you)
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isFallback) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = if (isFallback) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = Spacing.SmallGap),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.SmallGap)
        ) {
            Icon(Icons.Filled.Place, contentDescription = null) // decorative
            Text(text = text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (isFallback) {
                TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
            }
        }
    }
}

// section title such as "Nearby now"
@Composable
private fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

// shown when a section has nothing to show
@Composable
private fun EmptyMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// one nearby venue: thumbnail, name, "Restaurant · 120 m" and Check in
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
            // thumbnail in the category colour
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

// "120 m" under 1 km, otherwise "1.2 km"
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
                isSynced = true,
                location = HomeLocation(name = "220 Yonge Street, Toronto", isFallback = false)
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

@ThemePreviews
@Composable
private fun HomeContentFallbackPreview() {
    FinalProjectGroup4Theme {
        HomeContent(
            uiState = HomeUiState(
                nearbyVenues = HomeSampleData.nearbyVenues,
                recentCheckins = HomeSampleData.recentCheckins,
                isSynced = true,
                location = HomeLocation(name = null, isFallback = true)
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
