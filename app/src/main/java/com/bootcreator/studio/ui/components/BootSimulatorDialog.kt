package com.bootcreator.studio.ui.components

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bootcreator.studio.R
import com.bootcreator.studio.core.media.FrameCompositor
import com.bootcreator.studio.core.media.MediaFrameSession
import com.bootcreator.studio.core.media.PartAudioMode
import com.bootcreator.studio.core.media.SourceMediaType
import com.bootcreator.studio.core.media.StudioPart
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import com.bootcreator.studio.ui.theme.BasColors
import com.bootcreator.studio.ui.theme.BasRadius
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

private data class SimSegment(
    val label: String,
    val startSec: Float,
    val endSec: Float,
    val pauseFrames: Int,
    val sourceId: String?,
    val backgroundHex: String?,
    val playVideoAudio: Boolean,
)

@Composable
fun BootSimulatorDialog(
    project: StudioProjectSnapshot,
    parts: List<StudioPart>,
    onDismiss: () -> Unit,
) {
    val introLabel = stringResource(R.string.sim_phase_intro)
    val loopLabel = stringResource(R.string.sim_phase_loop)
    val outroLabel = stringResource(R.string.sim_phase_outro)

    val segments = remember(parts, introLabel, loopLabel, outroLabel) {
        buildList {
            for (part in parts) {
                val isInfinite = part.count <= 0
                val repeats = if (isInfinite) 2 else part.count.coerceIn(1, 3)
                val baseLabel = when (part.id) {
                    "simple_intro" -> introLabel
                    "simple_loop" -> loopLabel
                    "simple_outro" -> outroLabel
                    else -> part.folder
                }
                for (r in 1..repeats) {
                    val label = when {
                        isInfinite -> "$baseLabel ($r/$repeats ∞)"
                        repeats > 1 -> "$baseLabel ($r/$repeats)"
                        else -> baseLabel
                    }
                    add(
                        SimSegment(
                            label = label,
                            startSec = part.startSec,
                            endSec = part.endSec,
                            pauseFrames = part.pause.coerceAtLeast(0),
                            sourceId = part.sourceId,
                            backgroundHex = part.backgroundHex,
                            playVideoAudio = part.audioMode == PartAudioMode.VIDEO,
                        )
                    )
                }
            }
        }
    }

    var runCounter by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    val latestPaused by rememberUpdatedState(paused)
    var simTimeSec by remember { mutableFloatStateOf(segments.firstOrNull()?.startSec ?: 0f) }
    var currentSegIndex by remember { mutableIntStateOf(0) }
    var currentPhaseLabel by remember { mutableStateOf(segments.firstOrNull()?.label ?: "") }
    var inPauseHold by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var fallbackBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val session = remember { MediaFrameSession() }

    val currentSegment = segments.getOrNull(currentSegIndex)
    val activeSources = remember(project.sources, currentSegment?.sourceId) {
        val specific = currentSegment?.sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }
        if (specific != null) listOf(specific) else project.sources
    }
    val activeTotalDur = remember(activeSources) {
        activeSources.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(0.1f)
    }
    val activeSlice = remember(activeSources, simTimeSec) { resolveActiveSourceSlice(activeSources, simTimeSec) }
    val isVideoActive = activeSlice?.source?.type == SourceMediaType.VIDEO
    val activeBgColor = remember(currentSegment?.backgroundHex) {
        Color(FrameCompositor.parseBackgroundHex(currentSegment?.backgroundHex))
    }

    DisposableEffect(Unit) {
        onDispose {
            fallbackBitmap = null
            session.close()
        }
    }

    LaunchedEffect(runCounter, segments) {
        if (segments.isEmpty()) {
            finished = true
            return@LaunchedEffect
        }
        finished = false
        paused = false
        inPauseHold = false
        val fps = project.output.fps.coerceIn(12, 60)
        val stepMs = (1000L / fps).coerceAtLeast(16L)

        for ((idx, seg) in segments.withIndex()) {
            currentSegIndex = idx
            currentPhaseLabel = seg.label
            inPauseHold = false
            val segSources = seg.sourceId?.let { id ->
                project.sources.firstOrNull { it.id == id }?.let { listOf(it) }
            } ?: project.sources
            val segBg = FrameCompositor.parseBackgroundHex(seg.backgroundHex)
            var t = seg.startSec
            simTimeSec = t
            var lastClockMs = SystemClock.elapsedRealtime()
            var lastStaticSourceId: String? = null

            while (isActive && t <= seg.endSec) {
                if (latestPaused) {
                    delay(40L)
                    lastClockMs = SystemClock.elapsedRealtime()
                    continue
                }
                val slice = resolveActiveSourceSlice(segSources, t)
                if (slice != null && slice.source.type != SourceMediaType.VIDEO) {
                    val isStaticImage = slice.source.type == SourceMediaType.IMAGE
                    if (!isStaticImage || lastStaticSourceId != slice.source.id || fallbackBitmap == null) {
                        val bmp = withContext(Dispatchers.IO) {
                            val ratio = project.output.width.toFloat() / project.output.height.coerceAtLeast(1).toFloat()
                            val previewH = 480
                            val previewW = (previewH * ratio).toInt().coerceIn(160, 640)
                            val raw = session.extractMasterFrame(segSources, t, maxDimension = 640, exact = false)
                            try {
                                FrameCompositor.composeFrame(
                                    sourceBitmap = raw,
                                    outWidth = previewW,
                                    outHeight = previewH,
                                    framingMode = project.output.framingMode,
                                    focusX = project.output.focusX,
                                    focusY = project.output.focusY,
                                    layers = emptyList(),
                                    timeSec = t,
                                    backgroundColor = segBg,
                                )
                            } finally {
                                raw?.recycle()
                            }
                        }
                        fallbackBitmap = bmp
                        lastStaticSourceId = if (isStaticImage) slice.source.id else null
                    }
                }
                delay(stepMs)
                val now = SystemClock.elapsedRealtime()
                val elapsedSec = ((now - lastClockMs).coerceIn(0L, 200L)) / 1000f
                lastClockMs = now
                if (!latestPaused) {
                    t += elapsedSec
                    simTimeSec = t.coerceAtMost(seg.endSec)
                }
            }

            if (seg.pauseFrames > 0) {
                inPauseHold = true
                var remainingMs = (seg.pauseFrames * 1000L / fps).coerceAtMost(10_000L)
                while (isActive && remainingMs > 0L) {
                    if (!latestPaused) {
                        val sliceMs = remainingMs.coerceAtMost(40L)
                        delay(sliceMs)
                        remainingMs -= sliceMs
                    } else {
                        delay(40L)
                    }
                }
                inPauseHold = false
            }
        }
        finished = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 72.dp),
                contentAlignment = Alignment.Center,
            ) {
                StudioPreviewStage(
                    sources = activeSources,
                    playheadSec = simTimeSec,
                    totalDurationSec = activeTotalDur,
                    isPlaying = isVideoActive && !paused && !finished && !inPauseHold,
                    muted = !(currentSegment?.playVideoAudio ?: false),
                    outputWidth = project.output.width,
                    outputHeight = project.output.height,
                    framingMode = project.output.framingMode,
                    focusX = project.output.focusX,
                    focusY = project.output.focusY,
                    layers = project.layers,
                    selectedLayerId = null,
                    fallbackBitmap = fallbackBitmap,
                    onPlaybackTick = {},
                    onPlaybackEnded = {},
                    onDragPreview = { _, _ -> },
                    backgroundColor = activeBgColor,
                    interactive = false,
                    showDeviceChrome = false,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(BasRadius.Md),
                    color = Color.White.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = if (finished) stringResource(R.string.sim_phase_done) else "${stringResource(R.string.sim_title)} · $currentPhaseLabel",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = Color.White,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (finished) {
                            runCounter++
                        } else {
                            paused = !paused
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BasColors.Accent,
                        contentColor = BasColors.OnAccent,
                    ),
                ) {
                    Icon(
                        imageVector = when {
                            finished -> Icons.Rounded.Replay
                            paused -> Icons.Rounded.PlayArrow
                            else -> Icons.Rounded.Pause
                        },
                        contentDescription = null,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            finished -> stringResource(R.string.sim_replay)
                            paused -> stringResource(R.string.cd_play)
                            else -> stringResource(R.string.cd_pause)
                        }
                    )
                }
                OutlinedButton(
                    onClick = { runCounter++ },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = stringResource(R.string.sim_replay), tint = Color.White)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                ) {
                    Text(stringResource(R.string.action_close), color = Color.White)
                }
            }
        }
    }
}
