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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bootcreator.studio.R
import com.bootcreator.studio.core.data.HistoryEntryEntity
import com.bootcreator.studio.core.data.PlaylistEntity
import com.bootcreator.studio.core.data.PlaylistItemEntity
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.components.AnimationThumbnail
import com.bootcreator.studio.ui.components.StatusPill
import com.bootcreator.studio.ui.components.formatBytes
import com.bootcreator.studio.ui.theme.BasColors
import java.text.DateFormat
import java.util.Date

@Composable
fun LibraryScreen(
    state: BasUiState,
    onApplyHistory: (HistoryEntryEntity) -> Unit,
    onPreviewHistory: (HistoryEntryEntity) -> Unit,
    onDeleteHistory: (HistoryEntryEntity) -> Unit,
    onAddHistoryToPlaylist: (Long, HistoryEntryEntity) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDuplicatePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddZipToPlaylist: (Long, Uri) -> Unit,
    onApplyPlaylistItem: (PlaylistItemEntity) -> Unit,
    onPreviewPlaylistItem: (PlaylistItemEntity) -> Unit,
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
                    color = BasColors.Text,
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(BasColors.Surface)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEachIndexed { idx, title ->
                    val selected = selectedTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) BasColors.Accent.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(vertical = 9.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) BasColors.Accent else BasColors.Muted,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (selectedTab) {
                0 -> HistoryTabContent(
                    state = state,
                    onApply = onApplyHistory,
                    onPreview = onPreviewHistory,
                    onDelete = onDeleteHistory,
                    onAddToPlaylist = onAddHistoryToPlaylist,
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
            Spacer(Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryTabContent(
    state: BasUiState,
    onApply: (HistoryEntryEntity) -> Unit,
    onPreview: (HistoryEntryEntity) -> Unit,
    onDelete: (HistoryEntryEntity) -> Unit,
    onAddToPlaylist: (Long, HistoryEntryEntity) -> Unit,
    onUseNextBoot: (String, String) -> Unit,
    onAddToQueue: (String, String) -> Unit,
) {
    var pendingPlaylistEntry by remember { mutableStateOf<HistoryEntryEntity?>(null) }

    pendingPlaylistEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingPlaylistEntry = null },
            containerColor = BasColors.SurfaceRaised,
            title = { Text(stringResource(R.string.choose_playlist), color = BasColors.Text) },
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

    Text(
        text = stringResource(R.string.history_header, state.history.size),
        style = MaterialTheme.typography.titleMedium,
        color = BasColors.Text,
    )

    if (state.history.isEmpty()) {
        EmptyStateCard(
            title = stringResource(R.string.history_empty_title),
            description = stringResource(R.string.history_empty_desc),
        )
        return
    }

    state.history.forEach { entry ->
        var menuOpen by remember { mutableStateOf(false) }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AnimationThumbnail(thumbnailPath = entry.thumbnailPath, size = 60.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        entry.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = BasColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatusPill("${entry.width}×${entry.height}")
                        StatusPill("${entry.fps} FPS", BasColors.Accent2)
                        StatusPill(formatBytes(entry.sizeBytes), BasColors.Success)
                        if (entry.hasAudio) StatusPill(stringResource(R.string.badge_audio), BasColors.Warning)
                    }
                }
                Button(
                    onClick = { onApply(entry) },
                    enabled = state.moduleReady && !state.busyAction,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                ) {
                    Text(stringResource(R.string.action_apply), style = MaterialTheme.typography.labelLarge)
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = BasColors.TextSoft)
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = BasColors.SurfaceSoft,
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_test), color = BasColors.Text) },
                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BasColors.Accent2) },
                            enabled = state.moduleReady && !state.busyAction,
                            onClick = {
                                menuOpen = false
                                onPreview(entry)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_add_playlist), color = BasColors.Text) },
                            leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null, tint = BasColors.Accent) },
                            onClick = {
                                menuOpen = false
                                pendingPlaylistEntry = entry
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_next_boot), color = BasColors.Text) },
                            leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = BasColors.Warning) },
                            onClick = {
                                menuOpen = false
                                onUseNextBoot(entry.sha256, entry.name)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_add_queue), color = BasColors.Text) },
                            leadingIcon = { Icon(Icons.Rounded.Queue, contentDescription = null, tint = BasColors.Success) },
                            onClick = {
                                menuOpen = false
                                onAddToQueue(entry.sha256, entry.name)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.action_discard), color = BasColors.Danger) },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger) },
                            onClick = {
                                menuOpen = false
                                onDelete(entry)
                            },
                        )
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
    onRemoveItem: (Long) -> Unit,
    onUseNextBoot: (String, String) -> Unit,
    onAddToQueue: (String, String) -> Unit,
) {
    var selectedPlaylistId by remember { mutableStateOf<Long?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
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

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = BasColors.SurfaceRaised,
            title = { Text(stringResource(R.string.playlist_new), color = BasColors.Text) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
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
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    renamingPlaylist?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingPlaylist = null },
            containerColor = BasColors.SurfaceRaised,
            title = { Text(stringResource(R.string.playlist_rename), color = BasColors.Text) },
            text = {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    label = { Text(stringResource(R.string.playlist_name_hint)) },
                    singleLine = true,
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
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.lib_tab_playlists), style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
        Button(
            onClick = {
                textInput = ""
                showCreateDialog = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text(stringResource(R.string.playlist_new))
        }
    }

    if (state.playlists.isEmpty()) {
        EmptyStateCard(
            title = stringResource(R.string.no_playlists_yet),
            description = stringResource(R.string.playlists_empty_desc),
        )
        return
    }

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

    val activePlaylist = state.playlists.firstOrNull { it.id == selectedPlaylistId } ?: return
    val items = state.playlistItems.filter { it.playlistId == activePlaylist.id }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, BasColors.Line),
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
                Column {
                    Text(activePlaylist.name, style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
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
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = BasColors.TextSoft)
                    }
                    IconButton(onClick = { onDuplicatePlaylist(activePlaylist.id, "${activePlaylist.name} (2)") }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = BasColors.TextSoft)
                    }
                    IconButton(onClick = { onDeletePlaylist(activePlaylist.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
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

    if (items.isEmpty()) {
        EmptyStateCard(
            title = stringResource(R.string.playlist_items_empty_title),
            description = stringResource(R.string.playlist_items_empty_desc),
        )
    } else {
        items.forEach { item ->
            var itemMenuOpen by remember { mutableStateOf(false) }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                border = BorderStroke(1.dp, BasColors.Line),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimationThumbnail(thumbnailPath = item.thumbnailPath, size = 56.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            item.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = BasColors.Text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            StatusPill("${item.width}×${item.height}")
                            StatusPill("${item.fps} FPS", BasColors.Accent2)
                            StatusPill(formatBytes(item.sizeBytes), BasColors.Success)
                        }
                    }
                    Button(
                        onClick = { onApplyItem(item) },
                        enabled = state.moduleReady && !state.busyAction,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                    ) {
                        Text(stringResource(R.string.action_apply), style = MaterialTheme.typography.labelLarge)
                    }
                    Box {
                        IconButton(onClick = { itemMenuOpen = true }) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = null, tint = BasColors.TextSoft)
                        }
                        DropdownMenu(
                            expanded = itemMenuOpen,
                            onDismissRequest = { itemMenuOpen = false },
                            containerColor = BasColors.SurfaceSoft,
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_test), color = BasColors.Text) },
                                leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = BasColors.Accent2) },
                                enabled = state.moduleReady && !state.busyAction,
                                onClick = {
                                    itemMenuOpen = false
                                    onPreviewItem(item)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_next_boot), color = BasColors.Text) },
                                leadingIcon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = BasColors.Warning) },
                                onClick = {
                                    itemMenuOpen = false
                                    onUseNextBoot(item.objectSha256, item.name)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_add_queue), color = BasColors.Text) },
                                leadingIcon = { Icon(Icons.Rounded.Queue, contentDescription = null, tint = BasColors.Success) },
                                onClick = {
                                    itemMenuOpen = false
                                    onAddToQueue(item.objectSha256, item.name)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.action_discard), color = BasColors.Danger) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger) },
                                onClick = {
                                    itemMenuOpen = false
                                    onRemoveItem(item.id)
                                },
                            )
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
    var enabled by remember(cfg) { mutableStateOf(cfg.enabled) }
    var paused by remember(cfg) { mutableStateOf(cfg.paused) }
    var playlistId by remember(cfg) { mutableStateOf(cfg.playlistId) }
    var mode by remember(cfg) { mutableStateOf(cfg.mode) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, BasColors.Line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.rotation_title), style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
            Text(stringResource(R.string.rotation_desc), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.rotation_enable), color = BasColors.Text)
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
                colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.rotation_save_sync))
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, BasColors.Line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.queue_title, state.bootQueue.size), style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
                if (state.bootQueue.isNotEmpty()) {
                    TextButton(onClick = onClearQueue) {
                        Text(stringResource(R.string.action_clear), color = BasColors.Danger)
                    }
                }
            }
            Text(stringResource(R.string.queue_priority_note), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)

            if (!cfg.overrideObjectSha256.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        StatusPill(stringResource(R.string.override_badge), BasColors.Warning)
                        Text(cfg.overrideName ?: "Override", color = BasColors.Text, style = MaterialTheme.typography.bodyMedium)
                    }
                    IconButton(onClick = onClearOverride) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
                    }
                }
            }

            if (state.bootQueue.isEmpty()) {
                Text(stringResource(R.string.queue_empty), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
            } else {
                state.bootQueue.forEachIndexed { idx, q ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${idx + 1}. ${q.name}", color = BasColors.TextSoft, modifier = Modifier.weight(1f))
                        IconButton(onClick = { onRemoveQueueItem(q.id) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
                        }
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, BasColors.Line),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.activity_title), style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
                Row {
                    IconButton(onClick = onRefreshActivity) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = BasColors.Accent)
                    }
                    if (state.bootActivity.isNotEmpty()) {
                        IconButton(onClick = onClearActivity) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
                        }
                    }
                }
            }
            if (state.bootActivity.isEmpty()) {
                Text(stringResource(R.string.activity_empty), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
            } else {
                val fmt = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
                state.bootActivity.take(20).forEach { rec ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.name.ifBlank { rec.objectSha256.take(8) }, color = BasColors.Text, style = MaterialTheme.typography.bodyMedium)
                            val timeStr = if (rec.timestampMs > 0L) fmt.format(Date(rec.timestampMs)) else ""
                            Text("${rec.source} · $timeStr", color = BasColors.Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPill(
                            text = rec.status,
                            color = if (rec.status == "completed") BasColors.Success else BasColors.Warning,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, BasColors.Line),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
            Text(description, style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
        }
    }
}
