package com.bootcreator.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.bootcreator.studio.R
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.theme.BasColors

@Composable
fun DeviceScreen(
    state: BasUiState,
    onRequestRoot: () -> Unit,
    onInstallModule: () -> Unit,
    onReboot: () -> Unit,
    onRescanPaths: () -> Unit,
    onRestoreDefault: () -> Unit,
    onRefreshLogs: () -> Unit,
) {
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

        if (state.moduleStatus.rootGranted && state.moduleStatus.installed && !state.moduleStatus.pendingReboot) {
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

            Text(
                text = stringResource(
                    R.string.device_module_bundled,
                    state.bundledVersionName,
                    state.bundledVersionCode,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = BasColors.Muted,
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
