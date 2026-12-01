package com.example.finalprojectgroup4.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics

/**
 * The small title above a group of controls or content ("Category", "Rating", "Note").
 * Same style on Detail and the form. Marked as a heading so TalkBack users can jump between sections.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.semantics { heading() }
    )
}
