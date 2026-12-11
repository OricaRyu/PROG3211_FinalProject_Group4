package com.example.finalprojectgroup4.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Colours shared by the top app bar and the bottom navigation bar.
 *
 * Kind: object. Owner: Track A (Sébastien).
 */
object BarColors {

    // true for the light theme
    val isLightTheme: Boolean
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.background.luminance() > 0.5f

    // bar background: indigo (deep indigo in dark mode)
    val container: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.primary else it.primaryContainer }

    // titles, icons and labels
    val content: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.onPrimary else it.onPrimaryContainer }

    // pill behind the selected tab
    val indicator: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.primaryContainer else it.primary }

    // selected tab's icon
    val onIndicator: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.onPrimaryContainer else it.onPrimary }
}
