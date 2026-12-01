package com.example.finalprojectgroup4.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * Colours for the top app bar and bottom navigation bar, so both always match.
 *
 * Light mode: solid brand indigo (primary) with white text and icons.
 * Dark mode: deep indigo (primaryContainer), because the dark primary is a pale pastel.
 *
 * Kind: object. Owner: Track A (Sébastien).
 */
object BarColors {

    /** True for the light colour scheme (its background is bright). */
    val isLightTheme: Boolean
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.background.luminance() > 0.5f

    /** The bar's background. */
    val container: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.primary else it.primaryContainer }

    /** Titles, icons and labels on the bar. */
    val content: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.onPrimary else it.onPrimaryContainer }

    /** The pill behind the selected bottom tab: the other indigo, so it stands out from the bar. */
    val indicator: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.primaryContainer else it.primary }

    /** The selected tab's icon, on top of [indicator]. */
    val onIndicator: Color
        @Composable @ReadOnlyComposable
        get() = MaterialTheme.colorScheme.let { if (isLightTheme) it.onPrimaryContainer else it.onPrimary }
}
