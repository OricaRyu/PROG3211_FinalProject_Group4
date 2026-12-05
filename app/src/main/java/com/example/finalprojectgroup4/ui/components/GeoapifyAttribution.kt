package com.example.finalprojectgroup4.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.finalprojectgroup4.R

/**
 * Geoapify and OpenStreetMap credit, shown under Geoapify data (Home, search, later Map).
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun GeoapifyAttribution(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.geoapify_attribution),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}
