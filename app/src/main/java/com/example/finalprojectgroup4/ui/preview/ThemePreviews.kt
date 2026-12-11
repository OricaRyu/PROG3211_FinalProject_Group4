package com.example.finalprojectgroup4.ui.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Preview

/**
 * Shows a preview in both the light and the dark theme.
 *
 * Kind: annotation class. Owner: Track A (Sébastien).
 */
@Preview(name = "Light", showBackground = true)
@Preview(name = "Dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class ThemePreviews
