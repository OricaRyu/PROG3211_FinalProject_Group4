package com.example.finalprojectgroup4.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.ui.preview.ThemePreviews
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.example.finalprojectgroup4.ui.theme.Spacing

/**
 * Shown instead of venues when location isn't allowed, with a button to ask again (Home and Map).
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun LocationPermissionMessage(
    onAllowLocation: () -> Unit,
    modifier: Modifier = Modifier,
    stillDenied: Boolean = false
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.SmallGap)
    ) {
        Text(
            text = stringResource(R.string.location_permission_needed),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // shown after the user tapped Allow location and location is still not allowed
        if (stillDenied) {
            Text(
                text = stringResource(R.string.location_permission_still_denied),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        OutlinedButton(onClick = onAllowLocation) {
            Text(stringResource(R.string.action_allow_location))
        }
    }
}

@ThemePreviews
@Composable
private fun LocationPermissionMessagePreview() {
    FinalProjectGroup4Theme {
        LocationPermissionMessage(onAllowLocation = {}, stillDenied = true)
    }
}
