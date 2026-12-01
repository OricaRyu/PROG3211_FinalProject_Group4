package com.example.finalprojectgroup4.ui.theme

import androidx.compose.ui.unit.dp

/**
 * The spacing values every screen uses, so gaps and margins match from screen to screen.
 * Use these instead of typing dp values directly in a layout.
 *
 * Kind: object. Owner: Track A (Sébastien).
 */
object Spacing {
    /** Margin between the screen edge and its content. */
    val ScreenPadding = 16.dp

    /** Gap between sections of a screen (fields of a form, blocks on Detail). */
    val SectionGap = 16.dp

    /** Gap between cards in a list. */
    val ItemGap = 12.dp

    /** Gap between a label and its control, or between chips and buttons in a row. */
    val SmallGap = 8.dp

    /** Margin around centred messages (empty, not found, error), so long text doesn't touch the edges. */
    val MessagePadding = 24.dp

    /** Space below the last item of a list so the floating action button never covers it. */
    val FabClearance = 88.dp
}
