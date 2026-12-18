package com.bootcreator.studio.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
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
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.device_title),
                style = MaterialTheme.typography.headlineMedium,
                color = BasColors.Text,
            )
            Text(
                text = stringResource(R.string.device_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = BasColors.Muted,
            )
        }

        ModuleStatusCard(
            state = state,
            onRequestRoot = onRequestRoot,
            onInstallModule = onInstallModule,
            onReboot = onReboot,
        )

        if (state.moduleReady) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                border = BorderStroke(1.dp, BasColors.Line),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.device_quick_actions),
                        style = MaterialTheme.typography.titleMedium,
                        color = BasColors.Text,
                    )
                    Button(
                        onClick = { applyZipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BasColors.Accent,
                            contentColor = BasColors.BgDeep,
                        ),
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_install_zip))
                    }
                    OutlinedButton(
                        onClick = { showPullChoice = true },
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_pull_phone))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRescanPaths,
                            enabled = !state.busyAction,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_rescan))
                        }
                        OutlinedButton(
                            onClick = onRestoreDefault,
                            enabled = !state.busyAction,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Restore, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_restore))
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                border = BorderStroke(1.dp, BasColors.Accent2.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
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
                    Text(
                        text = stringResource(R.string.test_lab_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.Muted,
                    )

                    val staged = state.stagedAnimation
                    if (staged == null) {
                        OutlinedButton(
                            onClick = { stageZipPicker.launch(arrayOf("application/zip", "application/octet-stream")) },
                            enabled = !state.busyAction,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.FileUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.test_lab_choose_zip))
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AnimationThumbnail(
                                thumbnailPath = null,
                                bytes = staged.inspection.firstFrameBytes,
                                size = 60.dp,
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(staged.name, style = MaterialTheme.typography.titleSmall, color = BasColors.Text)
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
                    }
                }
            }

            val compatEnabled = state.deviceProbe?.compatBindMode == true
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                border = BorderStroke(1.dp, if (compatEnabled) BasColors.Accent.copy(alpha = 0.45f) else BasColors.Line),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = if (compatEnabled) BasColors.Accent else BasColors.TextSoft,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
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
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                border = BorderStroke(1.dp, BasColors.Line),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onRefreshLogs,
                        enabled = !state.busyAction,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Terminal, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_view_logs))
                    }
                    if (state.moduleLogs.isNotBlank()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = BasColors.BgDeep),
                        ) {
                            Text(
                                text = state.moduleLogs,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = BasColors.TextSoft,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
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
    val accentColor = when {
        state.checkingRoot -> BasColors.Accent
        !status.rootGranted -> BasColors.Warning
        status.pendingReboot -> BasColors.Accent2
        state.needsModuleSetup -> BasColors.Warning
        else -> BasColors.Success
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.checkingRoot || state.busyAction) {
                    CircularProgressIndicator(
                        color = BasColors.Accent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.height(22.dp).width(22.dp),
                    )
                } else {
                    Icon(
                        imageVector = when {
                            !status.rootGranted -> Icons.Rounded.Security
                            status.pendingReboot -> Icons.Rounded.RestartAlt
                            state.needsModuleSetup -> Icons.Rounded.Warning
                            else -> Icons.Rounded.CheckCircle
                        },
                        contentDescription = null,
                        tint = accentColor,
                    )
                }
                Text(
                    text = when {
                        state.checkingRoot -> stringResource(R.string.root_checking)
                        !status.rootGranted -> stringResource(R.string.root_not_granted_title)
                        status.pendingReboot -> stringResource(R.string.module_pending_reboot_title)
                        status.legacyDaemonDetected -> stringResource(R.string.module_upgrade_legacy_title)
                        state.needsModuleSetup -> stringResource(R.string.module_not_installed_title)
                        else -> stringResource(R.string.module_ready_title)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = BasColors.Text,
                )
            }

            Text(
                text = when {
                    state.checkingRoot -> stringResource(R.string.root_checking_desc)
                    !status.rootGranted -> stringResource(R.string.root_not_granted_desc)
                    status.pendingReboot -> stringResource(R.string.module_pending_reboot_desc)
                    status.legacyDaemonDetected -> stringResource(R.string.module_upgrade_legacy_desc)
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
                style = MaterialTheme.typography.bodyMedium,
                color = BasColors.TextSoft,
            )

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
