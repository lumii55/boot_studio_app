package com.bootcreator.studio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.bootcreator.studio.ui.StudioViewModel
import com.bootcreator.studio.ui.navigation.BasDestination
import com.bootcreator.studio.ui.theme.BasColors

@Composable
fun BasShellScreen(
    appViewModel: BasAppViewModel = viewModel(),
    studioViewModel: StudioViewModel = viewModel(),
) {
    val state by appViewModel.uiState.collectAsStateWithLifecycle()
    val studioState by studioViewModel.uiState.collectAsStateWithLifecycle()

    if (!state.settingsLoaded) {
        Box(modifier = Modifier.fillMaxSize().background(BasColors.Bg))
        return
    }

    if (!state.settings.onboardingCompleted) {
        OnboardingScreen(
            themeMode = state.settings.themeMode,
            dynamicColor = state.settings.dynamicColor,
            rootGranted = state.moduleStatus.rootGranted,
            initialUseRoot = if (state.replayingOnboarding) state.settings.rootModeEnabled else null,
            onThemeModeSelected = appViewModel::setThemeMode,
            onDynamicColorChanged = appViewModel::setDynamicColor,
            onChooseRootMode = appViewModel::chooseOnboardingRootMode,
            onFinish = appViewModel::completeOnboarding,
        )
        return
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: BasDestination.STUDIO.route
    val snackbarHostState = remember { SnackbarHostState() }
    val inActiveEditor = currentRoute == BasDestination.STUDIO.route && studioState.project.sources.isNotEmpty()

    LaunchedEffect(state.bannerMessage) {
        val msg = state.bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        appViewModel.clearBannerMessage()
    }

    LaunchedEffect(studioState.statusMessage) {
        val msg = studioState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        studioViewModel.clearStatusMessage()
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
                        contentColor = BasColors.OnAccent,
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
        bottomBar = {
            AnimatedVisibility(
                visible = !inActiveEditor,
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it },
            ) {
                Column {
                    HorizontalDivider(color = BasColors.Line)
                    NavigationBar(
                        containerColor = BasColors.Surface,
                        contentColor = BasColors.Text,
                        tonalElevation = 0.dp,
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
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BasColors.Accent,
                                    selectedTextColor = BasColors.Accent,
                                    indicatorColor = BasColors.Accent.copy(alpha = 0.16f),
                                    unselectedIconColor = BasColors.Muted,
                                    unselectedTextColor = BasColors.Muted,
                                ),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = if (inActiveEditor) 0.dp else innerPadding.calculateBottomPadding()),
        ) {
            if (!inActiveEditor) {
                ModuleSetupBanner(
                    state = state,
                    onInstallModule = appViewModel::installBundledModule,
                    onReboot = appViewModel::rebootDevice,
                )
            }
            NavHost(
                navController = navController,
                startDestination = BasDestination.STUDIO.route,
                modifier = Modifier.weight(1f),
            ) {
                composable(BasDestination.STUDIO.route) {
                    StudioScreen(
                        studioState = studioState,
                        appState = state,
                        studioViewModel = studioViewModel,
                        onApplyBuiltZip = appViewModel::applyBuiltZipFile,
                        onTestBuiltZip = appViewModel::testBuiltZipFile,
                        onPullFromPhone = {
                            appViewModel.pullAnimationForStudio(preferStockBackup = false) { file, label ->
                                studioViewModel.importLocalFile(
                                    file = file,
                                    displayName = label,
                                    replaceExisting = true,
                                    deleteSourceAfterCopy = true,
                                )
                            }
                        },
                        onSaveCustomProfile = appViewModel::saveCustomProfile,
                        onDeleteCustomProfile = appViewModel::deleteCustomProfile,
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
                        onPullToStudio = { preferStock ->
                            appViewModel.pullAnimationForStudio(preferStock) { file, label ->
                                studioViewModel.importLocalFile(
                                    file = file,
                                    displayName = label,
                                    replaceExisting = true,
                                    deleteSourceAfterCopy = true,
                                )
                                navController.navigate(BasDestination.STUDIO.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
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
                        onToggleCompatBindMode = appViewModel::setCompatBindMode,
                    )
                }
                composable(BasDestination.LIBRARY.route) {
                    LibraryScreen(
                        state = state,
                        onApplyHistory = appViewModel::applyHistoryEntry,
                        onPreviewHistory = appViewModel::previewHistoryEntry,
                        onDeleteHistory = appViewModel::deleteHistoryEntry,
                        onAddHistoryToPlaylist = appViewModel::addHistoryToPlaylist,
                        onOpenHistoryInStudio = { entry ->
                            val file = java.io.File(entry.filePath)
                            if (file.isFile) {
                                studioViewModel.importLocalFile(file, "${entry.name}.zip", replaceExisting = true)
                                navController.navigate(BasDestination.STUDIO.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        onCreatePlaylist = appViewModel::createPlaylist,
                        onRenamePlaylist = appViewModel::renamePlaylist,
                        onDuplicatePlaylist = appViewModel::duplicatePlaylist,
                        onDeletePlaylist = appViewModel::deletePlaylist,
                        onAddZipToPlaylist = appViewModel::addZipToPlaylist,
                        onApplyPlaylistItem = appViewModel::applyPlaylistItem,
                        onPreviewPlaylistItem = appViewModel::previewPlaylistItem,
                        onOpenPlaylistItemInStudio = { item ->
                            val file = appViewModel.resolvePlaylistItemFile(item)
                            if (file != null) {
                                studioViewModel.importLocalFile(file, "${item.name}.zip", replaceExisting = true)
                                navController.navigate(BasDestination.STUDIO.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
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
                        onThemeModeSelected = appViewModel::setThemeMode,
                        onDynamicColorChanged = appViewModel::setDynamicColor,
                        onLanguageSelected = appViewModel::setLanguage,
                        onRefreshProbe = appViewModel::refreshProbe,
                        onRunSafeMaintenance = appViewModel::runSafeMaintenance,
                        onShareDiagnostics = appViewModel::shareDiagnostics,
                        onReplayOnboarding = appViewModel::replayOnboarding,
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
    val isUpdate = state.moduleStatus.installed && !pending

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(com.bootcreator.studio.ui.theme.BasRadius.Md),
        colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceSoft),
        border = BorderStroke(
            1.dp,
            when {
                pending -> BasColors.Accent2
                isUpdate -> BasColors.Accent
                else -> BasColors.Warning
            },
        ),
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
                    text = when {
                        pending -> stringResource(R.string.module_pending_reboot_title)
                        isUpdate -> stringResource(R.string.banner_module_update_title)
                        else -> stringResource(R.string.banner_module_setup_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = BasColors.Text,
                )
                Text(
                    text = when {
                        pending -> stringResource(R.string.banner_reboot_short)
                        isUpdate -> stringResource(
                            R.string.banner_module_update_short,
                            state.moduleStatus.installedVersion ?: "v2",
                            state.bundledVersionName,
                        )
                        else -> stringResource(R.string.banner_module_setup_short, state.bundledVersionName)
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
                    contentColor = if (pending) BasColors.OnAccent2 else BasColors.OnAccent,
                ),
            ) {
                Icon(
                    imageVector = if (pending) Icons.Rounded.RestartAlt else Icons.Rounded.Download,
                    contentDescription = null,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    when {
                        pending -> stringResource(R.string.action_reboot_short)
                        isUpdate -> stringResource(R.string.action_update_short)
                        else -> stringResource(R.string.action_install_short)
                    }
                )
            }
        }
    }
}
