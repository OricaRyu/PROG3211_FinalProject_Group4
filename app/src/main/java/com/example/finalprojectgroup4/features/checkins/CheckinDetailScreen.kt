package com.example.finalprojectgroup4.features.checkins

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.finalprojectgroup4.R
import com.example.finalprojectgroup4.data.model.Checkin
import com.example.finalprojectgroup4.ui.components.MessageState
import com.example.finalprojectgroup4.ui.components.RatingStars
import com.example.finalprojectgroup4.ui.components.SectionLabel
import com.example.finalprojectgroup4.ui.components.SpotTopBar
import com.example.finalprojectgroup4.ui.components.SyncStatusChip
import com.example.finalprojectgroup4.ui.components.colors
import com.example.finalprojectgroup4.ui.components.formatDateTime
import com.example.finalprojectgroup4.ui.components.labelRes
import com.example.finalprojectgroup4.ui.preview.ThemePreviews
import com.example.finalprojectgroup4.ui.preview.previewCheckins
import com.example.finalprojectgroup4.ui.theme.FinalProjectGroup4Theme
import com.example.finalprojectgroup4.ui.theme.Spacing

/**
 * Detail screen: one check-in with all its details, Edit, and Delete with a confirmation.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun CheckinDetailScreen(
    onBack: () -> Unit,
    onEdit: (checkinId: String) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CheckinDetailViewModel = viewModel()
) {
    // paused while the app is in the background
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isDeleted by viewModel.isDeleted.collectAsStateWithLifecycle()

    // go back once the check-in is deleted
    LaunchedEffect(isDeleted) {
        if (isDeleted) onDeleted()
    }

    // Back and Edit are ignored once the screen starts leaving
    CheckinDetailContent(
        uiState = uiState,
        onBack = dropUnlessResumed(block = onBack),
        // edits the check-in shown
        onEdit = dropUnlessResumed {
            (uiState as? CheckinDetailUiState.Loaded)?.let { onEdit(it.checkin.id) }
        },
        onConfirmDelete = viewModel::delete,
        modifier = modifier
    )
}

/**
 * Draws the Detail screen from its state.
 *
 * Kind: @Composable function. Owner: Track A (Sébastien).
 */
@Composable
fun CheckinDetailContent(
    uiState: CheckinDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    // "Delete check-in?" dialog open (kept on rotation)
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    val loaded = uiState as? CheckinDetailUiState.Loaded

    Scaffold(
        modifier = modifier,
        topBar = {
            SpotTopBar(
                title = stringResource(R.string.title_checkin_detail),
                navigationIcon = Icons.AutoMirrored.Filled.ArrowBack,
                navigationContentDescription = stringResource(R.string.action_back),
                onNavigationClick = onBack
            )
        }
    ) { innerPadding ->
        val contentModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)

        when (uiState) {
            CheckinDetailUiState.Loading -> Box(contentModifier, contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }

            // deleted or never existed
            CheckinDetailUiState.NotFound -> MessageState(
                icon = Icons.Filled.Info,
                message = stringResource(R.string.detail_not_found),
                actionLabel = stringResource(R.string.action_back),
                onAction = onBack,
                modifier = contentModifier
            )

            is CheckinDetailUiState.Loaded -> CheckinDetails(
                checkin = uiState.checkin,
                onEdit = onEdit,
                onDelete = { showDeleteDialog = true },
                modifier = contentModifier
            )
        }
    }

    if (showDeleteDialog && loaded != null) {
        DeleteConfirmationDialog(
            venueName = loaded.checkin.venueName,
            onConfirm = {
                showDeleteDialog = false
                onConfirmDelete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }
}

// all the check-in's details, scrollable
@Composable
private fun CheckinDetails(
    checkin: Checkin,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(Spacing.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Spacing.SectionGap)
    ) {
        // map / photo placeholder
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Place,
                contentDescription = null, // decorative placeholder
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(40.dp)
            )
        }

        // Name and address
        Column {
            Text(
                text = checkin.venueName,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            checkin.address?.let { address ->
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Category and rating
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.ItemGap)
        ) {
            CategoryBadge(checkin = checkin)
            RatingStars(rating = checkin.rating)
        }

        // checked-in date, and last edited date if it was edited
        Column {
            Text(
                text = stringResource(R.string.detail_checked_in, formatDateTime(checkin.createdAt)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (checkin.updatedAt > checkin.createdAt) {
                Text(
                    text = stringResource(R.string.detail_edited, formatDateTime(checkin.updatedAt)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // note
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.SmallGap)) {
            SectionLabel(stringResource(R.string.detail_note_label))
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.outlinedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                val note = checkin.note
                Text(
                    text = if (note.isNullOrBlank()) stringResource(R.string.detail_no_note) else note,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (note.isNullOrBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(Spacing.ScreenPadding)
                )
            }
        }

        SyncStatusChip(synced = checkin.synced)

        // Edit and Delete buttons
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.ItemGap)) {
            OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.action_edit))
            }
            Button(
                onClick = onDelete,
                modifier = Modifier.weight(1f),
                // red: destructive action
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text(stringResource(R.string.action_delete))
            }
        }
    }
}

// category name in a pill of its category colour
@Composable
private fun CategoryBadge(checkin: Checkin) {
    val categoryColors = checkin.category.colors()
    Surface(
        shape = CircleShape,
        color = categoryColors.container,
        contentColor = categoryColors.content
    ) {
        Text(
            text = stringResource(checkin.category.labelRes()),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

// "Delete check-in?" confirmation dialog
@Composable
private fun DeleteConfirmationDialog(
    venueName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
        title = { Text(stringResource(R.string.delete_dialog_title)) },
        text = { Text(stringResource(R.string.delete_dialog_message, venueName)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(R.string.action_delete),
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@ThemePreviews
@Composable
private fun CheckinDetailPreview() {
    FinalProjectGroup4Theme {
        CheckinDetailContent(
            uiState = CheckinDetailUiState.Loaded(previewCheckins.first()),
            onBack = {},
            onEdit = {},
            onConfirmDelete = {}
        )
    }
}

@ThemePreviews
@Composable
private fun CheckinDetailNotFoundPreview() {
    FinalProjectGroup4Theme {
        CheckinDetailContent(
            uiState = CheckinDetailUiState.NotFound,
            onBack = {},
            onEdit = {},
            onConfirmDelete = {}
        )
    }
}
