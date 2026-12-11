package com.example.finalprojectgroup4.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.finalprojectgroup4.data.model.Category

/**
 * A background colour and its matching text colour for one category.
 *
 * Kind: data class. Owner: Track A (Sébastien).
 */
data class CategoryColors(
    val container: Color,
    val content: Color
)

/**
 * Each category's colour pair from the theme.
 *
 * Kind: @Composable extension function on Category. Owner: Track A (Sébastien).
 */
@Composable
fun Category.colors(): CategoryColors {
    val scheme = MaterialTheme.colorScheme
    return when (this) {
        Category.RESTAURANT -> CategoryColors(scheme.primaryContainer, scheme.onPrimaryContainer)
        Category.EVENT -> CategoryColors(scheme.tertiaryContainer, scheme.onTertiaryContainer)
        Category.OTHER -> CategoryColors(scheme.secondaryContainer, scheme.onSecondaryContainer)
    }
}
