package com.example.finalprojectgroup4.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.model.Category

/**
 * Filter chips: All, Restaurants, Events, Other. One is selected at a time.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun CategoryChips(
    selected: Category?, // null = All
    onSelect: (Category?) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues() // side margins inside the scroll area
) {
    // scrolls sideways if the chips don't fit
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text(stringResource(R.string.filter_all)) }
        )
        Category.entries.forEach { category ->
            FilterChip(
                selected = selected == category,
                onClick = { onSelect(category) },
                label = { Text(stringResource(category.filterLabelRes())) }
            )
        }
    }
}

// plural chip labels ("Restaurants", "Events")
@StringRes
private fun Category.filterLabelRes(): Int = when (this) {
    Category.RESTAURANT -> R.string.filter_restaurants
    Category.EVENT -> R.string.filter_events
    Category.OTHER -> R.string.filter_other
}
