package com.bootcreator.studio.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootcreator.studio.R
import com.bootcreator.studio.core.archive.DiagnosticSeverity
import com.bootcreator.studio.core.media.CompositionLayerKind
import com.bootcreator.studio.core.media.FramingMode
import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.PartAudioMode
import com.bootcreator.studio.ui.AudioSection
import com.bootcreator.studio.ui.BasUiState
import com.bootcreator.studio.ui.MarkerSlot
import com.bootcreator.studio.ui.StudioUiState
import com.bootcreator.studio.ui.StudioViewModel
import com.bootcreator.studio.ui.components.CapCutTimeline
import com.bootcreator.studio.ui.components.StatusPill
import com.bootcreator.studio.ui.components.StudioPreviewStage
import com.bootcreator.studio.ui.components.formatBytes
import com.bootcreator.studio.ui.theme.BasColors
import java.io.File
import java.util.Locale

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
) {
    var activeTool by remember { mutableStateOf<EditorTool?>(null) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var textDraft by remember { mutableStateOf("") }
    var pendingAudioSection by remember { mutableStateOf(AudioSection.LOOP) }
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
        if (uri != null) studioViewModel.attachSectionAudioUri(pendingAudioSection, uri)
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

    if (showAddTextDialog) {
        AlertDialog(
            onDismissRequest = { showAddTextDialog = false },
            containerColor = BasColors.SurfaceRaised,
            title = { Text(stringResource(R.string.studio_add_text), color = BasColors.Text) },
            text = {
                OutlinedTextField(
                    value = textDraft,
                    onValueChange = { textDraft = it },
                    label = { Text(stringResource(R.string.studio_text_hint)) },
                    singleLine = true,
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
                    colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                ) {
                    Text(stringResource(R.string.action_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTextDialog = false }) {
                    Text(stringResource(R.string.action_close))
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

    if (showExportSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showExportSheet = false },
            sheetState = sheetState,
            containerColor = BasColors.SurfaceRaised,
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
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BasColors.BgDeep)
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BasColors.Surface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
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
                        studioViewModel.newProject()
                    },
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = BasColors.Text)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.output.name.ifBlank { project.projectName },
                        style = MaterialTheme.typography.titleMedium,
                        color = BasColors.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${project.output.width}×${project.output.height} · ${project.output.fps} FPS · ~${formatBytes(studioState.estimate.estimatedSizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BasColors.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = studioViewModel::undo,
                    enabled = studioState.canUndo,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        tint = if (studioState.canUndo) BasColors.TextSoft else BasColors.Muted.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = studioViewModel::redo,
                    enabled = studioState.canRedo,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = null,
                        tint = if (studioState.canRedo) BasColors.TextSoft else BasColors.Muted.copy(alpha = 0.35f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = { saveProjectPicker.launch("${project.output.name.ifBlank { "project" }}.basproject") },
                    enabled = !studioState.busy,
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(
                        Icons.Rounded.Save,
                        contentDescription = null,
                        tint = BasColors.TextSoft,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = { showExportSheet = true },
                    enabled = !studioState.busy,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier.height(36.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BasColors.Accent,
                        contentColor = BasColors.BgDeep,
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

        studioState.exportProgress?.let { prog ->
            LinearProgressIndicator(
                progress = { prog.fraction },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = BasColors.Accent,
                trackColor = BasColors.SurfaceSoft,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
            )

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .clip(RoundedCornerShape(50))
                    .background(BasColors.Bg.copy(alpha = 0.72f))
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
                    fontSize = 10.sp,
                )
            }
        }

        Surface(
            color = BasColors.Surface,
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            border = BorderStroke(1.dp, BasColors.Line),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = studioViewModel::toggleMuted,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (studioState.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = BasColors.TextSoft,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = studioViewModel::resetFocus,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                Icons.Rounded.CenterFocusStrong,
                                contentDescription = null,
                                tint = BasColors.TextSoft,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(BasColors.Accent, BasColors.Accent2)
                                )
                            )
                            .clickable(onClick = studioViewModel::togglePlayback),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (studioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = BasColors.BgDeep,
                            modifier = Modifier.size(24.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BasColors.SurfaceSoft)
                            .border(1.dp, BasColors.Line, RoundedCornerShape(50))
                            .clickable { showExportSheet = true }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = "${project.output.format.name} · ${project.output.fps} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = BasColors.Accent,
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
                            label = "1 Intro",
                            timeSec = m.introStart,
                            color = BasColors.Accent,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                studioViewModel.markSection(MarkerSlot.INTRO_START)
                            },
                        )
                        CompactMarkerChip(
                            label = "2 Loop",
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
                            label = "4 Outro",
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
                                .clip(RoundedCornerShape(16.dp))
                                .background(BasColors.BgDeep)
                                .border(1.dp, BasColors.Line, RoundedCornerShape(16.dp))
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
                                    color = BasColors.Text,
                                )
                                IconButton(
                                    onClick = { activeTool = null },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = BasColors.Muted, modifier = Modifier.size(18.dp))
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 210.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                when (currentTool) {
                                    EditorTool.SOURCES -> {
                                        project.sources.forEachIndexed { idx, src ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(BasColors.Surface)
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${idx + 1}. ${src.name}",
                                                        color = BasColors.Text,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        "${src.type.name} · ${src.width}×${src.height} · ${String.format(Locale.US, "%.1fs", src.durationSec)}",
                                                        color = BasColors.Muted,
                                                        style = MaterialTheme.typography.labelSmall,
                                                    )
                                                }
                                                IconButton(onClick = { studioViewModel.moveSource(idx, -1) }, enabled = idx > 0, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { studioViewModel.moveSource(idx, 1) }, enabled = idx < project.sources.lastIndex, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { studioViewModel.removeSource(src.id) }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger, modifier = Modifier.size(18.dp))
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
                                                0xFFFFFFFF.toInt(),
                                                0xFF6FE3F4.toInt(),
                                                0xFF67DEA3.toInt(),
                                                0xFFFFBD70.toInt(),
                                                0xFFFF7389.toInt(),
                                                0xFF8EA3FF.toInt(),
                                                0xFF000000.toInt(),
                                            )
                                            project.layers.forEach { layer ->
                                                val selected = studioState.selectedLayerId == layer.id
                                                Card(
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = if (selected) BasColors.SurfaceSoft else BasColors.Surface,
                                                    ),
                                                    border = if (selected) BorderStroke(1.dp, BasColors.Accent) else null,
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
                                                            TextButton(onClick = { studioViewModel.selectLayer(if (selected) null else layer.id) }) {
                                                                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(Modifier.width(6.dp))
                                                                Text(if (layer.kind == CompositionLayerKind.TEXT) layer.text else layer.label)
                                                            }
                                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                                Switch(
                                                                    checked = layer.visible,
                                                                    onCheckedChange = { studioViewModel.updateLayer(layer.copy(visible = it)) },
                                                                )
                                                                IconButton(onClick = { studioViewModel.removeLayer(layer.id) }) {
                                                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
                                                                }
                                                            }
                                                        }
                                                        if (selected) {
                                                            if (layer.kind == CompositionLayerKind.TEXT) {
                                                                OutlinedTextField(
                                                                    value = layer.text,
                                                                    onValueChange = { studioViewModel.updateLayer(layer.copy(text = it, label = it.take(20))) },
                                                                    label = { Text(stringResource(R.string.studio_text_hint)) },
                                                                    singleLine = true,
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                )
                                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    palette.forEach { argb ->
                                                                        Box(
                                                                            modifier = Modifier
                                                                                .size(26.dp)
                                                                                .clip(CircleShape)
                                                                                .background(Color(argb))
                                                                                .border(
                                                                                    width = if (layer.colorArgb == argb) 2.dp else 1.dp,
                                                                                    color = if (layer.colorArgb == argb) BasColors.Accent else BasColors.Line,
                                                                                    shape = CircleShape,
                                                                                )
                                                                                .clickable { studioViewModel.updateLayer(layer.copy(colorArgb = argb)) },
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            Text(
                                                                stringResource(R.string.layer_scale_label, String.format(Locale.US, "%.1fx", layer.scale)),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = layer.scale,
                                                                onValueChange = { studioViewModel.updateLayer(layer.copy(scale = it)) },
                                                                valueRange = 0.3f..3.0f,
                                                            )
                                                            Text(
                                                                stringResource(R.string.layer_opacity_label, (layer.opacity * 100).toInt()),
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = BasColors.Muted,
                                                            )
                                                            Slider(
                                                                value = layer.opacity,
                                                                onValueChange = { studioViewModel.updateLayer(layer.copy(opacity = it)) },
                                                                valueRange = 0.1f..1.0f,
                                                            )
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
                                            Text(stringResource(R.string.studio_drag_focus_hint))
                                        }
                                    }

                                    EditorTool.AUDIO -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(stringResource(R.string.studio_enable_audio), color = BasColors.Text)
                                            Switch(checked = project.audio.enabled, onCheckedChange = studioViewModel::setAudioEnabled)
                                        }
                                        if (project.audio.enabled) {
                                            listOf(
                                                Triple(AudioSection.INTRO, "Intro", project.audio.introMode),
                                                Triple(AudioSection.LOOP, "Loop", project.audio.loopMode),
                                                Triple(AudioSection.OUTRO, "Outro", project.audio.outroMode),
                                            ).forEach { (section, label, mode) ->
                                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(label, style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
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
                                            Text(stringResource(R.string.studio_advanced_parts), color = BasColors.Text)
                                            Switch(
                                                checked = project.advancedPartsEnabled,
                                                onCheckedChange = studioViewModel::setAdvancedPartsEnabled,
                                            )
                                        }
                                        if (project.advancedPartsEnabled) {
                                            project.parts.forEach { part ->
                                                Card(
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = CardDefaults.cardColors(containerColor = BasColors.Surface),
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
                                                            Text(part.folder, color = BasColors.Text, style = MaterialTheme.typography.titleSmall)
                                                            IconButton(onClick = { studioViewModel.removePart(part.id) }, modifier = Modifier.size(30.dp)) {
                                                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger, modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            FilterChip(
                                                                selected = part.count == 0,
                                                                onClick = { studioViewModel.updatePart(part.copy(count = 0)) },
                                                                label = { Text("Loop ∞") },
                                                            )
                                                            FilterChip(
                                                                selected = part.count == 1,
                                                                onClick = { studioViewModel.updatePart(part.copy(count = 1)) },
                                                                label = { Text("1x") },
                                                            )
                                                            FilterChip(
                                                                selected = part.type == "p",
                                                                onClick = { studioViewModel.updatePart(part.copy(type = "p")) },
                                                                label = { Text("p") },
                                                            )
                                                            FilterChip(
                                                                selected = part.type == "c",
                                                                onClick = { studioViewModel.updatePart(part.copy(type = "c")) },
                                                                label = { Text("c") },
                                                            )
                                                            FilterChip(
                                                                selected = part.pause > 0,
                                                                onClick = { studioViewModel.updatePart(part.copy(pause = if (part.pause == 0) 15 else 0)) },
                                                                label = { Text(if (part.pause > 0) "+${part.pause}f" else "0f") },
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
                                            OutlinedButton(onClick = studioViewModel::addPart, modifier = Modifier.fillMaxWidth()) {
                                                Icon(Icons.Rounded.Add, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text(stringResource(R.string.studio_add_part))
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

                HorizontalDivider(color = BasColors.Line)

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
    onOpenRecent: (com.bootcreator.studio.core.data.SavedProjectEntity) -> Unit,
    onDeleteRecent: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(BasColors.Accent.copy(alpha = 0.25f), BasColors.Accent2.copy(alpha = 0.25f))
                            )
                        )
                        .border(1.dp, BasColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BasColors.Accent, modifier = Modifier.size(22.dp))
                }
                Column {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = BasColors.Text)
                    Text(stringResource(R.string.studio_subtitle), style = MaterialTheme.typography.bodySmall, color = BasColors.Muted)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF10253D),
                            Color(0xFF0E172B),
                            Color(0xFF1A1E40),
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            BasColors.Accent.copy(alpha = 0.55f),
                            BasColors.Accent2.copy(alpha = 0.45f),
                        )
                    ),
                    shape = RoundedCornerShape(26.dp),
                )
                .clickable(enabled = !studioState.busy, onClick = onCreateNew)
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
                        tint = BasColors.BgDeep,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.studio_new_project_hero),
                    style = MaterialTheme.typography.headlineMedium,
                    color = BasColors.Text,
                )
                Text(
                    text = stringResource(R.string.studio_hero_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.TextSoft,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = onOpenProject,
                enabled = !studioState.busy,
                shape = RoundedCornerShape(16.dp),
                color = BasColors.SurfaceRaised,
                border = BorderStroke(1.dp, BasColors.Line),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, tint = BasColors.Accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.studio_open_project),
                        style = MaterialTheme.typography.labelLarge,
                        color = BasColors.Text,
                    )
                }
            }
            if (moduleReady) {
                Surface(
                    onClick = onPullFromPhone,
                    enabled = !studioState.busy,
                    shape = RoundedCornerShape(16.dp),
                    color = BasColors.SurfaceRaised,
                    border = BorderStroke(1.dp, BasColors.Line),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, tint = BasColors.Accent2, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.action_pull_phone),
                            style = MaterialTheme.typography.labelLarge,
                            color = BasColors.Text,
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
                    color = BasColors.Text,
                )
                studioState.recentProjects.forEach { rec ->
                    Surface(
                        onClick = { onOpenRecent(rec) },
                        shape = RoundedCornerShape(18.dp),
                        color = BasColors.SurfaceRaised,
                        border = BorderStroke(1.dp, BasColors.Line),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BasColors.SurfaceSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Movie, contentDescription = null, tint = BasColors.Accent, modifier = Modifier.size(22.dp))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    rec.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = BasColors.Text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(String.format(Locale.US, "%.1fs", rec.durationSec))
                                    StatusPill("${rec.sourceCount}x", BasColors.Accent2)
                                }
                            }
                            IconButton(onClick = { onDeleteRecent(rec.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Muted, modifier = Modifier.size(20.dp))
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
) {
    val project = studioState.project
    val presetPairs = remember(appState.deviceProbe?.resolution) {
        buildList<Pair<String, Pair<Int, Int>>> {
            add("720×1600" to (720 to 1600))
            add("1080×2400" to (1080 to 2400))
            add("1440×3200" to (1440 to 3200))
            appState.deviceProbe?.resolution?.split('x')?.takeIf { it.size == 2 }?.let { parts ->
                val pw = parts[0].toIntOrNull()
                val ph = parts[1].toIntOrNull()
                if (pw != null && ph != null && none { it.second == (pw to ph) }) {
                    add("${pw}×${ph}" to (pw to ph))
                }
            }
        }
    }
    val matchesPreset = presetPairs.any { it.second.first == project.output.width && it.second.second == project.output.height }
    var showCustomRes by remember { mutableStateOf(!matchesPreset) }
    var customWidthText by remember(project.output.width) { mutableStateOf(project.output.width.toString()) }
    var customHeightText by remember(project.output.height) { mutableStateOf(project.output.height.toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.studio_output_title), style = MaterialTheme.typography.titleLarge, color = BasColors.Text)

        OutlinedTextField(
            value = project.output.name,
            onValueChange = { v -> studioViewModel.updateOutput { it.copy(name = v) } },
            label = { Text(stringResource(R.string.studio_output_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text(stringResource(R.string.studio_resolution_presets), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presetPairs.forEach { (label, pair) ->
                FilterChip(
                    selected = !showCustomRes && project.output.width == pair.first && project.output.height == pair.second,
                    onClick = {
                        showCustomRes = false
                        studioViewModel.updateOutput { it.copy(width = pair.first, height = pair.second) }
                    },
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
                        val digits = raw.filter { it.isDigit() }.take(4)
                        customWidthText = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed in 64..4096) {
                            studioViewModel.updateOutput { it.copy(width = parsed) }
                        }
                    },
                    label = { Text(stringResource(R.string.resolution_width)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = customHeightText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        customHeightText = digits
                        val parsed = digits.toIntOrNull()
                        if (parsed != null && parsed in 64..4096) {
                            studioViewModel.updateOutput { it.copy(height = parsed) }
                        }
                    },
                    label = { Text(stringResource(R.string.resolution_height)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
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
            onValueChange = { v -> studioViewModel.updateOutput { it.copy(fps = v.toInt().coerceIn(1, 60)) } },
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
                onValueChange = { v -> studioViewModel.updateOutput { it.copy(jpegQuality = v.toInt().coerceIn(45, 100)) } },
                valueRange = 45f..100f,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            StatusPill("${project.output.width}×${project.output.height}")
            StatusPill("${studioState.estimate.estimatedFrames} frames", BasColors.Accent2)
            StatusPill("~${formatBytes(studioState.estimate.estimatedSizeBytes)}", BasColors.Success)
        }

        studioState.estimate.diagnostics.forEach { diag ->
            val color = when (diag.severity) {
                DiagnosticSeverity.BLOCKED -> BasColors.Danger
                DiagnosticSeverity.WARNING -> BasColors.Warning
                DiagnosticSeverity.INFO -> BasColors.Muted
            }
            Text(diag.message, style = MaterialTheme.typography.bodySmall, color = color)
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
                    colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.studio_apply_phone))
                }
                Button(
                    onClick = { studioViewModel.buildAndDeliver(onTestBuiltZip) },
                    enabled = canExport,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent2, contentColor = BasColors.BgDeep),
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

        Spacer(Modifier.height(14.dp))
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
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = String.format(Locale.US, "%.2fs", timeSec),
            style = MaterialTheme.typography.labelSmall,
            color = BasColors.Text,
            fontSize = 10.sp,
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
    val tint = if (selected) BasColors.Accent else BasColors.TextSoft
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) BasColors.Accent.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}
