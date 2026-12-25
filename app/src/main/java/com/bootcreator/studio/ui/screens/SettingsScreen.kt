package com.bootcreator.studio.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.net.URLEncoder
import com.bootcreator.studio.BuildConfig
import com.bootcreator.studio.R
import com.bootcreator.studio.core.data.BasAppSettings
import com.bootcreator.studio.core.updater.ApkReleaseInfo
import com.bootcreator.studio.core.updater.ModuleReleaseInfo
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.UpdateUiState
import com.bootcreator.studio.ui.components.StatusPill
import com.bootcreator.studio.ui.components.formatKilobytes
import com.bootcreator.studio.ui.theme.BasColors
import com.bootcreator.studio.ui.theme.BasRadius
import com.bootcreator.studio.ui.theme.isDynamicColorSupported

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: BasUiState,
    onCheckUpdates: () -> Unit,
    onInstallApkUpdate: (ApkReleaseInfo) -> Unit,
    onInstallModuleUpdate: (ModuleReleaseInfo) -> Unit,
    onAutoCheckChanged: (Boolean) -> Unit,
    onRootApkInstallChanged: (Boolean) -> Unit,
    onThemeModeSelected: (String) -> Unit,
    onDynamicColorChanged: (Boolean) -> Unit,
    onLanguageSelected: (String) -> Unit,
    onRefreshProbe: () -> Unit,
    onRunSafeMaintenance: () -> Unit,
    onShareDiagnostics: () -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    var showGuideDialog by remember { mutableStateOf(false) }

    if (showGuideDialog) {
        AlertDialog(
            onDismissRequest = { showGuideDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.guide_dialog_title), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(stringResource(R.string.guide_step1_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.guide_step1_desc), style = MaterialTheme.typography.bodySmall, color = BasColors.TextSoft)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(stringResource(R.string.guide_step2_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.guide_step2_desc), style = MaterialTheme.typography.bodySmall, color = BasColors.TextSoft)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(stringResource(R.string.guide_step3_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.guide_step3_desc), style = MaterialTheme.typography.bodySmall, color = BasColors.TextSoft)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(stringResource(R.string.guide_step4_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.guide_step4_desc), style = MaterialTheme.typography.bodySmall, color = BasColors.TextSoft)
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuideDialog = false }) {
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
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = BasColors.Text,
            )
            Text(
                text = stringResource(R.string.settings_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = BasColors.Muted,
            )
        }

        UpdaterCard(
            state = state,
            onCheckUpdates = onCheckUpdates,
            onInstallApkUpdate = onInstallApkUpdate,
            onInstallModuleUpdate = onInstallModuleUpdate,
        )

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
                SectionHeaderRow(Icons.Rounded.Palette, stringResource(R.string.settings_appearance_title), BasColors.Accent)
                Text(
                    text = stringResource(R.string.settings_theme_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = BasColors.TextSoft,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        BasAppSettings.THEME_SYSTEM to stringResource(R.string.theme_system),
                        BasAppSettings.THEME_LIGHT to stringResource(R.string.theme_light),
                        BasAppSettings.THEME_DARK to stringResource(R.string.theme_dark),
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.settings.themeMode == mode,
                            onClick = { onThemeModeSelected(mode) },
                            label = { Text(label) },
                        )
                    }
                }
                if (isDynamicColorSupported()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_dynamic_color_title),
                        subtitle = stringResource(R.string.settings_dynamic_color_desc),
                        checked = state.settings.dynamicColor,
                        onCheckedChange = onDynamicColorChanged,
                    )
                }
            }
        }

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
                SectionHeaderRow(Icons.Rounded.Tune, stringResource(R.string.settings_preferences_title), BasColors.Accent2)
                SettingToggleRow(
                    title = stringResource(R.string.settings_auto_check_title),
                    subtitle = stringResource(R.string.settings_auto_check_desc),
                    checked = state.settings.autoCheckUpdates,
                    onCheckedChange = onAutoCheckChanged,
                )
                if (state.moduleStatus.rootGranted) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SettingToggleRow(
                        title = stringResource(R.string.settings_root_install_title),
                        subtitle = stringResource(R.string.settings_root_install_desc),
                        checked = state.settings.preferRootApkInstall,
                        onCheckedChange = onRootApkInstallChanged,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                SectionHeaderRow(Icons.Rounded.Language, stringResource(R.string.settings_language_title), BasColors.Accent)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "" to stringResource(R.string.lang_system),
                        "en" to "English",
                        "pt-BR" to "Português",
                        "es" to "Español",
                        "fr" to "Français",
                        "de" to "Deutsch",
                        "it" to "Italiano",
                        "ja" to "日本語",
                        "zh-CN" to "简体中文",
                    ).forEach { (tag, label) ->
                        FilterChip(
                            selected = state.settings.languageTag == tag,
                            onClick = { onLanguageSelected(tag) },
                            label = { Text(label) },
                        )
                    }
                }
            }
        }

        val context = LocalContext.current

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BasRadius.Lg),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SectionHeaderRow(Icons.AutoMirrored.Rounded.HelpOutline, stringResource(R.string.settings_help_title), BasColors.Accent)
                Text(
                    text = stringResource(R.string.settings_help_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.Muted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showGuideDialog = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_open_guide))
                    }
                    OutlinedButton(
                        onClick = onReplayOnboarding,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.Replay, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_replay_intro))
                    }
                }
                OutlinedButton(
                    onClick = {
                        val issueBody = buildString {
                            appendLine("### Describe the issue")
                            appendLine()
                            appendLine("### Device & App Info")
                            appendLine("- App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
                            appendLine("- Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                            appendLine("- Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                            appendLine("- Root mode: ${state.moduleStatus.rootGranted} (${state.moduleStatus.rootManager.displayName})")
                            appendLine("- Module: ${state.moduleStatus.installedVersion ?: "not installed"}")
                        }
                        val encodedBody = runCatching { URLEncoder.encode(issueBody, "UTF-8") }.getOrDefault("")
                        val url = "https://github.com/lumii55/boot_studio_module/issues/new?body=$encodedBody"
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.BugReport, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.settings_report_issue))
                }
            }
        }

        val probe = state.deviceProbe
        if (probe != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BasRadius.Lg),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        SectionHeaderRow(Icons.Rounded.PhoneAndroid, stringResource(R.string.probe_title), BasColors.Accent)
                        IconButton(onClick = onRefreshProbe, enabled = !state.busyAction) {
                            Icon(
                                Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (probe.qmgDetected) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = BasColors.Warning)
                            Text(
                                text = stringResource(R.string.probe_qmg_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = BasColors.Warning,
                            )
                        }
                    }

                    Text(
                        text = "${probe.brand} ${probe.model} · Android ${probe.androidVersion} (SDK ${probe.sdkInt})${if (probe.slot.isNotBlank()) " · Slot ${probe.slot}" else ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BasColors.TextSoft,
                    )
                    Text(
                        text = stringResource(
                            R.string.probe_resolution_line,
                            probe.resolution.ifBlank { "—" },
                            probe.targets.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.Muted,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusPill(
                            text = if (probe.audioWavMarker || probe.audioConfMarker) {
                                stringResource(R.string.probe_audio_supported)
                            } else {
                                stringResource(R.string.probe_audio_unknown)
                            },
                            color = if (probe.audioWavMarker || probe.audioConfMarker) BasColors.Success else BasColors.Muted,
                        )
                        StatusPill(
                            text = if (probe.globalMountAccess) {
                                stringResource(R.string.probe_preview_supported)
                            } else {
                                stringResource(R.string.probe_preview_unavailable)
                            },
                            color = if (probe.globalMountAccess) BasColors.Accent else BasColors.Warning,
                        )
                        StatusPill(
                            text = if (probe.customApplied) {
                                stringResource(R.string.probe_custom_active)
                            } else {
                                stringResource(R.string.probe_stock_active)
                            },
                            color = if (probe.customApplied) BasColors.Accent2 else BasColors.TextSoft,
                        )
                    }

                    if (probe.targets.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text(
                            text = stringResource(R.string.probe_targets_title),
                            style = MaterialTheme.typography.labelLarge,
                            color = BasColors.TextSoft,
                        )
                        probe.targets.forEach { t ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(t.path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (t.globalPresent) StatusPill(stringResource(R.string.probe_pill_system), BasColors.Success)
                                    if (t.moduleOverlay) StatusPill(stringResource(R.string.probe_pill_overlay), BasColors.Accent)
                                    if (t.stockBackup) StatusPill(stringResource(R.string.probe_pill_backup), BasColors.Accent2)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    SectionHeaderRow(Icons.Rounded.HealthAndSafety, stringResource(R.string.health_title), BasColors.Success)
                    if (probe.pathEnvStatus == "changed") {
                        Text(
                            text = stringResource(R.string.health_path_changed_warning),
                            style = MaterialTheme.typography.bodySmall,
                            color = BasColors.Warning,
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.health_storage_summary,
                            formatKilobytes(probe.totalKb),
                            formatKilobytes(probe.backupKb),
                            formatKilobytes(probe.objectsKb),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.TextSoft,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRunSafeMaintenance,
                            enabled = !state.busyAction,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.CleaningServices, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.health_cleanup))
                        }
                        OutlinedButton(
                            onClick = onShareDiagnostics,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.health_export))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun UpdaterCard(
    state: BasUiState,
    onCheckUpdates: () -> Unit,
    onInstallApkUpdate: (ApkReleaseInfo) -> Unit,
    onInstallModuleUpdate: (ModuleReleaseInfo) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BasRadius.Lg),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionHeaderRow(Icons.Rounded.SystemUpdate, stringResource(R.string.updater_title), BasColors.Accent)
            Text(
                text = stringResource(R.string.settings_offline_note),
                style = MaterialTheme.typography.bodySmall,
                color = BasColors.Muted,
            )
            Text(
                text = stringResource(
                    R.string.updater_versions_line,
                    BuildConfig.VERSION_NAME,
                    state.moduleStatus.installedVersion ?: state.bundledVersionName,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = BasColors.TextSoft,
            )

            when (val u = state.updateState) {
                UpdateUiState.Idle -> Unit
                UpdateUiState.Checking -> {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = BasColors.Accent)
                }
                UpdateUiState.UpToDate -> {
                    Text(
                        text = stringResource(R.string.updater_up_to_date),
                        style = MaterialTheme.typography.bodyMedium,
                        color = BasColors.Success,
                    )
                }
                is UpdateUiState.Downloading -> {
                    Text(
                        text = "${u.label} (${(u.progress * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.Accent,
                    )
                    LinearProgressIndicator(
                        progress = { u.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = BasColors.Accent,
                    )
                }
                is UpdateUiState.Error -> {
                    Text(
                        text = u.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.Danger,
                    )
                }
                is UpdateUiState.Available -> {
                    u.apkUpdate?.let { apk ->
                        Button(
                            onClick = { onInstallApkUpdate(apk) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BasColors.Accent,
                                contentColor = BasColors.OnAccent,
                            ),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.updater_download_apk, apk.versionName))
                        }
                        if (apk.changelog.isNotBlank()) {
                            Text(apk.changelog, style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
                        }
                    }
                    u.moduleUpdate?.let { mod ->
                        OutlinedButton(
                            onClick = { onInstallModuleUpdate(mod) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.updater_download_module, mod.versionName))
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onCheckUpdates,
                enabled = state.updateState !is UpdateUiState.Checking && state.updateState !is UpdateUiState.Downloading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.updater_check_now))
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = BasColors.Text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
