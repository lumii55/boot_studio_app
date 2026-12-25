package com.bootcreator.studio.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootcreator.studio.R
import com.bootcreator.studio.core.archive.CompatibilityDiagnostic
import com.bootcreator.studio.core.archive.DiagnosticSeverity
import com.bootcreator.studio.core.data.CustomExportProfile
import com.bootcreator.studio.core.data.SavedProjectEntity
import com.bootcreator.studio.core.media.AudioFadeCurve
import com.bootcreator.studio.core.media.CompositionLayerKind
import com.bootcreator.studio.core.media.FrameCompositor
import com.bootcreator.studio.core.media.FramingMode
import com.bootcreator.studio.core.media.KeyframeEasing
import com.bootcreator.studio.core.media.LayerFontFamily
import com.bootcreator.studio.core.media.LayerTextAlign
import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.PartAudioMode
import com.bootcreator.studio.core.media.SourceMediaType
import com.bootcreator.studio.ui.AudioSection
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.MarkerSlot
import com.bootcreator.studio.ui.StudioUiState
import com.bootcreator.studio.ui.StudioViewModel
import com.bootcreator.studio.ui.components.BootSimulatorDialog
import com.bootcreator.studio.ui.components.CapCutTimeline
import com.bootcreator.studio.ui.components.MetaLine
import com.bootcreator.studio.ui.components.StudioPreviewStage
import com.bootcreator.studio.ui.components.formatBytes
import com.bootcreator.studio.ui.theme.BasColors
import com.bootcreator.studio.ui.theme.BasRadius
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class EditorTool {
    SOURCES,
    LAYERS,
    FRAMING,
    AUDIO,
    PARTS,
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun StudioScreen(
    studioState: StudioUiState,
    appState: BasUiState,
    studioViewModel: StudioViewModel,
    onApplyBuiltZip: (File, String) -> Unit,
    onTestBuiltZip: (File, String) -> Unit,
    onPullFromPhone: () -> Unit,
    onSaveCustomProfile: (CustomExportProfile) -> Unit,
    onDeleteCustomProfile: (String) -> Unit,
) {
    var activeTool by remember { mutableStateOf<EditorTool?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showBootSimulator by remember { mutableStateOf(false) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var textDraft by remember { mutableStateOf("") }
    var pendingAudioSection by remember { mutableStateOf(AudioSection.LOOP) }
    var pendingPartAudioId by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(appState.deviceProbe) {
        studioViewModel.updateDeviceHints(
            resolution = appState.deviceProbe?.resolution,
            qmgDetected = appState.deviceProbe?.qmgDetected == true,
        )
    }

    val mediaPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) studioViewModel.importMediaUris(uris)
    }

    val overlayImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) studioViewModel.addImageLayerFromUri(uri)
    }

    val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val partId = pendingPartAudioId
            if (partId != null) {
                pendingPartAudioId = null
                studioViewModel.attachPartAudioUri(partId, uri)
            } else {
                studioViewModel.attachSectionAudioUri(pendingAudioSection, uri)
            }
        }
    }

    val openProjectPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) studioViewModel.openBasProjectFromUri(uri)
    }

    val saveProjectPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) studioViewModel.saveBasProjectToUri(uri)
    }

    val exportZipPicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) studioViewModel.exportBootAnimationToUri(uri, asFlashableModule = false)
    }

    val exportModulePicker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) studioViewModel.exportBootAnimationToUri(uri, asFlashableModule = true)
    }

    val exportMp4Picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) { uri ->
        if (uri != null) studioViewModel.exportMp4VideoToUri(uri)
    }

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.studio_add_text), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    label = { Text(stringResource(R.string.studio_text_hint)) },
                    singleLine = false,
                    maxLines = 3,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        studioViewModel.addTextLayer(textDraft)
                        textDraft = ""
                        showAddTextDialog = false
                    },
                    enabled = textDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(stringResource(R.string.action_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.studio_exit_title), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.studio_exit_desc), color = BasColors.TextSoft) },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        activeTool = null
                        studioViewModel.newProject()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(stringResource(R.string.studio_exit_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    val project = studioState.project

    if (project.sources.isEmpty()) {
        StudioHomeView(
            studioState = studioState,
            moduleReady = appState.moduleReady,
            onCreateNew = { mediaPicker.launch(arrayOf("video/*", "image/*", "application/zip")) },
            onOpenProject = { openProjectPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
            onPullFromPhone = onPullFromPhone,
            onOpenRecent = studioViewModel::openRecentProject,
            onDeleteRecent = studioViewModel::deleteRecentProject,
        )
        return
    }

    BackHandler(enabled = true) {
        if (activeTool != null) {
            activeTool = null
        } else {
            showExitConfirm = true
        }
    }

    if (showBootSimulator) {
        val simParts = remember(project) { studioViewModel.resolveSimulationParts() }
        BootSimulatorDialog(
            project = project,
            parts = simParts,
            onDismiss = { showBootSimulator = false },
        )
    }

    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            ExportOutputSheetContent(
                studioState = studioState,
                appState = appState,
                studioViewModel = studioViewModel,
                onApplyBuiltZip = { file, name ->
                    showExportSheet = false
                    onApplyBuiltZip(file, name)
                },
                onTestBuiltZip = { file, name ->
                    showExportSheet = false
                    onTestBuiltZip(file, name)
                },
                onExportZip = {
                    exportZipPicker.launch("${project.output.name.ifBlank { "bootanimation" }}.zip")
                },
                onExportModule = {
                    exportModulePicker.launch("${project.output.name.ifBlank { "bootanimation" }}_module.zip")
                },
                onExportMp4 = {
                    exportMp4Picker.launch("${project.output.name.ifBlank { "bootanimation" }}.mp4")
                },
                onSaveCustomProfile = onSaveCustomProfile,
                onDeleteCustomProfile = onDeleteCustomProfile,
            )
        }
    }

    val activePartBg = remember(project.advancedPartsEnabled, project.parts, studioState.playheadSec) {
        val activePart = if (project.advancedPartsEnabled) {
            project.parts.firstOrNull { studioState.playheadSec in it.startSec..it.endSec }
        } else null
        Color(FrameCompositor.parseBackgroundHex(activePart?.backgroundHex))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                IconButton(
                    onClick = {
                        activeTool = null
                        showExitConfirm = true
                    },
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.output.name.ifBlank { project.projectName },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    MetaLine("${project.output.width}×${project.output.height} · ${project.output.fps} FPS · ~${formatBytes(studioState.estimate.estimatedSizeBytes)}")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = studioViewModel::undo,
                    enabled = studioState.canUndo,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = stringResource(R.string.cd_undo),
                        tint = if (studioState.canUndo) BasColors.TextSoft else BasColors.Muted.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = studioViewModel::redo,
                    enabled = studioState.canRedo,
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = stringResource(R.string.cd_redo),
                        tint = if (studioState.canRedo) BasColors.TextSoft else BasColors.Muted.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = { saveProjectPicker.launch("${project.output.name.ifBlank { "project" }}.basproject") },
                    enabled = !studioState.busy,
                ) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = stringResource(R.string.cd_save_project),
                        tint = BasColors.TextSoft,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Button(
                    onClick = { showExportSheet = true },
                    enabled = !studioState.busy,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.padding(end = 6.dp).heightIn(min = 40.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.studio_export_action),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        val exportProg = studioState.exportProgress
        if (exportProg != null) {
            LinearProgressIndicator(
                progress = { exportProg.fraction },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        } else if (studioState.busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudioPreviewStage(
                sources = project.sources,
                playheadSec = studioState.playheadSec,
                totalDurationSec = project.totalDurationSec,
                isPlaying = studioState.isPlaying,
                muted = studioState.muted,
                outputWidth = project.output.width,
                outputHeight = project.output.height,
                framingMode = project.output.framingMode,
                focusX = project.output.focusX,
                focusY = project.output.focusY,
                layers = project.layers,
                selectedLayerId = studioState.selectedLayerId,
                fallbackBitmap = studioState.fallbackBitmap,
                onPlaybackTick = studioViewModel::onHardwarePlaybackTick,
                onPlaybackEnded = studioViewModel::stopPlayback,
                onDragPreview = studioViewModel::dragPreview,
                backgroundColor = activePartBg,
                onDragStart = studioViewModel::recordUndoCheckpoint,
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.78f))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Text(
                    text = if (studioState.selectedLayerId != null) {
                        stringResource(R.string.studio_drag_layer_hint)
                    } else {
                        stringResource(R.string.studio_drag_focus_hint)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = BasColors.TextSoft,
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = BasRadius.Lg, topEnd = BasRadius.Lg),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = studioViewModel::toggleMuted) {
                            Icon(
                                imageVector = if (studioState.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = stringResource(if (studioState.muted) R.string.cd_unmute else R.string.cd_mute),
                                tint = BasColors.TextSoft,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = studioViewModel::resetFocus) {
                            Icon(
                                Icons.Rounded.CenterFocusStrong,
                                contentDescription = stringResource(R.string.cd_reset_focus),
                                tint = BasColors.TextSoft,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                studioViewModel.stopPlayback()
                                showBootSimulator = true
                            },
                        ) {
                            Icon(
                                Icons.Rounded.PlayCircle,
                                contentDescription = stringResource(R.string.sim_title),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    val playLabel = stringResource(if (studioState.isPlaying) R.string.action_pause else R.string.action_play)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(BasColors.Accent, BasColors.Accent2)
                                )
                            )
                            .semantics { contentDescription = playLabel }
                            .clickable(role = Role.Button, onClick = studioViewModel::togglePlayback),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (studioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = BasColors.OnAccent,
                            modifier = Modifier.size(26.dp),
                        )
                    }

                    Surface(
                        onClick = { showExportSheet = true },
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = "${project.output.format.name} · ${project.output.fps} FPS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                CapCutTimeline(
                    filmstrip = studioState.filmstrip,
                    playheadSec = studioState.playheadSec,
                    totalDurationSec = project.totalDurationSec,
                    markers = project.markers,
                    showSimpleMarkers = !project.advancedPartsEnabled,
                    onScrubStart = studioViewModel::onScrubStart,
                    onSeekTo = studioViewModel::seekTo,
                )

                AnimatedVisibility(
                    visible = activeTool == null && !project.advancedPartsEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val m = project.markers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CompactMarkerChip(
                            label = "1 ${stringResource(R.string.sim_phase_intro)}",
                            timeSec = m.introStart,
                            color = BasColors.Accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                studioViewModel.markSection(MarkerSlot.INTRO_START)
                            },
                        )
                        CompactMarkerChip(
                            label = "2 ${stringResource(R.string.sim_phase_loop)}",
                            timeSec = m.loopStart,
                            color = BasColors.Success,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                studioViewModel.markSection(MarkerSlot.LOOP_START)
                            },
                        )
                        CompactMarkerChip(
                            label = "3 ${stringResource(R.string.marker_loop_end)}",
                            timeSec = m.loopEnd,
                            color = BasColors.Warning,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                studioViewModel.markSection(MarkerSlot.LOOP_END)
                            },
                        )
                        CompactMarkerChip(
                            label = "4 ${stringResource(R.string.sim_phase_outro)}",
                            timeSec = m.outroEnd,
                            color = BasColors.Danger,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                studioViewModel.markSection(MarkerSlot.OUTRO_END)
                            },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = activeTool != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    val currentTool = activeTool
                    if (currentTool != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(BasRadius.Md))
                                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = when (currentTool) {
                                        EditorTool.SOURCES -> stringResource(R.string.studio_master_sequence)
                                        EditorTool.LAYERS -> stringResource(R.string.tool_layers)
                                        EditorTool.FRAMING -> stringResource(R.string.studio_framing)
                                        EditorTool.AUDIO -> stringResource(R.string.tool_audio)
                                        EditorTool.PARTS -> stringResource(R.string.tool_parts)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                IconButton(onClick = { activeTool = null }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_panel),
                                        tint = BasColors.Muted,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                when (currentTool) {
                                    EditorTool.SOURCES -> {
                                        project.sources.forEachIndexed { idx, src ->
                                            val typeLabel = when (src.type) {
                                                SourceMediaType.VIDEO -> stringResource(R.string.source_type_video)
                                                SourceMediaType.GIF -> stringResource(R.string.source_type_gif)
                                                SourceMediaType.IMAGE -> stringResource(R.string.source_type_image)
                                                SourceMediaType.BOOTANIMATION_ZIP -> stringResource(R.string.source_type_zip)
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(BasRadius.Md))
                                                    .background(MaterialTheme.colorScheme.surface)
                                                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${idx + 1}. ${src.name}",
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    MetaLine("$typeLabel · ${src.width}×${src.height} · ${String.format(Locale.US, "%.1fs", src.durationSec)}")
                                                }
                                                IconButton(onClick = { studioViewModel.moveSource(idx, -1) }, enabled = idx > 0) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.cd_move_up), modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { studioViewModel.moveSource(idx, 1) }, enabled = idx < project.sources.lastIndex) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(R.string.cd_move_down), modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { studioViewModel.removeSource(src.id) }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { mediaPicker.launch(arrayOf("video/*", "image/*", "application/zip")) },
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.studio_add_more_sources))
                                        }
                                    }

                                    EditorTool.LAYERS -> {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    textDraft = ""
                                                    showAddTextDialog = true
                                                },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.TextFields, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.studio_add_text))
                                            }
                                            OutlinedButton(
                                                onClick = { overlayImagePicker.launch(arrayOf("image/*")) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(stringResource(R.string.studio_add_image))
                                            }
                                        }
                                        if (project.layers.isEmpty()) {
                                            Text(stringResource(R.string.studio_layers_empty), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
                                        } else {
                                            val palette = listOf(
                                                0xFFFFFFFF.toInt() to R.string.cd_color_white,
                                                0xFF6FE3F4.toInt() to R.string.cd_color_cyan,
                                                0xFF67DEA3.toInt() to R.string.cd_color_green,
                                                0xFFFFBD70.toInt() to R.string.cd_color_amber,
                                                0xFFFF7389.toInt() to R.string.cd_color_rose,
                                                0xFF8EA3FF.toInt() to R.string.cd_color_lavender,
                                                0xFF000000.toInt() to R.string.cd_color_black,
                                            )
                                            project.layers.forEachIndexed { idx, layer ->
                                                val isSelected = studioState.selectedLayerId == layer.id
                                                var dragUndoCaptured by remember(layer.id) { mutableStateOf(false) }
                                                Surface(
                                                    shape = RoundedCornerShape(BasRadius.Md),
                                                    color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            TextButton(
                                                                onClick = { studioViewModel.selectLayer(if (isSelected) null else layer.id) },
                                                                modifier = Modifier.weight(1f),
                                                            ) {
                                                                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(Modifier.width(6.dp))
                                                                Text(
                                                                    text = if (layer.kind == CompositionLayerKind.TEXT) layer.text else layer.label,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f, fill = false),
                                                                )
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                IconButton(
                                                                    onClick = { studioViewModel.moveLayer(layer.id, -1) },
                                                                    enabled = idx > 0,
                                                                ) {
                                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.cd_move_up), modifier = Modifier.size(18.dp))
                                                                }
                                                                IconButton(
                                                                    onClick = { studioViewModel.moveLayer(layer.id, 1) },
                                                                    enabled = idx < project.layers.lastIndex,
                                                                ) {
                                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(R.string.cd_move_down), modifier = Modifier.size(18.dp))
                                                                }
                                                                Switch(
                                                                    checked = layer.visible,
                                                                    onCheckedChange = { studioViewModel.updateLayer(layer.copy(visible = it)) },
                                                                )
                                                                IconButton(onClick = { studioViewModel.removeLayer(layer.id) }) {
                                                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger)
                                                                }
                                                            }
                                                        }
                                                        if (isSelected) {
                                                            if (layer.kind == CompositionLayerKind.TEXT) {
                                                                OutlinedTextField(
                                                                    value = layer.text,
                                                                    onValueChange = { studioViewModel.updateLayer(layer.copy(text = it, label = it.take(20))) },
                                                                    label = { Text(stringResource(R.string.studio_text_hint)) },
                                                                    singleLine = false,
                                                                    maxLines = 3,
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                )
                                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    listOf(
                                                                        LayerFontFamily.FREDOKA to "Fredoka",
                                                                        LayerFontFamily.SANS to stringResource(R.string.font_sans),
                                                                        LayerFontFamily.SERIF to stringResource(R.string.font_serif),
                                                                        LayerFontFamily.MONO to stringResource(R.string.font_mono),
                                                                    ).forEach { (family, label) ->
                                                                        FilterChip(
                                                                            selected = layer.fontFamily == family,
                                                                            onClick = { studioViewModel.updateLayer(layer.copy(fontFamily = family)) },
                                                                            label = { Text(label) },
                                                                        )
                                                                    }
                                                                }
                                                                Row(
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    FilterChip(
                                                                        selected = layer.bold,
                                                                        onClick = { studioViewModel.updateLayer(layer.copy(bold = !layer.bold)) },
                                                                        label = { Icon(Icons.Rounded.FormatBold, contentDescription = stringResource(R.string.layer_bold), modifier = Modifier.size(18.dp)) },
                                                                    )
                                                                    listOf(
                                                                        Triple(LayerTextAlign.LEFT, Icons.AutoMirrored.Rounded.FormatAlignLeft, R.string.cd_align_left),
                                                                        Triple(LayerTextAlign.CENTER, Icons.Rounded.FormatAlignCenter, R.string.cd_align_center),
                                                                        Triple(LayerTextAlign.RIGHT, Icons.AutoMirrored.Rounded.FormatAlignRight, R.string.cd_align_right),
                                                                    ).forEach { (align, alignIcon, alignCdRes) ->
                                                                        FilterChip(
                                                                            selected = layer.textAlign == align,
                                                                            onClick = { studioViewModel.updateLayer(layer.copy(textAlign = align)) },
                                                                            label = { Icon(alignIcon, contentDescription = stringResource(alignCdRes), modifier = Modifier.size(18.dp)) },
                                                                        )
                                                                    }
                                                                }
                                                                Text(
                                                                    stringResource(R.string.layer_font_size_label, layer.fontSizeSp.roundToInt()),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = BasColors.Muted,
                                                                )
                                                                Slider(
                                                                    value = layer.fontSizeSp.coerceIn(16f, 120f),
                                                                    onValueChange = { size ->
                                                                        if (!dragUndoCaptured) {
                                                                            studioViewModel.recordUndoCheckpoint()
                                                                            dragUndoCaptured = true
                                                                        }
                                                                        studioViewModel.updateLayer(layer.copy(fontSizeSp = size), recordUndo = false)
                                                                    },
                                                                    onValueChangeFinished = { dragUndoCaptured = false },
                                                                    valueRange = 16f..120f,
                                                                )
                                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    palette.forEach { (argb, nameRes) ->
                                                                        val colorName = stringResource(nameRes)
                                                                        val chosen = layer.colorArgb == argb
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(40.dp)
                                                                                .clip(CircleShape)
                                                                                .semantics {
                                                                                    contentDescription = colorName
                                                                                    selected = chosen
                                                                                }
                                                                                .clickable(role = Role.Button) {
                                                                                    studioViewModel.updateLayer(layer.copy(colorArgb = argb))
                                                                                },
                                                                            contentAlignment = Alignment.Center,
                                                                        ) {
                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .size(30.dp)
                                                                                    .clip(CircleShape)
                                                                                    .background(Color(argb))
                                                                                    .border(
                                                                                        width = if (chosen) 2.dp else 1.dp,
                                                                                        color = if (chosen) BasColors.Accent else BasColors.Line,
                                                                                        shape = CircleShape,
                                                                                    ),
                                                                                contentAlignment = Alignment.Center,
                                                                            ) {
                                                                                if (chosen) {
                                                                                    Icon(
                                                                                        Icons.Rounded.Check,
                                                                                        contentDescription = null,
                                                                                        tint = if (argb == 0xFF000000.toInt()) Color.White else Color(0xFF0A0F18),
                                                                                        modifier = Modifier.size(16.dp),
                                                                                    )
                                                                                }
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            val eval = layer.evaluateAt(studioState.playheadSec)
                                                            Text(
                                                                stringResource(R.string.layer_scale_label, String.format(Locale.US, "%.1fx", eval.scale)),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = eval.scale.coerceIn(0.3f, 3.0f),
                                                                onValueChange = {
                                                                    if (!dragUndoCaptured) {
                                                                        studioViewModel.recordUndoCheckpoint()
                                                                        dragUndoCaptured = true
                                                                    }
                                                                    studioViewModel.updateLayerTransform(layer.id, scale = it)
                                                                },
                                                                onValueChangeFinished = { dragUndoCaptured = false },
                                                                valueRange = 0.3f..3.0f,
                                                            )
                                                            Text(
                                                                stringResource(R.string.layer_rotation_label, eval.rotationDeg.roundToInt()),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = eval.rotationDeg.coerceIn(-360f, 360f),
                                                                onValueChange = {
                                                                    if (!dragUndoCaptured) {
                                                                        studioViewModel.recordUndoCheckpoint()
                                                                        dragUndoCaptured = true
                                                                    }
                                                                    studioViewModel.updateLayerTransform(layer.id, rotationDeg = it)
                                                                },
                                                                onValueChangeFinished = { dragUndoCaptured = false },
                                                                valueRange = -360f..360f,
                                                            )
                                                            Text(
                                                                stringResource(R.string.layer_opacity_label, (eval.opacity * 100).toInt()),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = eval.opacity.coerceIn(0f, 1f),
                                                                onValueChange = {
                                                                    if (!dragUndoCaptured) {
                                                                        studioViewModel.recordUndoCheckpoint()
                                                                        dragUndoCaptured = true
                                                                    }
                                                                    studioViewModel.updateLayerTransform(layer.id, opacity = it)
                                                                },
                                                                onValueChangeFinished = { dragUndoCaptured = false },
                                                                valueRange = 0.0f..1.0f,
                                                            )
                                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                                            val kfNear = layer.keyframes.firstOrNull { abs(it.timeSec - studioState.playheadSec) <= 0.12f }
                                                            val hasKfHere = kfNear != null
                                                            Text(
                                                                text = stringResource(R.string.layer_keyframes_header, layer.keyframes.size),
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = BasColors.TextSoft,
                                                            )
                                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                OutlinedButton(
                                                                    onClick = {
                                                                        if (hasKfHere) {
                                                                            studioViewModel.removeKeyframeNearPlayhead(layer.id)
                                                                        } else {
                                                                            studioViewModel.upsertKeyframeAtPlayhead(layer.id, KeyframeEasing.EASE_IN_OUT)
                                                                        }
                                                                    },
                                                                ) {
                                                                    Text(
                                                                        stringResource(
                                                                            if (hasKfHere) R.string.layer_keyframe_remove else R.string.layer_keyframe_add
                                                                        )
                                                                    )
                                                                }
                                                                if (layer.keyframes.isNotEmpty()) {
                                                                    IconButton(onClick = { studioViewModel.seekToAdjacentKeyframe(layer.id, next = false) }) {
                                                                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.layer_keyframe_prev))
                                                                    }
                                                                    IconButton(onClick = { studioViewModel.seekToAdjacentKeyframe(layer.id, next = true) }) {
                                                                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.layer_keyframe_next))
                                                                    }
                                                                    TextButton(onClick = { studioViewModel.clearLayerKeyframes(layer.id) }) {
                                                                        Text(stringResource(R.string.action_clear), color = BasColors.Danger)
                                                                    }
                                                                }
                                                            }
                                                            if (layer.keyframes.isNotEmpty()) {
                                                                val activeEasing = kfNear?.easing ?: KeyframeEasing.EASE_IN_OUT
                                                                Text(
                                                                    text = stringResource(R.string.layer_easing_label),
                                                                    style = MaterialTheme.typography.bodySmall,
                                                                    color = BasColors.Muted,
                                                                )
                                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                    listOf(
                                                                        KeyframeEasing.LINEAR to R.string.easing_linear,
                                                                        KeyframeEasing.EASE_IN to R.string.easing_in,
                                                                        KeyframeEasing.EASE_OUT to R.string.easing_out,
                                                                        KeyframeEasing.EASE_IN_OUT to R.string.easing_in_out,
                                                                    ).forEach { (easing, easingRes) ->
                                                                        FilterChip(
                                                                            selected = activeEasing == easing,
                                                                            onClick = { studioViewModel.setKeyframeEasingAtPlayhead(layer.id, easing) },
                                                                            label = { Text(stringResource(easingRes)) },
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                OutlinedButton(onClick = {
                                                                    val t = studioState.playheadSec
                                                                    studioViewModel.updateLayer(layer.copy(startSec = t, endSec = maxOf(layer.endSec, t + 0.1f)))
                                                                }) {
                                                                    Text(stringResource(R.string.action_set_start, String.format(Locale.US, "%.1fs", layer.startSec)))
                                                                }
                                                                OutlinedButton(onClick = {
                                                                    val t = studioState.playheadSec
                                                                    studioViewModel.updateLayer(layer.copy(endSec = t, startSec = minOf(layer.startSec, t)))
                                                                }) {
                                                                    Text(stringResource(R.string.action_set_end, String.format(Locale.US, "%.1fs", layer.endSec)))
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    EditorTool.FRAMING -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            FramingMode.entries.forEach { mode ->
                                                val modeLabel = when (mode) {
                                                    FramingMode.FIT -> stringResource(R.string.framing_fit)
                                                    FramingMode.FILL -> stringResource(R.string.framing_fill)
                                                    FramingMode.STRETCH -> stringResource(R.string.framing_stretch)
                                                }
                                                FilterChip(
                                                    selected = project.output.framingMode == mode,
                                                    onClick = { studioViewModel.updateOutput { it.copy(framingMode = mode) } },
                                                    label = { Text(modeLabel) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = studioViewModel::resetFocus,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.cd_reset_focus))
                                        }
                                    }

                                    EditorTool.AUDIO -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(stringResource(R.string.studio_enable_audio), color = MaterialTheme.colorScheme.onSurface)
                                            Switch(checked = project.audio.enabled, onCheckedChange = studioViewModel::setAudioEnabled)
                                        }
                                        if (project.audio.enabled) {
                                            val audioSections = listOf(
                                                AudioSection.INTRO to R.string.sim_phase_intro,
                                                AudioSection.LOOP to R.string.sim_phase_loop,
                                                AudioSection.OUTRO to R.string.sim_phase_outro,
                                            )
                                            audioSections.forEach { (section, labelRes) ->
                                                val mode = when (section) {
                                                    AudioSection.INTRO -> project.audio.introMode
                                                    AudioSection.LOOP -> project.audio.loopMode
                                                    AudioSection.OUTRO -> project.audio.outroMode
                                                }
                                                val fadeInSec = when (section) {
                                                    AudioSection.INTRO -> project.audio.introFadeInSec
                                                    AudioSection.LOOP -> project.audio.loopFadeInSec
                                                    AudioSection.OUTRO -> project.audio.outroFadeInSec
                                                }
                                                val fadeOutSec = when (section) {
                                                    AudioSection.INTRO -> project.audio.introFadeOutSec
                                                    AudioSection.LOOP -> project.audio.loopFadeOutSec
                                                    AudioSection.OUTRO -> project.audio.outroFadeOutSec
                                                }
                                                val fadeCurve = when (section) {
                                                    AudioSection.INTRO -> project.audio.introFadeCurve
                                                    AudioSection.LOOP -> project.audio.loopFadeCurve
                                                    AudioSection.OUTRO -> project.audio.outroFadeCurve
                                                }
                                                val gainDb = when (section) {
                                                    AudioSection.INTRO -> project.audio.introGainDb
                                                    AudioSection.LOOP -> project.audio.loopGainDb
                                                    AudioSection.OUTRO -> project.audio.outroGainDb
                                                }
                                                var audioUndoCaptured by remember(section) { mutableStateOf(false) }
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically,
                                                    ) {
                                                        Text(stringResource(labelRes), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
                                                        if (mode != PartAudioMode.NONE) {
                                                            TextButton(onClick = { studioViewModel.resetSectionAudio(section) }) {
                                                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(Modifier.width(4.dp))
                                                                Text(stringResource(R.string.audio_reset))
                                                            }
                                                        }
                                                    }
                                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        FilterChip(
                                                            selected = mode == PartAudioMode.NONE,
                                                            onClick = { studioViewModel.setSectionAudioMode(section, PartAudioMode.NONE) },
                                                            label = { Text(stringResource(R.string.audio_none)) },
                                                        )
                                                        FilterChip(
                                                            selected = mode == PartAudioMode.VIDEO,
                                                            onClick = { studioViewModel.setSectionAudioMode(section, PartAudioMode.VIDEO) },
                                                            label = { Text(stringResource(R.string.audio_from_video)) },
                                                        )
                                                        FilterChip(
                                                            selected = mode == PartAudioMode.FILE,
                                                            onClick = {
                                                                pendingPartAudioId = null
                                                                pendingAudioSection = section
                                                                audioFilePicker.launch(arrayOf("audio/*"))
                                                            },
                                                            label = {
                                                                Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(Modifier.width(4.dp))
                                                                Text(stringResource(R.string.audio_file))
                                                            },
                                                        )
                                                    }
                                                    if (mode != PartAudioMode.NONE) {
                                                        Text(
                                                            text = stringResource(R.string.audio_fade_in_label, String.format(Locale.US, "%.1fs", fadeInSec)),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = BasColors.Muted,
                                                        )
                                                        Slider(
                                                            value = fadeInSec.coerceIn(0f, 3f),
                                                            onValueChange = {
                                                                if (!audioUndoCaptured) {
                                                                    studioViewModel.recordUndoCheckpoint()
                                                                    audioUndoCaptured = true
                                                                }
                                                                studioViewModel.setSectionAudioFade(section, fadeInSec = it)
                                                            },
                                                            onValueChangeFinished = { audioUndoCaptured = false },
                                                            valueRange = 0f..3f,
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.audio_fade_out_label, String.format(Locale.US, "%.1fs", fadeOutSec)),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = BasColors.Muted,
                                                        )
                                                        Slider(
                                                            value = fadeOutSec.coerceIn(0f, 3f),
                                                            onValueChange = {
                                                                if (!audioUndoCaptured) {
                                                                    studioViewModel.recordUndoCheckpoint()
                                                                    audioUndoCaptured = true
                                                                }
                                                                studioViewModel.setSectionAudioFade(section, fadeOutSec = it)
                                                            },
                                                            onValueChangeFinished = { audioUndoCaptured = false },
                                                            valueRange = 0f..3f,
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.audio_fade_curve_label),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = BasColors.Muted,
                                                        )
                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            listOf(
                                                                AudioFadeCurve.LINEAR to R.string.fade_curve_linear,
                                                                AudioFadeCurve.SMOOTH to R.string.fade_curve_smooth,
                                                                AudioFadeCurve.EXPONENTIAL to R.string.fade_curve_exp,
                                                            ).forEach { (curve, curveRes) ->
                                                                FilterChip(
                                                                    selected = fadeCurve == curve,
                                                                    onClick = { studioViewModel.setSectionAudioFadeCurve(section, curve) },
                                                                    label = { Text(stringResource(curveRes)) },
                                                                )
                                                            }
                                                        }
                                                        val gainStr = if (abs(gainDb) < 0.5f) "0" else String.format(Locale.US, "%+.0f", gainDb)
                                                        Text(
                                                            text = stringResource(R.string.audio_gain_label, gainStr),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = BasColors.Muted,
                                                        )
                                                        Slider(
                                                            value = gainDb.coerceIn(-24f, 12f),
                                                            onValueChange = {
                                                                if (!audioUndoCaptured) {
                                                                    studioViewModel.recordUndoCheckpoint()
                                                                    audioUndoCaptured = true
                                                                }
                                                                studioViewModel.setSectionAudioGain(section, it)
                                                            },
                                                            onValueChangeFinished = { audioUndoCaptured = false },
                                                            valueRange = -24f..12f,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    EditorTool.PARTS -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(stringResource(R.string.studio_advanced_parts), color = MaterialTheme.colorScheme.onSurface)
                                            Switch(
                                                checked = project.advancedPartsEnabled,
                                                onCheckedChange = studioViewModel::setAdvancedPartsEnabled,
                                            )
                                        }
                                        if (project.advancedPartsEnabled) {
                                            val bgSwatches = listOf<Pair<String?, Int?>>(
                                                null to R.string.part_bg_default,
                                                "#000000" to R.string.cd_color_black,
                                                "#FFFFFF" to R.string.cd_color_white,
                                                "#0A0F18" to null,
                                                "#181A20" to null,
                                                "#2A0D18" to null,
                                                "#0D1B2A" to null,
                                            )
                                            project.parts.forEachIndexed { idx, part ->
                                                var partUndoCaptured by remember(part.id) { mutableStateOf(false) }
                                                Surface(
                                                    shape = RoundedCornerShape(BasRadius.Md),
                                                    color = MaterialTheme.colorScheme.surface,
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                part.folder,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                style = MaterialTheme.typography.titleSmall,
                                                                modifier = Modifier.weight(1f),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                            )
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                IconButton(
                                                                    onClick = { studioViewModel.movePart(idx, -1) },
                                                                    enabled = idx > 0,
                                                                ) {
                                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.cd_move_up), modifier = Modifier.size(18.dp))
                                                                }
                                                                IconButton(
                                                                    onClick = { studioViewModel.movePart(idx, 1) },
                                                                    enabled = idx < project.parts.lastIndex,
                                                                ) {
                                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(R.string.cd_move_down), modifier = Modifier.size(18.dp))
                                                                }
                                                                IconButton(onClick = { studioViewModel.duplicatePart(idx) }) {
                                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.cd_duplicate), modifier = Modifier.size(18.dp))
                                                                }
                                                                IconButton(onClick = { studioViewModel.removePart(part.id) }) {
                                                                    Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.cd_delete), tint = BasColors.Danger, modifier = Modifier.size(18.dp))
                                                                }
                                                            }
                                                        }

                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            FilterChip(
                                                                selected = part.type == "p",
                                                                onClick = { studioViewModel.updatePart(part.copy(type = "p")) },
                                                                label = { Text(stringResource(R.string.part_type_pause)) },
                                                            )
                                                            FilterChip(
                                                                selected = part.type == "c",
                                                                onClick = { studioViewModel.updatePart(part.copy(type = "c")) },
                                                                label = { Text(stringResource(R.string.part_type_complete)) },
                                                            )
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        ) {
                                                            CompactStepper(
                                                                label = stringResource(R.string.part_repeat_label),
                                                                valueText = if (part.count == 0) "∞" else "${part.count}x",
                                                                canDecrease = part.count > 0,
                                                                canIncrease = part.count < 99,
                                                                onDecrease = { studioViewModel.updatePart(part.copy(count = (part.count - 1).coerceAtLeast(0))) },
                                                                onIncrease = { studioViewModel.updatePart(part.copy(count = (part.count + 1).coerceAtMost(99))) },
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            CompactStepper(
                                                                label = stringResource(R.string.part_pause_label),
                                                                valueText = "${part.pause}f",
                                                                canDecrease = part.pause > 0,
                                                                canIncrease = part.pause < 300,
                                                                onDecrease = { studioViewModel.updatePart(part.copy(pause = (part.pause - 5).coerceAtLeast(0))) },
                                                                onIncrease = { studioViewModel.updatePart(part.copy(pause = (part.pause + 5).coerceAtMost(300))) },
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                        }

                                                        if (project.sources.size > 1) {
                                                            Text(
                                                                text = stringResource(R.string.part_source_label),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                FilterChip(
                                                                    selected = part.sourceId == null,
                                                                    onClick = { studioViewModel.updatePart(part.copy(sourceId = null)) },
                                                                    label = { Text(stringResource(R.string.part_source_all)) },
                                                                )
                                                                project.sources.forEachIndexed { sIdx, src ->
                                                                    FilterChip(
                                                                        selected = part.sourceId == src.id,
                                                                        onClick = { studioViewModel.updatePart(part.copy(sourceId = src.id)) },
                                                                        label = {
                                                                            Text(
                                                                                "${sIdx + 1}. ${src.name}",
                                                                                maxLines = 1,
                                                                                overflow = TextOverflow.Ellipsis,
                                                                            )
                                                                        },
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        Text(
                                                            text = stringResource(R.string.part_bg_label),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = BasColors.Muted,
                                                        )
                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            bgSwatches.forEach { (hex, labelRes) ->
                                                                val chosen = part.backgroundHex?.equals(hex, ignoreCase = true) == true || (hex == null && part.backgroundHex.isNullOrBlank())
                                                                if (hex == null) {
                                                                    FilterChip(
                                                                        selected = chosen,
                                                                        onClick = { studioViewModel.updatePart(part.copy(backgroundHex = null)) },
                                                                        label = { Text(stringResource(R.string.part_bg_default)) },
                                                                    )
                                                                } else {
                                                                    val parsedInt = FrameCompositor.parseBackgroundHex(hex)
                                                                    val bgCd = if (labelRes != null) stringResource(labelRes) else hex
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(36.dp)
                                                                            .clip(CircleShape)
                                                                            .semantics {
                                                                                contentDescription = bgCd
                                                                                selected = chosen
                                                                            }
                                                                            .clickable(role = Role.Button) {
                                                                                studioViewModel.updatePart(part.copy(backgroundHex = hex))
                                                                            },
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(26.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(parsedInt))
                                                                                .border(
                                                                                    width = if (chosen) 2.dp else 1.dp,
                                                                                    color = if (chosen) BasColors.Accent else BasColors.Line,
                                                                                    shape = CircleShape,
                                                                                ),
                                                                            contentAlignment = Alignment.Center,
                                                                        ) {
                                                                            if (chosen) {
                                                                                Icon(
                                                                                    Icons.Rounded.Check,
                                                                                    contentDescription = null,
                                                                                    tint = if (hex.equals("#FFFFFF", ignoreCase = true)) Color(0xFF0A0F18) else Color.White,
                                                                                    modifier = Modifier.size(14.dp),
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        Text(
                                                            text = stringResource(R.string.part_audio_label),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = BasColors.Muted,
                                                        )
                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            FilterChip(
                                                                selected = part.audioMode == PartAudioMode.NONE,
                                                                onClick = { studioViewModel.updatePart(part.copy(audioMode = PartAudioMode.NONE)) },
                                                                label = { Text(stringResource(R.string.audio_none)) },
                                                            )
                                                            FilterChip(
                                                                selected = part.audioMode == PartAudioMode.VIDEO,
                                                                onClick = { studioViewModel.updatePart(part.copy(audioMode = PartAudioMode.VIDEO)) },
                                                                label = { Text(stringResource(R.string.audio_from_video)) },
                                                            )
                                                            FilterChip(
                                                                selected = part.audioMode == PartAudioMode.FILE,
                                                                onClick = {
                                                                    pendingPartAudioId = part.id
                                                                    audioFilePicker.launch(arrayOf("audio/*"))
                                                                },
                                                                label = {
                                                                    Icon(Icons.Rounded.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                    Spacer(Modifier.width(4.dp))
                                                                    Text(stringResource(R.string.audio_file))
                                                                },
                                                            )
                                                        }
                                                        if (part.audioMode != PartAudioMode.NONE) {
                                                            Text(
                                                                text = stringResource(R.string.audio_fade_in_label, String.format(Locale.US, "%.1fs", part.audioFadeInSec)),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = part.audioFadeInSec.coerceIn(0f, 3f),
                                                                onValueChange = {
                                                                    if (!partUndoCaptured) {
                                                                        studioViewModel.recordUndoCheckpoint()
                                                                        partUndoCaptured = true
                                                                    }
                                                                    studioViewModel.updatePart(part.copy(audioFadeInSec = it), recordUndo = false)
                                                                },
                                                                onValueChangeFinished = { partUndoCaptured = false },
                                                                valueRange = 0f..3f,
                                                            )
                                                            Text(
                                                                text = stringResource(R.string.audio_fade_out_label, String.format(Locale.US, "%.1fs", part.audioFadeOutSec)),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = part.audioFadeOutSec.coerceIn(0f, 3f),
                                                                onValueChange = {
                                                                    if (!partUndoCaptured) {
                                                                        studioViewModel.recordUndoCheckpoint()
                                                                        partUndoCaptured = true
                                                                    }
                                                                    studioViewModel.updatePart(part.copy(audioFadeOutSec = it), recordUndo = false)
                                                                },
                                                                onValueChangeFinished = { partUndoCaptured = false },
                                                                valueRange = 0f..3f,
                                                            )
                                                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                listOf(
                                                                    AudioFadeCurve.LINEAR to R.string.fade_curve_linear,
                                                                    AudioFadeCurve.SMOOTH to R.string.fade_curve_smooth,
                                                                    AudioFadeCurve.EXPONENTIAL to R.string.fade_curve_exp,
                                                                ).forEach { (curve, curveRes) ->
                                                                    FilterChip(
                                                                        selected = part.audioFadeCurve == curve,
                                                                        onClick = { studioViewModel.updatePart(part.copy(audioFadeCurve = curve)) },
                                                                        label = { Text(stringResource(curveRes)) },
                                                                    )
                                                                }
                                                            }
                                                            val pGainStr = if (abs(part.audioGainDb) < 0.5f) "0" else String.format(Locale.US, "%+.0f", part.audioGainDb)
                                                            Text(
                                                                text = stringResource(R.string.audio_gain_label, pGainStr),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = part.audioGainDb.coerceIn(-24f, 12f),
                                                                onValueChange = {
                                                                    if (!partUndoCaptured) {
                                                                        studioViewModel.recordUndoCheckpoint()
                                                                        partUndoCaptured = true
                                                                    }
                                                                    studioViewModel.updatePart(part.copy(audioGainDb = it), recordUndo = false)
                                                                },
                                                                onValueChangeFinished = { partUndoCaptured = false },
                                                                valueRange = -24f..12f,
                                                            )
                                                        }

                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                            OutlinedButton(onClick = {
                                                                val t = studioState.playheadSec
                                                                studioViewModel.updatePart(part.copy(startSec = t, endSec = maxOf(part.endSec, t + 0.1f)))
                                                            }) {
                                                                Text(stringResource(R.string.action_set_start, String.format(Locale.US, "%.2fs", part.startSec)))
                                                            }
                                                            OutlinedButton(onClick = {
                                                                val t = studioState.playheadSec
                                                                studioViewModel.updatePart(part.copy(endSec = t, startSec = minOf(part.startSec, t)))
                                                            }) {
                                                                Text(stringResource(R.string.action_set_end, String.format(Locale.US, "%.2fs", part.endSec)))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                OutlinedButton(onClick = studioViewModel::addPart, modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(stringResource(R.string.studio_add_part))
                                                }
                                                OutlinedButton(onClick = studioViewModel::splitPartAtPlayhead, modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(stringResource(R.string.studio_split_part))
                                                }
                                            }
                                        } else {
                                            Text(stringResource(R.string.studio_simple_parts_hint), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                ) {
                    ToolDockItem(
                        icon = Icons.Rounded.VideoLibrary,
                        label = stringResource(R.string.tool_sources),
                        selected = activeTool == EditorTool.SOURCES,
                        onClick = { activeTool = if (activeTool == EditorTool.SOURCES) null else EditorTool.SOURCES },
                    )
                    ToolDockItem(
                        icon = Icons.Rounded.Layers,
                        label = stringResource(R.string.tool_layers),
                        selected = activeTool == EditorTool.LAYERS,
                        onClick = { activeTool = if (activeTool == EditorTool.LAYERS) null else EditorTool.LAYERS },
                    )
                    ToolDockItem(
                        icon = Icons.Rounded.Crop,
                        label = stringResource(R.string.tool_framing),
                        selected = activeTool == EditorTool.FRAMING,
                        onClick = { activeTool = if (activeTool == EditorTool.FRAMING) null else EditorTool.FRAMING },
                    )
                    ToolDockItem(
                        icon = Icons.Rounded.GraphicEq,
                        label = stringResource(R.string.tool_audio),
                        selected = activeTool == EditorTool.AUDIO,
                        onClick = { activeTool = if (activeTool == EditorTool.AUDIO) null else EditorTool.AUDIO },
                    )
                    ToolDockItem(
                        icon = Icons.Rounded.Tune,
                        label = stringResource(R.string.tool_parts),
                        selected = activeTool == EditorTool.PARTS,
                        onClick = { activeTool = if (activeTool == EditorTool.PARTS) null else EditorTool.PARTS },
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioHomeView(
    studioState: StudioUiState,
    moduleReady: Boolean,
    onCreateNew: () -> Unit,
    onOpenProject: () -> Unit,
    onPullFromPhone: () -> Unit,
    onOpenRecent: (SavedProjectEntity) -> Unit,
    onDeleteRecent: (String) -> Unit,
) {
    var pendingDeleteRecent by remember { mutableStateOf<SavedProjectEntity?>(null) }

    pendingDeleteRecent?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteRecent = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.confirm_delete_title), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.confirm_delete_desc, target.name), color = BasColors.TextSoft) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecent(target.id)
                        pendingDeleteRecent = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BasColors.Danger, contentColor = BasColors.OnDanger),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteRecent = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (studioState.busy) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                Icons.Rounded.MovieCreation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(R.string.studio_subtitle), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
            }
        }

        Surface(
            onClick = onCreateNew,
            enabled = !studioState.busy,
            shape = RoundedCornerShape(BasRadius.Xl),
            color = Color.Transparent,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        BasColors.Accent.copy(alpha = 0.55f),
                        BasColors.Accent2.copy(alpha = 0.45f),
                    )
                ),
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.secondaryContainer,
                            )
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(BasColors.Accent, BasColors.Accent2)
                                )
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = BasColors.OnAccent,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.studio_new_project_hero),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.studio_hero_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onOpenProject,
                enabled = !studioState.busy,
                shape = RoundedCornerShape(BasRadius.Md),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.studio_open_project),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (moduleReady) {
                Surface(
                    onClick = onPullFromPhone,
                    enabled = !studioState.busy,
                    shape = RoundedCornerShape(BasRadius.Md),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.action_pull_phone),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (studioState.recentProjects.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.studio_recent_projects),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                studioState.recentProjects.forEach { rec ->
                    Surface(
                        onClick = { onOpenRecent(rec) },
                        shape = RoundedCornerShape(BasRadius.Lg),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Movie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    rec.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                MetaLine("${String.format(Locale.US, "%.1fs", rec.durationSec)} · ${rec.sourceCount}x")
                            }
                            IconButton(onClick = { pendingDeleteRecent = rec }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = BasColors.Muted,
                                    modifier = Modifier.size(20.dp),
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
private fun ExportOutputSheetContent(
    studioState: StudioUiState,
    appState: BasUiState,
    studioViewModel: StudioViewModel,
    onApplyBuiltZip: (File, String) -> Unit,
    onTestBuiltZip: (File, String) -> Unit,
    onExportZip: () -> Unit,
    onExportModule: () -> Unit,
    onExportMp4: () -> Unit,
    onSaveCustomProfile: (CustomExportProfile) -> Unit,
    onDeleteCustomProfile: (String) -> Unit,
) {
    val project = studioState.project
    val focusManager = LocalFocusManager.current
    val phoneResPair = remember(appState.deviceProbe?.resolution, studioState.phoneWidth, studioState.phoneHeight) {
        val probeRes = appState.deviceProbe?.resolution?.split('x')?.takeIf { it.size == 2 }
        val pw = probeRes?.get(0)?.toIntOrNull()
        val ph = probeRes?.get(1)?.toIntOrNull()
        if (pw != null && ph != null && pw in 64..4096 && ph in 64..4096) {
            pw to ph
        } else {
            studioState.phoneWidth to studioState.phoneHeight
        }
    }
    val phoneChipLabel = stringResource(R.string.resolution_my_phone, phoneResPair.first, phoneResPair.second)
    val presetPairs = remember(phoneResPair, phoneChipLabel) {
        buildList<Pair<String, Pair<Int, Int>>> {
            add(phoneChipLabel to phoneResPair)
            listOf(
                "720×1600" to (720 to 1600),
                "1080×2400" to (1080 to 2400),
                "1440×3200" to (1440 to 3200),
            ).forEach { entry ->
                if (entry.second != phoneResPair) add(entry)
            }
        }
    }
    val matchesPreset = presetPairs.any { it.second.first == project.output.width && it.second.second == project.output.height }
    var showCustomRes by remember { mutableStateOf(!matchesPreset) }
    var customWidthText by remember { mutableStateOf(project.output.width.toString()) }
    var customHeightText by remember { mutableStateOf(project.output.height.toString()) }
    var widthFocused by remember { mutableStateOf(false) }
    var heightFocused by remember { mutableStateOf(false) }
    var showSaveProfileDialog by remember { mutableStateOf(false) }
    var pendingDeleteProfile by remember { mutableStateOf<CustomExportProfile?>(null) }
    var profileNameDraft by remember { mutableStateOf("") }
    var outputSliderUndoCaptured by remember { mutableStateOf(false) }

    LaunchedEffect(project.output.width, widthFocused) {
        if (!widthFocused) {
            customWidthText = project.output.width.toString()
        }
    }

    LaunchedEffect(project.output.height, heightFocused) {
        if (!heightFocused) {
            customHeightText = project.output.height.toString()
        }
    }

    fun commitCustomResolution() {
        val w = customWidthText.toIntOrNull()?.coerceIn(64, 4096) ?: project.output.width
        val h = customHeightText.toIntOrNull()?.coerceIn(64, 4096) ?: project.output.height
        customWidthText = w.toString()
        customHeightText = h.toString()
        if (w != project.output.width || h != project.output.height) {
            studioViewModel.updateOutput { it.copy(width = w, height = h) }
        }
    }

    pendingDeleteProfile?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteProfile = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.confirm_delete_title), color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.confirm_delete_desc, target.name), color = BasColors.TextSoft) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomProfile(target.id)
                        pendingDeleteProfile = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BasColors.Danger, contentColor = BasColors.OnDanger),
                ) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteProfile = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showSaveProfileDialog) {
        AlertDialog(
            onDismissRequest = { showSaveProfileDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.profile_save_title), color = MaterialTheme.colorScheme.onSurface) },
            text = {
                OutlinedTextField(
                    value = profileNameDraft,
                    onValueChange = { profileNameDraft = it },
                    label = { Text(stringResource(R.string.profile_name_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = profileNameDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSaveCustomProfile(
                                CustomExportProfile(
                                    id = UUID.randomUUID().toString().take(8),
                                    name = trimmed,
                                    width = project.output.width,
                                    height = project.output.height,
                                    fps = project.output.fps,
                                    format = project.output.format,
                                    jpegQuality = project.output.jpegQuality,
                                    framingMode = project.output.framingMode,
                                )
                            )
                            profileNameDraft = ""
                            showSaveProfileDialog = false
                        }
                    },
                    enabled = profileNameDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveProfileDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.studio_output_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)

        OutlinedTextField(
            value = project.output.name,
            onValueChange = { v -> studioViewModel.updateOutput { it.copy(name = v) } },
            label = { Text(stringResource(R.string.studio_output_name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.profiles_section_title), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
            TextButton(
                onClick = {
                    profileNameDraft = "${project.output.width}×${project.output.height} ${project.output.fps}fps"
                    showSaveProfileDialog = true
                },
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.profile_save_current))
            }
        }
        if (appState.settings.customProfiles.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                appState.settings.customProfiles.forEach { profile ->
                    val active = project.output.width == profile.width &&
                        project.output.height == profile.height &&
                        project.output.fps == profile.fps &&
                        project.output.format == profile.format
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(
                            selected = active,
                            onClick = {
                                showCustomRes = false
                                studioViewModel.applyCustomProfile(profile)
                            },
                            label = { Text(profile.name) },
                        )
                        IconButton(
                            onClick = { pendingDeleteProfile = profile },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = BasColors.Muted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Text(stringResource(R.string.studio_resolution_presets), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presetPairs.forEachIndexed { idx, (label, pair) ->
                FilterChip(
                    selected = !showCustomRes && project.output.width == pair.first && project.output.height == pair.second,
                    onClick = {
                        showCustomRes = false
                        studioViewModel.updateOutput { it.copy(width = pair.first, height = pair.second) }
                    },
                    leadingIcon = if (idx == 0) {
                        { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    label = { Text(label) },
                )
            }
            FilterChip(
                selected = showCustomRes || !matchesPreset,
                onClick = { showCustomRes = !showCustomRes },
                label = { Text(stringResource(R.string.resolution_custom)) },
            )
        }

        if (showCustomRes || !matchesPreset) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = customWidthText,
                    onValueChange = { raw ->
                        customWidthText = raw.filter { it.isDigit() }.take(4)
                    },
                    label = { Text(stringResource(R.string.resolution_width)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { commitCustomResolution() }),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { state ->
                            if (widthFocused && !state.isFocused) {
                                commitCustomResolution()
                            }
                            widthFocused = state.isFocused
                        },
                )
                OutlinedTextField(
                    value = customHeightText,
                    onValueChange = { raw ->
                        customHeightText = raw.filter { it.isDigit() }.take(4)
                    },
                    label = { Text(stringResource(R.string.resolution_height)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            commitCustomResolution()
                            focusManager.clearFocus()
                        },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { state ->
                            if (heightFocused && !state.isFocused) {
                                commitCustomResolution()
                            }
                            heightFocused = state.isFocused
                        },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("FPS: ${project.output.fps}", style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutputImageFormat.entries.forEach { fmt ->
                    FilterChip(
                        selected = project.output.format == fmt,
                        onClick = { studioViewModel.updateOutput { it.copy(format = fmt) } },
                        label = { Text(fmt.name) },
                    )
                }
            }
        }

        Slider(
            value = project.output.fps.toFloat(),
            onValueChange = { v ->
                if (!outputSliderUndoCaptured) {
                    studioViewModel.recordUndoCheckpoint()
                    outputSliderUndoCaptured = true
                }
                studioViewModel.updateOutput(recordUndo = false) { it.copy(fps = v.toInt().coerceIn(1, 60)) }
            },
            onValueChangeFinished = { outputSliderUndoCaptured = false },
            valueRange = 1f..60f,
        )

        if (project.output.format == OutputImageFormat.JPEG) {
            Text(
                stringResource(R.string.jpeg_quality_label, project.output.jpegQuality),
                style = MaterialTheme.typography.bodySmall,
                color = BasColors.Muted,
            )
            Slider(
                value = project.output.jpegQuality.toFloat(),
                onValueChange = { v ->
                    if (!outputSliderUndoCaptured) {
                        studioViewModel.recordUndoCheckpoint()
                        outputSliderUndoCaptured = true
                    }
                    studioViewModel.updateOutput(recordUndo = false) { it.copy(jpegQuality = v.toInt().coerceIn(45, 100)) }
                },
                onValueChangeFinished = { outputSliderUndoCaptured = false },
                valueRange = 45f..100f,
            )
        }

        MetaLine(
            "${project.output.width}×${project.output.height} · " +
                stringResource(R.string.frames_count_label, studioState.estimate.estimatedFrames) +
                " · ~${formatBytes(studioState.estimate.estimatedSizeBytes)}"
        )

        val optPlan = studioState.optimizationPlan
        if (optPlan != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BasRadius.Md),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.optimizer_card_title, optPlan.savingsPercent),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = stringResource(
                                    R.string.optimizer_card_desc,
                                    formatBytes(optPlan.currentSizeBytes),
                                    formatBytes(optPlan.optimizedSizeBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                    Button(
                        onClick = studioViewModel::applyOptimizationPlan,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                    ) {
                        Text(stringResource(R.string.optimizer_apply))
                    }
                }
            }
        }

        studioState.estimate.diagnostics.forEach { diag ->
            val color = when (diag.severity) {
                DiagnosticSeverity.BLOCKED -> BasColors.Danger
                DiagnosticSeverity.WARNING -> BasColors.Warning
                DiagnosticSeverity.INFO -> BasColors.Muted
            }
            val msg = localizedDiagnosticMessage(diag)
            if (diag.code == "ODD_DIMENSIONS") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = color,
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                    )
                    TextButton(onClick = studioViewModel::fixOddDimensions) {
                        Text(stringResource(R.string.action_fix_odd))
                    }
                }
            } else {
                Text(msg, style = MaterialTheme.typography.bodySmall, color = color)
            }
        }

        val canExport = !studioState.busy && !studioState.estimate.isBlocked

        if (appState.moduleReady) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { studioViewModel.buildAndDeliver(onApplyBuiltZip) },
                    enabled = canExport,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.studio_apply_phone))
                }
                Button(
                    onClick = { studioViewModel.buildAndDeliver(onTestBuiltZip) },
                    enabled = canExport,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    Icon(Icons.Rounded.Science, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_test))
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onExportZip,
                enabled = canExport,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.studio_export_zip))
            }
            OutlinedButton(
                onClick = onExportModule,
                enabled = canExport,
                modifier = Modifier.weight(1f),
            ) {
                Text(stringResource(R.string.studio_export_module))
            }
        }

        OutlinedButton(
            onClick = onExportMp4,
            enabled = canExport,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.studio_export_mp4))
        }
        Text(
            text = stringResource(R.string.mp4_no_audio_note),
            style = MaterialTheme.typography.labelSmall,
            color = BasColors.Muted,
        )

        Spacer(Modifier.height(14.dp))
    }
}

@Composable
private fun localizedDiagnosticMessage(diag: CompatibilityDiagnostic): String {
    return when (diag.code) {
        "NO_SOURCE" -> stringResource(R.string.diag_no_source)
        "FRAME_LIMIT" -> stringResource(
            R.string.diag_frame_limit,
            diag.args.getOrElse(0) { "" },
            diag.args.getOrElse(1) { "" },
        )
        "ODD_DIMENSIONS" -> stringResource(
            R.string.diag_odd_dimensions,
            diag.args.getOrElse(0) { "" },
        )
        "DUPLICATE_PART_FOLDER" -> stringResource(R.string.diag_duplicate_part_folder)
        "LARGE_OUTPUT" -> stringResource(
            R.string.diag_large_output,
            diag.args.getOrElse(0) { "" },
        )
        "HIGH_FPS" -> stringResource(R.string.diag_high_fps)
        "SAMSUNG_QMG" -> stringResource(R.string.diag_samsung_qmg)
        "RES_MISMATCH" -> stringResource(
            R.string.diag_res_mismatch,
            diag.args.getOrElse(0) { "" },
            diag.args.getOrElse(1) { "" },
        )
        else -> diag.message
    }
}

@Composable
private fun CompactStepper(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(BasRadius.Sm),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = BasColors.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                IconButton(
                    onClick = onDecrease,
                    enabled = canDecrease,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_decrease),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                )
                IconButton(
                    onClick = onIncrease,
                    enabled = canIncrease,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_increase),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactMarkerChip(
    label: String,
    timeSec: Float,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(BasRadius.Sm))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(BasRadius.Sm))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = String.format(Locale.US, "%.2fs", timeSec),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ToolDockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else BasColors.TextSoft
    Column(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(BasRadius.Md))
            .background(if (selected) BasColors.Accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}
