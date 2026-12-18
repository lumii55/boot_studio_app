package com.bootcreator.studio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    studioState: StudioUiState,
    appState: BasUiState,
    studioViewModel: StudioViewModel,
    onApplyBuiltZip: (File, String) -> Unit,
    onTestBuiltZip: (File, String) -> Unit,
) {
    var toolTab by remember { mutableIntStateOf(0) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var textDraft by remember { mutableStateOf("") }
    var pendingAudioSection by remember { mutableStateOf(AudioSection.LOOP) }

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.studio_title), style = MaterialTheme.typography.headlineMedium, color = BasColors.Text)
                Text(
                    text = if (project.sources.isEmpty()) stringResource(R.string.studio_subtitle) else project.projectName,
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.Muted,
                )
            }
            Row {
                IconButton(onClick = studioViewModel::undo, enabled = studioState.canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = if (studioState.canUndo) BasColors.Accent else BasColors.Muted)
                }
                IconButton(onClick = studioViewModel::redo, enabled = studioState.canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = null, tint = if (studioState.canRedo) BasColors.Accent else BasColors.Muted)
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { mediaPicker.launch(arrayOf("video/*", "image/*", "application/zip")) },
                        enabled = !studioState.busy,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_import_media))
                    }
                    OutlinedButton(
                        onClick = { openProjectPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                        enabled = !studioState.busy,
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_open_project))
                    }
                }
                if (project.sources.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { saveProjectPicker.launch("${project.output.name}.basproject") },
                            enabled = !studioState.busy,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.studio_save_project))
                        }
                        OutlinedButton(
                            onClick = studioViewModel::newProject,
                            enabled = !studioState.busy,
                        ) {
                            Text(stringResource(R.string.studio_new_project))
                        }
                    }
                }
            }
        }

        if (project.sources.isEmpty()) {
            if (studioState.recentProjects.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
                    border = BorderStroke(1.dp, BasColors.Line),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(stringResource(R.string.studio_recent_projects), style = MaterialTheme.typography.titleMedium, color = BasColors.Text)
                        studioState.recentProjects.forEach { rec ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.name, style = MaterialTheme.typography.bodyMedium, color = BasColors.Text)
                                    Text(
                                        "${rec.sourceCount} · ${String.format(Locale.US, "%.1fs", rec.durationSec)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BasColors.Muted,
                                    )
                                }
                                TextButton(onClick = { studioViewModel.openRecentProject(rec) }) {
                                    Text(stringResource(R.string.action_open))
                                }
                                IconButton(onClick = { studioViewModel.deleteRecentProject(rec.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
                                }
                            }
                        }
                    }
                }
            }
            return
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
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

                Text(
                    text = if (studioState.selectedLayerId != null) {
                        stringResource(R.string.studio_drag_layer_hint)
                    } else {
                        stringResource(R.string.studio_drag_focus_hint)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = BasColors.Muted,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = studioViewModel::togglePlayback,
                        colors = ButtonDefaults.buttonColors(containerColor = BasColors.Accent, contentColor = BasColors.BgDeep),
                    ) {
                        Icon(if (studioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (studioState.isPlaying) stringResource(R.string.action_pause) else stringResource(R.string.action_play))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = studioViewModel::toggleMuted) {
                            Icon(
                                imageVector = if (studioState.muted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                tint = BasColors.TextSoft,
                            )
                        }
                        IconButton(onClick = studioViewModel::resetFocus) {
                            Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, tint = BasColors.TextSoft)
                        }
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

                if (!project.advancedPartsEnabled) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val m = project.markers
                        MarkerButton(
                            label = "1. Intro ${String.format(Locale.US, "%.2fs", m.introStart)}",
                            color = BasColors.Accent,
                            onClick = { studioViewModel.markSection(MarkerSlot.INTRO_START) },
                        )
                        MarkerButton(
                            label = "2. Loop ${String.format(Locale.US, "%.2fs", m.loopStart)}",
                            color = BasColors.Success,
                            onClick = { studioViewModel.markSection(MarkerSlot.LOOP_START) },
                        )
                        MarkerButton(
                            label = "3. ${stringResource(R.string.marker_loop_end)} ${String.format(Locale.US, "%.2fs", m.loopEnd)}",
                            color = BasColors.Warning,
                            onClick = { studioViewModel.markSection(MarkerSlot.LOOP_END) },
                        )
                        MarkerButton(
                            label = "4. Outro ${String.format(Locale.US, "%.2fs", m.outroEnd)}",
                            color = BasColors.Danger,
                            onClick = { studioViewModel.markSection(MarkerSlot.OUTRO_END) },
                        )
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TabRow(
                    selectedTabIndex = toolTab,
                    containerColor = BasColors.SurfaceSoft,
                    contentColor = BasColors.Accent,
                ) {
                    Tab(selected = toolTab == 0, onClick = { toolTab = 0 }, text = { Text(stringResource(R.string.tool_sources)) })
                    Tab(selected = toolTab == 1, onClick = { toolTab = 1 }, text = { Text(stringResource(R.string.tool_layers)) })
                    Tab(selected = toolTab == 2, onClick = { toolTab = 2 }, text = { Text(stringResource(R.string.tool_audio)) })
                    Tab(selected = toolTab == 3, onClick = { toolTab = 3 }, text = { Text(stringResource(R.string.tool_parts)) })
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (toolTab) {
                        0 -> {
                            Text(stringResource(R.string.studio_master_sequence), style = MaterialTheme.typography.titleSmall, color = BasColors.Text)
                            project.sources.forEachIndexed { idx, src ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${idx + 1}. ${src.name}", color = BasColors.Text, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "${src.type.name} · ${src.width}×${src.height} · ${String.format(Locale.US, "%.1fs", src.durationSec)}",
                                            color = BasColors.Muted,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    IconButton(onClick = { studioViewModel.moveSource(idx, -1) }, enabled = idx > 0) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null)
                                    }
                                    IconButton(onClick = { studioViewModel.moveSource(idx, 1) }, enabled = idx < project.sources.lastIndex) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null)
                                    }
                                    IconButton(onClick = { studioViewModel.removeSource(src.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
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

                        1 -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        textDraft = ""
                                        showAddTextDialog = true
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.TextFields, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(R.string.studio_add_text))
                                }
                                OutlinedButton(
                                    onClick = { overlayImagePicker.launch(arrayOf("image/*")) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.Image, contentDescription = null)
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
                                            containerColor = if (selected) BasColors.SurfaceSoft else BasColors.BgDeep,
                                        ),
                                        border = if (selected) BorderStroke(1.dp, BasColors.Accent) else null,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                TextButton(onClick = { studioViewModel.selectLayer(if (selected) null else layer.id) }) {
                                                    Icon(Icons.Rounded.Layers, contentDescription = null)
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

                        2 -> {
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
                                                    Icon(Icons.Rounded.AudioFile, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(stringResource(R.string.audio_file))
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(stringResource(R.string.studio_advanced_parts), color = BasColors.Text)
                                Switch(checked = project.advancedPartsEnabled, onCheckedChange = studioViewModel::setAdvancedPartsEnabled)
                            }
                            if (project.advancedPartsEnabled) {
                                project.parts.forEachIndexed { idx, part ->
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = BasColors.BgDeep),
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
                                                    "${part.folder} (${part.type} · ${if (part.count == 0) "∞" else "${part.count}x"} · +${part.pause}f)",
                                                    color = BasColors.Accent,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                Row {
                                                    IconButton(onClick = { studioViewModel.movePart(idx, -1) }, enabled = idx > 0) {
                                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = null)
                                                    }
                                                    IconButton(onClick = { studioViewModel.movePart(idx, 1) }, enabled = idx < project.parts.lastIndex) {
                                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = null)
                                                    }
                                                    IconButton(onClick = { studioViewModel.removePart(part.id) }) {
                                                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = BasColors.Danger)
                                                    }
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

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BasColors.SurfaceRaised),
            border = BorderStroke(1.dp, BasColors.Line),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(stringResource(R.string.studio_output_title), style = MaterialTheme.typography.titleMedium, color = BasColors.Text)

                OutlinedTextField(
                    value = project.output.name,
                    onValueChange = { v -> studioViewModel.updateOutput { it.copy(name = v) } },
                    label = { Text(stringResource(R.string.studio_output_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(stringResource(R.string.studio_framing), style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        )
                    }
                }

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

                Text("FPS: ${project.output.fps}", style = MaterialTheme.typography.labelLarge, color = BasColors.TextSoft)
                Slider(
                    value = project.output.fps.toFloat(),
                    onValueChange = { v -> studioViewModel.updateOutput { it.copy(fps = v.toInt().coerceIn(1, 60)) } },
                    valueRange = 1f..60f,
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutputImageFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = project.output.format == fmt,
                            onClick = { studioViewModel.updateOutput { it.copy(format = fmt) } },
                            label = { Text(fmt.name) },
                        )
                    }
                }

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

                studioState.exportProgress?.let { prog ->
                    Text(
                        "${prog.renderedFrames} / ${prog.totalFrames} (${(prog.fraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall,
                        color = BasColors.Accent,
                    )
                    LinearProgressIndicator(
                        progress = { prog.fraction },
                        modifier = Modifier.fillMaxWidth(),
                        color = BasColors.Accent,
                    )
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
                        onClick = { exportZipPicker.launch("${project.output.name.ifBlank { "bootanimation" }}.zip") },
                        enabled = canExport,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.studio_export_zip))
                    }
                    OutlinedButton(
                        onClick = { exportModulePicker.launch("${project.output.name.ifBlank { "bootanimation" }}_module.zip") },
                        enabled = canExport,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(stringResource(R.string.studio_export_module))
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkerButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(label, color = BasColors.Text)
    }
}
