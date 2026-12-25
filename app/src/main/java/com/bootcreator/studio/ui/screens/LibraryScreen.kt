package com.bootcreator.studio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bootcreator.studio.R
import com.bootcreator.studio.core.data.HistoryEntryEntity
import com.bootcreator.studio.core.data.PlaylistEntity
import com.bootcreator.studio.core.data.PlaylistItemEntity
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.components.AnimationThumbnail
import com.bootcreator.studio.ui.components.MetaLine
import com.bootcreator.studio.ui.components.StatusPill
import com.bootcreator.studio.ui.components.formatBytes
import com.bootcreator.studio.ui.theme.BasColors
import com.bootcreator.studio.ui.theme.BasRadius
import java.text.DateFormat
import java.util.Date

@Composable
fun LibraryScreen(
    state: BasUiState,
    onApplyHistory: (HistoryEntryEntity) -> Unit,
    onPreviewHistory: (HistoryEntryEntity) -> Unit,
    onDeleteHistory: (HistoryEntryEntity) -> Unit,
    onAddHistoryToPlaylist: (Long, HistoryEntryEntity) -> Unit,
    onOpenHistoryInStudio: (HistoryEntryEntity) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDuplicatePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddZipToPlaylist: (Long, Uri) -> Unit,
    onApplyPlaylistItem: (PlaylistItemEntity) -> Unit,
    onPreviewPlaylistItem: (PlaylistItemEntity) -> Unit,
    onOpenPlaylistItemInStudio: (PlaylistItemEntity) -> Unit,
    onRemovePlaylistItem: (Long) -> Unit,
    onUseNextBoot: (String, String) -> Unit,
    onClearOverride: () -> Unit,
    onAddToQueue: (String, String) -> Unit,
    onRemoveQueueItem: (Long) -> Unit,
    onClearQueue: () -> Unit,
    onSaveRotation: (Boolean, Boolean, Long?, String) -> Unit,
    onRefreshActivity: () -> Unit,
    onClearActivity: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.lib_tab_history),
        stringResource(R.string.lib_tab_playlists),
        stringResource(R.string.lib_tab_automation),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.library_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.library_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.Muted,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(BasRadius.Md))
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { idx, title ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(BasRadius.Sm))
                            .background(if (selected) BasColors.Accent.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable(role = Role.Tab) { selectedTab = idx }
                            .padding(vertical = 9.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else BasColors.Muted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> HistoryTabContent(
                state = state,
                onApply = onApplyHistory,
                onPreview = onPreviewHistory,
                onDelete = onDeleteHistory,
                onAddToPlaylist = onAddHistoryToPlaylist,
                onOpenInStudio = onOpenHistoryInStudio,
                onUseNextBoot = onUseNextBoot,
                onAddToQueue = onAddToQueue,
            )
            1 -> PlaylistsTabContent(
                state = state,
                onCreatePlaylist = onCreatePlaylist,
                onRenamePlaylist = onRenamePlaylist,
                onDuplicatePlaylist = onDuplicatePlaylist,
                onDeletePlaylist = onDeletePlaylist,
                onAddZipToPlaylist = onAddZipToPlaylist,
                onApplyItem = onApplyPlaylistItem,
                onPreviewItem = onPreviewPlaylistItem,
                onOpenItemInStudio = onOpenPlaylistItemInStudio,
                onRemoveItem = onRemovePlaylistItem,
                onUseNextBoot = onUseNextBoot,
                onAddToQueue = onAddToQueue,
            )
            else -> AutomationTabContent(
                state = state,
                onSaveRotation = onSaveRotation,
                onClearOverride = onClearOverride,
                onRemoveQueueItem = onRemoveQueueItem,
                onClearQueue = onClearQueue,
                onRefreshActivity = onRefreshActivity,
                onClearActivity = onClearActivity,
            )
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = { Text(title, color = MaterialTheme.colorScheme.onSurface) },
        text = { Text(message, color = BasColors.TextSoft) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = BasColors.Danger, contentColor = BasColors.OnDanger),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun HistoryTabContent(
    state: BasUiState,
    onApply: (HistoryEntryEntity) -> Unit,
    onPreview: (HistoryEntryEntity) -> Unit,
    onDelete: (HistoryEntryEntity) -> Unit,
    onAddToPlaylist: (Long, HistoryEntryEntity) -> Unit,
    onOpenInStudio: (HistoryEntryEntity) -> Unit,
    onUseNextBoot: (String, String) -> Unit,
    onAddToQueue: (String, String) -> Unit,
) {
    var pendingPlaylistEntry by remember { mutableStateOf<HistoryEntryEntity?>(null) }
    var pendingDeleteEntry by remember { mutableStateOf<HistoryEntryEntity?>(null) }

    pendingDeleteEntry?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_desc, target.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDelete(target)
                pendingDeleteEntry = null
            },
            onDismiss = { pendingDeleteEntry = null },
        )
    }

    pendingPlaylistEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingPlaylistEntry = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.choose_playlist), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                if (state.playlists.isEmpty()) {
                    Text(stringResource(R.string.no_playlists_yet), color = BasColors.Muted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.playlists.forEach { pl ->
                            OutlinedButton(
                                onClick = {
                                    onAddToPlaylist(pl.id, entry)
                                    pendingPlaylistEntry = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(pl.name)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingPlaylistEntry = null }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "history_header") {
            Text(
                text = stringResource(R.string.history_header, state.history.size),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (state.history.isEmpty()) {
            item(key = "history_empty") {
                EmptyStateCard(
                    title = stringResource(R.string.history_empty_title),
                    description = stringResource(R.string.history_empty_desc),
                )
            }
        } else {
            items(state.history, key = { it.id }) { entry ->
                var menuOpen by remember { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BasRadius.Lg),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AnimationThumbnail(thumbnailPath = entry.thumbnailPath, size = 60.dp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                entry.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            MetaLine("${entry.width}×${entry.height} · ${entry.fps} FPS · ${formatBytes(entry.sizeBytes)}")
                            if (entry.hasAudio) {
                                StatusPill(stringResource(R.string.badge_audio), BasColors.Warning)
                            }
                        }
                        Button(
                            onClick = { onApply(entry) },
                            enabled = state.moduleReady && !state.busyAction,
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 40.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(stringResource(R.string.action_apply), style = MaterialTheme.typography.labelLarge)
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.cd_more_options),
                                    tint = BasColors.TextSoft,
                                )
                            }
                            DropdownMenu(
                                expanded = menuOpen,
                                onDismissRequest = { menuOpen = false },
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_test), color = MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BasColors.Accent2) },
                                    enabled = state.moduleReady && !state.busyAction,
                                    onClick = {
                                        menuOpen = false
                                        onPreview(entry)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_add_playlist), color = MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = BasColors.Accent) },
                                    onClick = {
                                        menuOpen = false
                                        pendingPlaylistEntry = entry
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_next_boot), color = MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = BasColors.Warning) },
                                    onClick = {
                                        menuOpen = false
                                        onUseNextBoot(entry.sha256, entry.name)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_add_queue), color = MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.Rounded.Queue, contentDescription = null, tint = BasColors.Success) },
                                    onClick = {
                                        menuOpen = false
                                        onAddToQueue(entry.sha256, entry.name)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_open_studio), color = MaterialTheme.colorScheme.onSurface) },
                                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = BasColors.Accent) },
                                    onClick = {
                                        menuOpen = false
                                        onOpenInStudio(entry)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.action_delete), color = BasColors.Danger) },
                                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger) },
                                    onClick = {
                                        menuOpen = false
                                        pendingDeleteEntry = entry
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistsTabContent(
    state: BasUiState,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDuplicatePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddZipToPlaylist: (Long, Uri) -> Unit,
    onApplyItem: (PlaylistItemEntity) -> Unit,
    onPreviewItem: (PlaylistItemEntity) -> Unit,
    onOpenItemInStudio: (PlaylistItemEntity) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onUseNextBoot: (String, String) -> Unit,
    onAddToQueue: (String, String) -> Unit,
) {
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var deletingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var deletingItem by remember { mutableStateOf<PlaylistItemEntity?>(null) }
    var textInput by remember { mutableStateOf("") }

    LaunchedEffect(state.playlists) {
        if (selectedPlaylistId == null || state.playlists.none { it.id == selectedPlaylistId }) {
            selectedPlaylistId = state.playlists.firstOrNull()?.id
        }
    }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        val plId = selectedPlaylistId
        if (uri != null && plId != null) onAddZipToPlaylist(plId, uri)
    }

    deletingPlaylist?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_desc, target.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onDeletePlaylist(target.id)
                deletingPlaylist = null
            },
            onDismiss = { deletingPlaylist = null },
        )
    }

    deletingItem?.let { target ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_delete_title),
            message = stringResource(R.string.confirm_delete_desc, target.name),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                onRemoveItem(target.id)
                deletingItem = null
            },
            onDismiss = { deletingItem = null },
        )
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.playlist_new), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (textInput.isNotBlank()) {
                                onCreatePlaylist(textInput)
                                textInput = ""
                                showCreateDialog = false
                            }
                        }
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(textInput)
                        textInput = ""
                        showCreateDialog = false
                    },
                    enabled = textInput.isNotBlank(),
                ) {
                    Text(stringResource(R.string.action_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    renamingPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.playlist_rename), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (textInput.isNotBlank()) {
                                onRenamePlaylist(target.id, textInput)
                                renamingPlaylist = null
                            }
                        }
                    ),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenamePlaylist(target.id, textInput)
                        renamingPlaylist = null
                    },
                    enabled = textInput.isNotBlank(),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingPlaylist = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val activePlaylist = state.playlists.firstOrNull { it.id == selectedPlaylistId }
    val items = if (activePlaylist != null) state.playlistItems.filter { it.playlistId == activePlaylist.id } else emptyList()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "pl_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.lib_tab_playlists), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Button(
                    onClick = {
                        textInput = ""
                        showCreateDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.playlist_new))
                }
            }
        }

        if (state.playlists.isEmpty()) {
            item(key = "pl_empty") {
                EmptyStateCard(
                    title = stringResource(R.string.no_playlists_yet),
                    description = stringResource(R.string.playlists_empty_desc),
                )
            }
            return@LazyColumn
        }

        item(key = "pl_chips") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.playlists.forEach { pl ->
                    FilterChip(
                        selected = pl.id == selectedPlaylistId,
                        onClick = { selectedPlaylistId = pl.id },
                        label = { Text(pl.name) },
                    )
                }
            }
        }

        if (activePlaylist != null) {
            item(key = "pl_active_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BasRadius.Lg),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(activePlaylist.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    stringResource(R.string.playlist_item_count, items.size),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BasColors.Muted,
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    textInput = activePlaylist.name
                                    renamingPlaylist = activePlaylist
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_rename), tint = BasColors.TextSoft)
                                }
                                IconButton(onClick = { onDuplicatePlaylist(activePlaylist.id, "${activePlaylist.name} (2)") }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_duplicate), tint = BasColors.TextSoft)
                                }
                                IconButton(onClick = { deletingPlaylist = activePlaylist }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger)
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                            enabled = !state.busyAction,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.playlist_add_zip))
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "pl_items_empty") {
                    EmptyStateCard(
                        title = stringResource(R.string.playlist_items_empty_title),
                        description = stringResource(R.string.playlist_items_empty_desc),
                    )
                }
            } else {
                items(items, key = { it.id }) { item ->
                    var itemMenuOpen by remember { mutableStateOf(false) }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BasRadius.Lg),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimationThumbnail(thumbnailPath = item.thumbnailPath, size = 56.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                MetaLine("${item.width}×${item.height} · ${item.fps} FPS · ${formatBytes(item.sizeBytes)}")
                                if (item.hasAudio) {
                                    StatusPill(stringResource(R.string.badge_audio), BasColors.Warning)
                                }
                            }
                            Button(
                                onClick = { onApplyItem(item) },
                                enabled = state.moduleReady && !state.busyAction,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.heightIn(min = 40.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                            ) {
                                Text(stringResource(R.string.action_apply), style = MaterialTheme.typography.labelLarge)
                            }
                            Box {
                                IconButton(onClick = { itemMenuOpen = true }) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = stringResource(R.string.cd_more_options),
                                        tint = BasColors.TextSoft,
                                    )
                                }
                                DropdownMenu(
                                    expanded = itemMenuOpen,
                                    onDismissRequest = { itemMenuOpen = false },
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_test), color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BasColors.Accent2) },
                                        enabled = state.moduleReady && !state.busyAction,
                                        onClick = {
                                            itemMenuOpen = false
                                            onPreviewItem(item)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_open_studio), color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null, tint = BasColors.Accent) },
                                        onClick = {
                                            itemMenuOpen = false
                                            onOpenItemInStudio(item)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_next_boot), color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = BasColors.Warning) },
                                        onClick = {
                                            itemMenuOpen = false
                                            onUseNextBoot(item.objectSha256, item.name)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_add_queue), color = MaterialTheme.colorScheme.onSurface) },
                                        leadingIcon = { Icon(Icons.Rounded.Queue, contentDescription = null, tint = BasColors.Success) },
                                        onClick = {
                                            itemMenuOpen = false
                                            onAddToQueue(item.objectSha256, item.name)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.action_delete), color = BasColors.Danger) },
                                        leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger) },
                                        onClick = {
                                            itemMenuOpen = false
                                            deletingItem = item
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AutomationTabContent(
    state: BasUiState,
    onSaveRotation: (Boolean, Boolean, Long?, String) -> Unit,
    onClearOverride: () -> Unit,
    onRemoveQueueItem: (Long) -> Unit,
    onClearQueue: () -> Unit,
    onRefreshActivity: () -> Unit,
    onClearActivity: () -> Unit,
) {
    val cfg = state.rotationConfig
    var enabled by remember(cfg.enabled, cfg.paused, cfg.playlistId, cfg.mode) { mutableStateOf(cfg.enabled) }
    var paused by remember(cfg.enabled, cfg.paused, cfg.playlistId, cfg.mode) { mutableStateOf(cfg.paused) }
    var playlistId by remember(cfg.enabled, cfg.paused, cfg.playlistId, cfg.mode) { mutableStateOf(cfg.playlistId) }
    var mode by remember(cfg.enabled, cfg.paused, cfg.playlistId, cfg.mode) { mutableStateOf(cfg.mode) }
    var showClearQueueConfirm by remember { mutableStateOf(false) }
    var showClearActivityConfirm by remember { mutableStateOf(false) }

    if (showClearQueueConfirm) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_clear_queue_title),
            message = stringResource(R.string.confirm_clear_queue_desc),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                showClearQueueConfirm = false
                onClearQueue()
            },
            onDismiss = { showClearQueueConfirm = false },
        )
    }

    if (showClearActivityConfirm) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.confirm_clear_activity_title),
            message = stringResource(R.string.confirm_clear_activity_desc),
            confirmLabel = stringResource(R.string.action_clear),
            onConfirm = {
                showClearActivityConfirm = false
                onClearActivity()
            },
            onDismiss = { showClearActivityConfirm = false },
        )
    }

    val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val nextBoot = state.nextBootInfo
        if (nextBoot != null && nextBoot.name.isNotBlank()) {
            item(key = "next_boot_card") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BasRadius.Lg),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusPill(
                            text = stringResource(R.string.next_boot_card_title),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = nextBoot.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val srcLabel = localizeAutomationSource(nextBoot.source)
                        val preparedTime = if (nextBoot.preparedAtMs > 0L) " · ${fmt.format(Date(nextBoot.preparedAtMs))}" else ""
                        Text(
                            text = "$srcLabel$preparedTime",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        }

        item(key = "rotation_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BasRadius.Lg),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.rotation_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.rotation_desc), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.rotation_enable), color = MaterialTheme.colorScheme.onSurface)
                        Switch(checked = enabled, onCheckedChange = { enabled = it })
                    }

                    if (enabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.rotation_pause), color = BasColors.TextSoft)
                            Switch(checked = paused, onCheckedChange = { paused = it })
                        }

                        Text(stringResource(R.string.choose_playlist), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
                        if (state.playlists.isEmpty()) {
                            Text(stringResource(R.string.no_playlists_yet), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
                        } else {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.playlists.forEach { pl ->
                                    FilterChip(
                                        selected = playlistId == pl.id,
                                        onClick = { playlistId = pl.id },
                                        label = { Text(pl.name) },
                                    )
                                }
                            }
                        }

                        Text(stringResource(R.string.rotation_mode), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "sequential" to stringResource(R.string.mode_sequential),
                                "random" to stringResource(R.string.mode_random),
                                "shuffle" to stringResource(R.string.mode_shuffle),
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = mode == key,
                                    onClick = { mode = key },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onSaveRotation(enabled, paused, playlistId, mode) },
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.rotation_save_sync))
                    }
                }
            }
        }

        item(key = "queue_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.queue_title, state.bootQueue.size), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(stringResource(R.string.queue_priority_note), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
                }
                if (state.bootQueue.isNotEmpty()) {
                    TextButton(onClick = { showClearQueueConfirm = true }) {
                        Text(stringResource(R.string.action_clear), color = BasColors.Danger)
                    }
                }
            }
        }

        if (!cfg.overrideObjectSha256.isNullOrBlank()) {
            item(key = "override_row") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BasRadius.Md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, BasColors.Warning.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(stringResource(R.string.override_badge), BasColors.Warning)
                            Text(cfg.overrideName ?: stringResource(R.string.override_badge), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(onClick = onClearOverride) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger)
                        }
                    }
                }
            }
        }

        if (state.bootQueue.isEmpty()) {
            item(key = "queue_empty") {
                Text(stringResource(R.string.queue_empty), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
            }
        } else {
            itemsIndexed(state.bootQueue, key = { _, q -> q.id }) { idx, q ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BasRadius.Md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${idx + 1}. ${q.name}", color = BasColors.TextSoft, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveQueueItem(q.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger)
                        }
                    }
                }
            }
        }

        item(key = "activity_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.activity_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Row {
                    IconButton(onClick = onRefreshActivity) {
                        Icon(Icons.Rounded.Refresh, contentDescription = stringResource(R.string.cd_refresh), tint = MaterialTheme.colorScheme.primary)
                    }
                    if (state.bootActivity.isNotEmpty()) {
                        IconButton(onClick = { showClearActivityConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger)
                        }
                    }
                }
            }
        }

        if (state.bootActivity.isEmpty()) {
            item(key = "activity_empty") {
                Text(stringResource(R.string.activity_empty), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
            }
        } else {
            itemsIndexed(state.bootActivity.take(20), key = { idx, rec -> "${rec.timestampMs}_${rec.objectSha256}_$idx" }) { _, rec ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BasRadius.Md),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.name.ifBlank { rec.objectSha256.take(8) }, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                            val timeStr = if (rec.timestampMs > 0L) fmt.format(Date(rec.timestampMs)) else ""
                            MetaLine("${localizeAutomationSource(rec.source)} · $timeStr")
                        }
                        StatusPill(
                            text = localizeActivityStatus(rec.status),
                            color = if (rec.status == "completed") BasColors.Success else BasColors.Warning,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun localizeAutomationSource(source: String): String = when (source.lowercase()) {
    "override" -> stringResource(R.string.override_badge)
    "queue" -> stringResource(R.string.auto_source_queue)
    "rotation" -> stringResource(R.string.auto_source_rotation)
    else -> source
}

@Composable
private fun localizeActivityStatus(status: String): String = when (status.lowercase()) {
    "completed" -> stringResource(R.string.auto_status_completed)
    "missing_object" -> stringResource(R.string.msg_file_not_found)
    "inject_failed" -> stringResource(R.string.msg_action_failed)
    else -> status
}

@Composable
private fun EmptyStateCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BasRadius.Lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(description, style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
        }
    }
}
