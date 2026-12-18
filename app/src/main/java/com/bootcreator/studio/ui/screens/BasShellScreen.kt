package com.bootcreator.studio.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.bootcreator.studio.R
import com.bootcreator.studio.ui.BasAppViewModel
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.navigation.BasDestination
import com.bootcreator.studio.ui.theme.BasColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BasShellScreen(
    appViewModel: BasAppViewModel = viewModel(),
) {
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BasDestination.STUDIO.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        appViewModel.clearBannerMessage()
    }

    if (state.showRebootDialog) {
        AlertDialog(
            onDismissRequest = appViewModel::dismissRebootDialog,
            containerColor = BasColors.SurfaceRaised,
            title = { Text(stringResource(R.string.reboot_dialog_title), color = BasColors.Text) },
            text = { Text(stringResource(R.string.reboot_dialog_desc), color = BasColors.TextSoft) },
            confirmButton = {
                Button(
                    onClick = appViewModel::rebootDevice,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BasColors.Accent,
                        contentColor = BasColors.BgDeep,
                    ),
                ) {
                    Text(stringResource(R.string.action_reboot_now))
                }
            },
            dismissButton = {
                TextButton(onClick = appViewModel::dismissRebootDialog) {
                    Text(stringResource(R.string.action_reboot_later), color = BasColors.TextSoft)
                }
            },
        )
    }

    Scaffold(
        containerColor = BasColors.Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BasColors.Bg,
                    titleContentColor = BasColors.Text,
                ),
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = BasColors.Surface,
                contentColor = BasColors.Text,
            ) {
                BasDestination.entries.forEach { dest ->
                    NavigationBarItem(
                        selected = currentRoute == dest.route,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = stringResource(dest.labelRes),
                            )
                        },
                        label = { Text(stringResource(dest.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ModuleSetupBanner(
                state = state,
                onInstallModule = appViewModel::installBundledModule,
                onReboot = appViewModel::rebootDevice,
            )
            NavHost(
                navController = navController,
                startDestination = BasDestination.STUDIO.route,
                modifier = Modifier.weight(1f),
            ) {
                composable(BasDestination.STUDIO.route) {
                    PlaceholderTab(
                        title = stringResource(R.string.studio_title),
                        subtitle = stringResource(R.string.studio_subtitle),
                        cardTitle = stringResource(R.string.studio_card_title),
                        cardBody = stringResource(R.string.studio_card_desc),
                    )
                }
                composable(BasDestination.DEVICE.route) {
                    DeviceScreen(
                        state = state,
                        onRequestRoot = appViewModel::requestRootAccess,
                        onInstallModule = appViewModel::installBundledModule,
                        onReboot = appViewModel::rebootDevice,
                        onInstallZip = appViewModel::installZipFromUri,
                        onPullAnimation = appViewModel::pullAnimationToUri,
                        onRescanPaths = appViewModel::rescanPaths,
                        onRestoreDefault = appViewModel::restoreDefaultAnimation,
                        onRefreshLogs = appViewModel::refreshLogs,
                        onStageZip = appViewModel::stageZipFromUri,
                        onStartStagedPreview = appViewModel::startStagedPreview,
                        onStopPreview = appViewModel::stopPreview,
                        onApplyStaged = appViewModel::applyStagedAnimation,
                        onAddStagedToPlaylist = appViewModel::addStagedToPlaylist,
                        onUseStagedNextBoot = {
                            val staged = state.stagedAnimation ?: return@DeviceScreen
                            appViewModel.useNextBoot(
                                sha256 = staged.inspection.sha256,
                                name = staged.name,
                                sourceZip = staged.file,
                                inspection = staged.inspection,
                            )
                        },
                        onQueueStaged = {
                            val staged = state.stagedAnimation ?: return@DeviceScreen
                            appViewModel.addToQueue(
                                sha256 = staged.inspection.sha256,
                                name = staged.name,
                                sourceZip = staged.file,
                                inspection = staged.inspection,
                            )
                        },
                        onDiscardStaged = appViewModel::discardStagedAnimation,
                    )
                }
                composable(BasDestination.LIBRARY.route) {
                    LibraryScreen(
                        state = state,
                        onApplyHistory = appViewModel::applyHistoryEntry,
                        onPreviewHistory = appViewModel::previewHistoryEntry,
                        onDeleteHistory = appViewModel::deleteHistoryEntry,
                        onAddHistoryToPlaylist = appViewModel::addHistoryToPlaylist,
                        onCreatePlaylist = appViewModel::createPlaylist,
                        onRenamePlaylist = appViewModel::renamePlaylist,
                        onDuplicatePlaylist = appViewModel::duplicatePlaylist,
                        onDeletePlaylist = appViewModel::deletePlaylist,
                        onAddZipToPlaylist = appViewModel::addZipToPlaylist,
                        onApplyPlaylistItem = appViewModel::applyPlaylistItem,
                        onPreviewPlaylistItem = appViewModel::previewPlaylistItem,
                        onRemovePlaylistItem = appViewModel::removePlaylistItem,
                        onUseNextBoot = { sha, name -> appViewModel.useNextBoot(sha, name) },
                        onClearOverride = appViewModel::clearNextBootOverride,
                        onAddToQueue = { sha, name -> appViewModel.addToQueue(sha, name) },
                        onRemoveQueueItem = appViewModel::removeQueueItem,
                        onClearQueue = appViewModel::clearQueue,
                        onSaveRotation = appViewModel::saveRotation,
                        onRefreshActivity = appViewModel::refreshBootActivity,
                        onClearActivity = appViewModel::clearBootActivity,
                    )
                }
                composable(BasDestination.SETTINGS.route) {
                    SettingsScreen(
                        state = state,
                        onCheckUpdates = appViewModel::checkForUpdates,
                        onInstallApkUpdate = appViewModel::downloadAndInstallApk,
                        onInstallModuleUpdate = appViewModel::downloadAndFlashModule,
                        onAutoCheckChanged = appViewModel::setAutoCheckUpdates,
                        onRootApkInstallChanged = appViewModel::setPreferRootApkInstall,
                        onLanguageSelected = appViewModel::setLanguage,
                        onRefreshProbe = appViewModel::refreshProbe,
                        onRunSafeMaintenance = appViewModel::runSafeMaintenance,
                        onShareDiagnostics = appViewModel::shareDiagnostics,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleSetupBanner(
    state: BasUiState,
    onInstallModule: () -> Unit,
    onReboot: () -> Unit,
) {
    if (!state.needsModuleSetup && !state.moduleStatus.pendingReboot) return
    val pending = state.moduleStatus.pendingReboot

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceSoft),
        border = BorderStroke(1.dp, if (pending) BasColors.Accent2 else BasColors.Warning),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    text = if (pending) {
                        stringResource(R.string.module_pending_reboot_title)
                    } else {
                        stringResource(R.string.banner_module_setup_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = BasColors.Text,
                )
                Text(
                    text = if (pending) {
                        stringResource(R.string.banner_reboot_short)
                    } else {
                        stringResource(R.string.banner_module_setup_short, state.bundledVersionName)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.Muted,
                )
            }
            Button(
                onClick = if (pending) onReboot else onInstallModule,
                enabled = !state.busyAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (pending) BasColors.Accent2 else BasColors.Accent,
                    contentColor = BasColors.BgDeep,
                ),
            ) {
                Icon(
                    imageVector = if (pending) Icons.Rounded.RestartAlt else Icons.Rounded.Download,
                    contentDescription = null,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (pending) {
                        stringResource(R.string.action_reboot_short)
                    } else {
                        stringResource(R.string.action_install_short)
                    }
                )
            }
        }
    }
}

@Composable
private fun PlaceholderTab(
    title: String,
    subtitle: String,
    cardTitle: String,
    cardBody: String,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = BasColors.Text,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = BasColors.Muted,
            )
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = cardTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = BasColors.Accent,
                )
                Text(
                    text = cardBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BasColors.TextSoft,
                )
            }
        }
    }
}
