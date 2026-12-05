package com.example.finalprojectgroup4.features.checkins

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.ui.components.GeoapifyAttribution
import com.example.finalprojectgroup4.ui.theme.Spacing

/**
 * Search box with the matching venues under it. Gets its own ViewModel.
 * [onVenueSelected] is called when a result is tapped; the box is then emptied.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun VenueSearchSection(
    modifier: Modifier = Modifier,
    onVenueSelected: (Venue) -> Unit = {},
    viewModel: VenueSearchViewModel = viewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    VenueSearchContent(
        query = query,
        result = result,
        onQueryChange = viewModel::onQueryChange,
        onVenueSelected = { venue ->
            onVenueSelected(venue)
            viewModel.clear() // the venue now lives in the form's own fields
        },
        modifier = modifier
    )
}

/** Draws the search box and its results from state. No ViewModel. */
@Composable
fun VenueSearchContent(
    query: String,
    result: VenueSearchResult,
    onQueryChange: (String) -> Unit,
    onVenueSelected: (Venue) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.SmallGap)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text(stringResource(R.string.search_venues_label)) },
            supportingText = { Text(stringResource(R.string.search_venues_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        )

        when (result) {
            VenueSearchResult.Idle -> Unit
            VenueSearchResult.Searching -> {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(
                    stringResource(R.string.search_venues_searching),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            VenueSearchResult.Failed -> {
                Text(
                    stringResource(R.string.search_venues_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            is VenueSearchResult.Found ->
                if (result.venues.isEmpty()) {
                    Text(
                        stringResource(R.string.search_venues_empty),
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    result.venues.forEachIndexed { index, venue ->
                        if (index > 0) HorizontalDivider()
                        VenueRow(venue, onClick = { onVenueSelected(venue) })
                    }
                    GeoapifyAttribution()
                }
        }
    }
}

@Composable
private fun VenueRow(venue: Venue, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Text(venue.name, style = MaterialTheme.typography.bodyLarge)
        if (venue.address.isNotBlank()) {
            Text(
                venue.address,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
