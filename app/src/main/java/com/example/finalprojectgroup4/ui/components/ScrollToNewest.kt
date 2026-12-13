package com.example.finalprojectgroup4.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * Scrolls a list back to the top when a new item becomes its first one (e.g. a new check-in).
 * Coming back to the screen with the same first item keeps the scroll position.
 *
 * Kind: @Composable function. Owner: Track D (Daniel).
 */
@Composable
fun ScrollToNewest(listState: LazyListState, firstItemId: String?) {
    // first item last shown; null until the list has items
    var shownFirstId by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(firstItemId) {
        // empty or still loading: nothing to compare
        if (firstItemId == null || firstItemId == shownFirstId) return@LaunchedEffect
        val hadItems = shownFirstId != null
        shownFirstId = firstItemId
        // the first time items appear, the list is already at the top
        if (hadItems) listState.animateScrollToItem(0)
    }
}
