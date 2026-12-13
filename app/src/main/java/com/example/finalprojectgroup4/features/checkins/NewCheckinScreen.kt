package com.example.finalprojectgroup4.features.checkins

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.model.Category
import com.example.finalprojectgroup4.data.model.Venue
import com.example.finalprojectgroup4.ui.components.MessageState
import com.example.finalprojectgroup4.ui.components.SectionLabel
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.components.labelRes
import com.example.finalprojectgroup4.ui.preview.ThemePreviews
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.example.finalprojectgroup4.ui.theme.Spacing
import com.example.finalprojectgroup4.validation.ValidationResult
import com.example.finalprojectgroup4.validation.Validators

/**
 * New / Edit check-in form. The route decides which one ("new", "new/{venueId}" or "edit/{id}").
 * startVenue fills a new form from a venue tapped on Home or Map.
 *
 * Kind: @Composable function. Owner: Track B (Ana).
 */
@Composable
fun NewCheckinScreen(
    onClose: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    startVenue: Venue? = null,
    viewModel: CheckinViewModel = viewModel()
) {
    // fill the form from the tapped venue
    LaunchedEffect(startVenue) {
        if (startVenue != null) viewModel.startWithVenue(startVenue)
    }

    // paused while the app is in the background
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaved by viewModel.isSaved.collectAsStateWithLifecycle()

    // close once the check-in is saved
    LaunchedEffect(isSaved) {
        if (isSaved) onSaved()
    }

    NewCheckinContent(
        uiState = uiState,
        // Close is ignored once the screen starts leaving
        onClose = dropUnlessResumed(block = onClose),
        onVenueNameChange = viewModel::onVenueNameChange,
        onAddressChange = viewModel::onAddressChange,
        onCategoryChange = viewModel::onCategoryChange,
        onRatingChange = viewModel::onRatingChange,
        onNoteChange = viewModel::onNoteChange,
        onVenueSelected = viewModel::onVenueSelected,
        onSave = viewModel::save,
        onRetryLoad = viewModel::retryLoad,
        modifier = modifier
    )
}

/**
 * Draws the form from its state: venue, address, category, rating and note.
 *
 * Kind: @Composable function. Owner: Track B (Ana).
 */
@Composable
fun NewCheckinContent(
    uiState: CheckinUiState,
    onClose: () -> Unit,
    onVenueNameChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onCategoryChange: (Category) -> Unit,
    onRatingChange: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onRetryLoad: () -> Unit,
    modifier: Modifier = Modifier,
    onVenueSelected: (Venue) -> Unit = {}
) {
    val titleRes = if (uiState.isEditing) R.string.title_edit_checkin else R.string.title_new_checkin

    Scaffold(
        modifier = modifier,
        topBar = {
            SpotTopBar(
                title = stringResource(titleRes),
                navigationIcon = Icons.Filled.Close,
                navigationContentDescription = stringResource(R.string.action_close),
                onNavigationClick = onClose
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when {
            uiState.isLoading -> Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            // check-in to edit was deleted
            uiState.notFound -> MessageState(
                icon = Icons.Filled.Info,
                message = stringResource(R.string.detail_not_found),
                actionLabel = stringResource(R.string.action_back),
                onAction = onClose,
                modifier = contentModifier
            )

            // reading the check-in failed: offer Retry
            uiState.loadFailed -> MessageState(
                icon = Icons.Filled.Warning,
                message = stringResource(R.string.error_load_failed),
                actionLabel = stringResource(R.string.action_retry),
                onAction = onRetryLoad,
                modifier = contentModifier
            )

            else -> CheckinForm(
                uiState = uiState,
                onVenueNameChange = onVenueNameChange,
                onAddressChange = onAddressChange,
                onCategoryChange = onCategoryChange,
                onRatingChange = onRatingChange,
                onNoteChange = onNoteChange,
                onVenueSelected = onVenueSelected,
                onSave = onSave,
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            )
        }
    }
}

// the form fields and the Save button, scrollable
@Composable
private fun CheckinForm(
    uiState: CheckinUiState,
    onVenueNameChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onCategoryChange: (Category) -> Unit,
    onRatingChange: (Int) -> Unit,
    onNoteChange: (String) -> Unit,
    onVenueSelected: (Venue) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding() // keeps the focused field above the keyboard
            .verticalScroll(rememberScrollState())
            .padding(Spacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.SectionGap)
    ) {
        // venue search (New only); a picked venue fills the fields below
        if (!uiState.isEditing) VenueSearchSection(onVenueSelected = onVenueSelected)

        // Venue (required)
        OutlinedTextField(
            value = uiState.venueName,
            onValueChange = onVenueNameChange,
            label = { Text(stringResource(R.string.label_venue)) },
            isError = uiState.venueError != null,
            // always there, so the fields below don't jump
            supportingText = {
                val error = uiState.venueError
                when {
                    error != null -> Text(error.message())
                    uiState.venueId != null -> Text(stringResource(R.string.venue_from_search))
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            modifier = Modifier.fillMaxWidth()
        )

        // Address (optional)
        OutlinedTextField(
            value = uiState.address,
            onValueChange = onAddressChange,
            label = { Text(stringResource(R.string.label_address)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth()
        )

        // Category: one chip selected
        FormSection(title = stringResource(R.string.label_category)) {
            Row(
                // scrolls sideways if the chips don't fit
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(Spacing.SmallGap)
            ) {
                Category.entries.forEach { category ->
                    FilterChip(
                        selected = uiState.category == category,
                        onClick = { onCategoryChange(category) },
                        label = { Text(stringResource(category.labelRes())) }
                    )
                }
            }
        }

        // Rating (required)
        FormSection(title = stringResource(R.string.label_rating)) {
            RatingPicker(rating = uiState.rating, onRatingChange = onRatingChange)
            uiState.ratingError?.let { ErrorText(it.message()) }
        }

        // Note (optional), with the error or a "45 / 200" counter
        OutlinedTextField(
            value = uiState.note,
            onValueChange = onNoteChange,
            label = { Text(stringResource(R.string.label_note)) },
            isError = uiState.noteError != null,
            supportingText = {
                Text(
                    uiState.noteError?.message()
                        ?: stringResource(
                            R.string.format_note_counter,
                            uiState.note.length,
                            Validators.MAX_NOTE_LENGTH
                        )
                )
            },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        if (uiState.saveFailed) {
            ErrorText(stringResource(R.string.error_save_failed))
        }

        SaveButton(isSaving = uiState.isSaving, onSave = onSave)
    }
}

// a section title above a group of controls
@Composable
private fun FormSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.SmallGap)) {
        SectionLabel(title)
        content()
    }
}

// Save button; disabled with a spinner while saving
@Composable
private fun SaveButton(isSaving: Boolean, onSave: () -> Unit) {
    Button(
        onClick = onSave,
        enabled = !isSaving,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isSaving) {
            CircularProgressIndicator(
                modifier = Modifier.size(ButtonDefaults.IconSize),
                strokeWidth = 2.dp,
                color = LocalContentColor.current // matches the disabled label
            )
            Spacer(Modifier.width(ButtonDefaults.IconSpacing))
        }
        Text(stringResource(R.string.action_save))
    }
}

// red error text, like a text field's error
@Composable
private fun ErrorText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error
    )
}

// five tappable stars, read by TalkBack as a radio group
@Composable
private fun RatingPicker(rating: Int, onRatingChange: (Int) -> Unit) {
    Row(Modifier.selectableGroup()) {
        for (star in Validators.MIN_RATING..Validators.MAX_RATING) {
            Box(
                modifier = Modifier
                    .size(48.dp) // minimum touch target
                    .selectable(
                        selected = star == rating,
                        onClick = { onRatingChange(star) },
                        role = Role.RadioButton
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    // e.g. "Rate 3 out of 5"
                    contentDescription = stringResource(R.string.cd_rate_stars, star, Validators.MAX_RATING),
                    tint = if (star <= rating) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

// the error's message, with its values filled in
@Composable
private fun ValidationResult.Error.message(): String =
    stringResource(messageRes, *formatArgs.toTypedArray())

@ThemePreviews
@Composable
private fun NewCheckinPreview() {
    FinalProjectGroup4Theme {
        NewCheckinContent(
            uiState = CheckinUiState(),
            onClose = {}, onVenueNameChange = {}, onAddressChange = {}, onCategoryChange = {},
            onRatingChange = {}, onNoteChange = {}, onSave = {}, onRetryLoad = {}
        )
    }
}

@ThemePreviews
@Composable
private fun EditCheckinPreview() {
    FinalProjectGroup4Theme {
        NewCheckinContent(
            uiState = CheckinUiState(
                isEditing = true,
                venueName = "Maple Bistro",
                address = "123 Queen St, Waterloo",
                category = Category.RESTAURANT,
                rating = 4,
                note = "Great pasta, will come back with the team.",
                venueId = "preview-place"
            ),
            onClose = {}, onVenueNameChange = {}, onAddressChange = {}, onCategoryChange = {},
            onRatingChange = {}, onNoteChange = {}, onSave = {}, onRetryLoad = {}
        )
    }
}

@ThemePreviews
@Composable
private fun CheckinSavingPreview() {
    FinalProjectGroup4Theme {
        NewCheckinContent(
            uiState = CheckinUiState(venueName = "Maple Bistro", rating = 4, isSaving = true),
            onClose = {}, onVenueNameChange = {}, onAddressChange = {}, onCategoryChange = {},
            onRatingChange = {}, onNoteChange = {}, onSave = {}, onRetryLoad = {}
        )
    }
}

@ThemePreviews
@Composable
private fun CheckinErrorsPreview() {
    FinalProjectGroup4Theme {
        NewCheckinContent(
            uiState = CheckinUiState(
                venueError = ValidationResult.Error(R.string.error_venue_required),
                ratingError = ValidationResult.Error(
                    R.string.error_rating_range,
                    listOf(Validators.MIN_RATING, Validators.MAX_RATING)
                ),
                saveFailed = true
            ),
            onClose = {}, onVenueNameChange = {}, onAddressChange = {}, onCategoryChange = {},
            onRatingChange = {}, onNoteChange = {}, onSave = {}, onRetryLoad = {}
        )
    }
}

@ThemePreviews
@Composable
private fun CheckinLoadFailedPreview() {
    FinalProjectGroup4Theme {
        NewCheckinContent(
            uiState = CheckinUiState(isEditing = true, loadFailed = true),
            onClose = {}, onVenueNameChange = {}, onAddressChange = {}, onCategoryChange = {},
            onRatingChange = {}, onNoteChange = {}, onSave = {}, onRetryLoad = {}
        )
    }
}

@ThemePreviews
@Composable
private fun CheckinNotFoundPreview() {
    FinalProjectGroup4Theme {
        NewCheckinContent(
            uiState = CheckinUiState(isEditing = true, notFound = true),
            onClose = {}, onVenueNameChange = {}, onAddressChange = {}, onCategoryChange = {},
            onRatingChange = {}, onNoteChange = {}, onSave = {}, onRetryLoad = {}
        )
    }
}
