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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Queue
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bootcreator.studio.R
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.components.AnimationThumbnail
import com.bootcreator.studio.ui.components.StatusPill
import com.bootcreator.studio.ui.components.formatBytes
import com.bootcreator.studio.ui.theme.BasColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DeviceScreen(
    state: BasUiState,
    onRequestRoot: () -> Unit,
    onInstallModule: () -> Unit,
    onReboot: () -> Unit,
    onInstallZip: (Uri) -> Unit,
    onPullAnimation: (Uri, Boolean) -> Unit,
    onPullToStudio: (Boolean) -> Unit,
    onRescanPaths: () -> Unit,
    onRestoreDefault: () -> Unit,
    onRefreshLogs: () -> Unit,
    onStageZip: (Uri) -> Unit,
    onStartStagedPreview: () -> Unit,
    onStopPreview: () -> Unit,
    onApplyStaged: () -> Unit,
    onAddStagedToPlaylist: (Long) -> Unit,
    onUseStagedNextBoot: () -> Unit,
    onQueueStaged: () -> Unit,
    onDiscardStaged: () -> Unit,
    onToggleCompatBindMode: (Boolean) -> Unit,
) {
    var showPullChoice by remember { mutableStateOf(false) }
    var pullPreferStock by remember { mutableStateOf(true) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showLogsExpanded by remember { mutableStateOf(false) }

    val applyZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onInstallZip(uri)
    }

    val stageZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onStageZip(uri)
    }

    val savePullLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) onPullAnimation(uri, pullPreferStock)
    }

    if (showPullChoice) {
        AlertDialog(
            onDismissRequest = { showPullChoice = false },
            containerColor = BasColors.SurfaceRaised,
            title = { Text(stringResource(R.string.pull_dialog_title), color = BasColors.Text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.pull_dialog_desc), color = BasColors.TextSoft)
                    Button(
                        onClick = {
                            showPullChoice = false
                            onPullToStudio(true)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                    ) {
                        Text(stringResource(R.string.pull_stock_editor))
                    }
                    OutlinedButton(
                        onClick = {
                            showPullChoice = false
                            onPullToStudio(false)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.pull_current_editor))
                    }
                    OutlinedButton(
                        onClick = {
                            pullPreferStock = true
                            showPullChoice = false
                            savePullLauncher.launch("stock_bootanimation.zip")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.pull_stock))
                    }
                    OutlinedButton(
                        onClick = {
                            pullPreferStock = false
                            showPullChoice = false
                            savePullLauncher.launch("current_bootanimation.zip")
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.pull_current))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPullChoice = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    if (showPlaylistPicker) {
        AlertDialog(
            onDismissRequest = { showPlaylistPicker = false },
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
                                    onAddStagedToPlaylist(pl.id)
                                    showPlaylistPicker = false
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
                TextButton(onClick = { showPlaylistPicker = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.device_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BasColors.Text,
                )
                Text(
                    text = stringResource(R.string.device_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.Muted,
                )
            }
            state.deviceProbe?.let { probe ->
                StatusPill(
                    text = if (probe.customApplied) {
                        stringResource(R.string.probe_custom_active)
                    } else {
                        stringResource(R.string.probe_stock_active)
                    },
                    color = if (probe.customApplied) BasColors.Accent else BasColors.TextSoft,
                )
            }
        }

        ModuleStatusCard(
            state = state,
            onRequestRoot = onRequestRoot,
            onInstallModule = onInstallModule,
            onReboot = onReboot,
        )

        if (state.moduleReady) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.device_quick_actions),
                    style = MaterialTheme.typography.titleMedium,
                    color = BasColors.Text,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.FileUpload,
                        title = stringResource(R.string.action_install_zip),
                        tint = BasColors.Accent,
                        enabled = !state.busyAction,
                        modifier = Modifier.weight(1f),
                        onClick = { applyZipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Download,
                        title = stringResource(R.string.action_pull_phone),
                        tint = BasColors.Accent2,
                        enabled = !state.busyAction,
                        modifier = Modifier.weight(1f),
                        onClick = { showPullChoice = true },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.Science,
                        title = stringResource(R.string.device_live_preview_short),
                        tint = BasColors.Success,
                        enabled = !state.busyAction,
                        modifier = Modifier.weight(1f),
                        onClick = { stageZipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Restore,
                        title = stringResource(R.string.action_restore),
                        tint = BasColors.Warning,
                        enabled = !state.busyAction,
                        modifier = Modifier.weight(1f),
                        onClick = onRestoreDefault,
                    )
                }
            }

            val staged = state.stagedAnimation
            if (staged != null || state.previewActive) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                    border = BorderStroke(1.dp, BasColors.Accent2.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Science, contentDescription = null, tint = BasColors.Accent2)
                            Text(
                                text = stringResource(R.string.test_lab_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = BasColors.Text,
                            )
                        }

                        if (staged != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AnimationThumbnail(
                                    thumbnailPath = null,
                                    bytes = staged.inspection.firstFrameBytes,
                                    size = 62.dp,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        staged.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = BasColors.Text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        StatusPill("${staged.inspection.width}×${staged.inspection.height}")
                                        StatusPill("${staged.inspection.fps} FPS", BasColors.Accent2)
                                        StatusPill(formatBytes(staged.inspection.sizeBytes), BasColors.Success)
                                        if (staged.inspection.hasAudio) {
                                            StatusPill(stringResource(R.string.badge_audio), BasColors.Warning)
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (state.previewActive) {
                                    Button(
                                        onClick = onStopPreview,
                                        enabled = !state.busyAction,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BasColors.Danger,
                                            contentColor = BasColors.BgDeep,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.test_lab_stop))
                                    }
                                } else {
                                    Button(
                                        onClick = onStartStagedPreview,
                                        enabled = !state.busyAction,
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BasColors.Accent2,
                                            contentColor = BasColors.BgDeep,
                                        ),
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.test_lab_start))
                                    }
                                }
                                Button(
                                    onClick = onApplyStaged,
                                    enabled = !state.busyAction,
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = BasColors.Accent,
                                        contentColor = BasColors.BgDeep,
                                    ),
                                ) {
                                    Text(stringResource(R.string.action_apply))
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                OutlinedButton(onClick = { showPlaylistPicker = true }, enabled = !state.busyAction) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_add_playlist))
                                }
                                OutlinedButton(onClick = onUseStagedNextBoot, enabled = !state.busyAction) {
                                    Text(stringResource(R.string.action_next_boot))
                                }
                                OutlinedButton(onClick = onQueueStaged, enabled = !state.busyAction) {
                                    Icon(Icons.Rounded.Queue, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_add_queue))
                                }
                                OutlinedButton(onClick = onDiscardStaged, enabled = !state.busyAction) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_discard))
                                }
                            }
                        } else if (state.previewActive) {
                            Button(
                                onClick = onStopPreview,
                                enabled = !state.busyAction,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = BasColors.Danger, contentColor = BasColors.BgDeep),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.test_lab_stop))
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.device_more_options),
                    style = MaterialTheme.typography.titleMedium,
                    color = BasColors.Text,
                )
                val compatEnabled = state.deviceProbe?.compatBindMode == true
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                    border = BorderStroke(1.dp, BasColors.Line),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TintedIconBadge(Icons.Rounded.Tune, if (compatEnabled) BasColors.Accent else BasColors.Accent2)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.compat_mode_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BasColors.Text,
                                )
                                Text(
                                    text = stringResource(R.string.compat_mode_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BasColors.Muted,
                                )
                            }
                            Switch(
                                checked = compatEnabled,
                                enabled = !state.busyAction,
                                onCheckedChange = onToggleCompatBindMode,
                            )
                        }

                        HorizontalDivider(color = BasColors.Line, modifier = Modifier.padding(horizontal = 16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.busyAction, onClick = onRescanPaths)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TintedIconBadge(Icons.Rounded.Refresh, BasColors.Success)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.action_rescan),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BasColors.Text,
                                )
                                Text(
                                    text = stringResource(R.string.device_rescan_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BasColors.Muted,
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = BasColors.Muted)
                        }

                        HorizontalDivider(color = BasColors.Line, modifier = Modifier.padding(horizontal = 16.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !state.busyAction) {
                                    showLogsExpanded = !showLogsExpanded
                                    if (showLogsExpanded) onRefreshLogs()
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TintedIconBadge(Icons.Rounded.Terminal, BasColors.TextSoft)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.action_view_logs),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BasColors.Text,
                                )
                                Text(
                                    text = stringResource(R.string.device_logs_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BasColors.Muted,
                                )
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = BasColors.Muted)
                        }

                        if (showLogsExpanded && state.moduleLogs.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(BasColors.BgDeep)
                                    .padding(12.dp),
                            ) {
                                Text(
                                    text = state.moduleLogs,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = BasColors.TextSoft,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    tint: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        color = BasColors.SurfaceRaised,
        border = BorderStroke(1.dp, BasColors.Line),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TintedIconBadge(icon, tint)
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = BasColors.Text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TintedIconBadge(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ModuleStatusCard(
    state: BasUiState,
    onRequestRoot: () -> Unit,
    onInstallModule: () -> Unit,
    onReboot: () -> Unit,
) {
    val status = state.moduleStatus
    val isUpdateAvailable = status.installed && state.needsModuleSetup && !status.legacyDaemonDetected && !status.pendingReboot
    val accentColor = when {
        state.checkingRoot -> BasColors.Accent
        !status.rootGranted -> BasColors.Warning
        status.pendingReboot -> BasColors.Accent2
        isUpdateAvailable -> BasColors.Accent
        state.needsModuleSetup -> BasColors.Warning
        else -> BasColors.Success
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (state.checkingRoot || state.busyAction) {
                        CircularProgressIndicator(
                            color = BasColors.Accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.height(20.dp).width(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                !status.rootGranted -> Icons.Rounded.Security
                                status.pendingReboot -> Icons.Rounded.RestartAlt
                                isUpdateAvailable -> Icons.Rounded.Download
                                state.needsModuleSetup -> Icons.Rounded.Warning
                                else -> Icons.Rounded.CheckCircle
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = when {
                            state.checkingRoot -> stringResource(R.string.root_checking)
                            !status.rootGranted -> stringResource(R.string.root_not_granted_title)
                            status.pendingReboot -> stringResource(R.string.module_pending_reboot_title)
                            status.legacyDaemonDetected -> stringResource(R.string.module_upgrade_legacy_title)
                            isUpdateAvailable -> stringResource(R.string.module_update_available_title)
                            state.needsModuleSetup -> stringResource(R.string.module_not_installed_title)
                            else -> stringResource(R.string.module_ready_title)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = BasColors.Text,
                    )
                    Text(
                        text = when {
                            state.checkingRoot -> stringResource(R.string.root_checking_desc)
                            !status.rootGranted -> stringResource(R.string.root_not_granted_desc)
                            status.pendingReboot -> stringResource(R.string.module_pending_reboot_desc)
                            status.legacyDaemonDetected -> stringResource(R.string.module_upgrade_legacy_desc)
                            isUpdateAvailable -> stringResource(
                                R.string.module_update_available_desc,
                                status.installedVersion ?: "v2",
                                status.rootManager.displayName,
                                state.bundledVersionName,
                            )
                            state.needsModuleSetup -> stringResource(
                                R.string.module_not_installed_desc,
                                status.rootManager.displayName,
                                state.bundledVersionName,
                            )
                            else -> stringResource(
                                R.string.module_ready_desc,
                                status.rootManager.displayName,
                                status.installedVersion ?: state.bundledVersionName,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.TextSoft,
                    )
                }
            }

            when {
                !state.checkingRoot && !status.rootGranted -> {
                    Button(
                        onClick = onRequestRoot,
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BasColors.Accent,
                            contentColor = BasColors.BgDeep,
                        ),
                    ) {
                        Icon(Icons.Rounded.Security, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_request_root))
                    }
                }
                status.pendingReboot -> {
                    Button(
                        onClick = onReboot,
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BasColors.Accent2,
                            contentColor = BasColors.BgDeep,
                        ),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_reboot_now))
                    }
                }
                state.needsModuleSetup -> {
                    Button(
                        onClick = onInstallModule,
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BasColors.Accent,
                            contentColor = BasColors.BgDeep,
                        ),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (status.installed) {
                                stringResource(R.string.action_update_module_now)
                            } else {
                                stringResource(R.string.action_install_module_now)
                            }
                        )
                    }
                }
            }
        }
    }
}
