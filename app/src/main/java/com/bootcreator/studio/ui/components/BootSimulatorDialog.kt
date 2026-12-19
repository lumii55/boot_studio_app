package com.bootcreator.studio.ui.components

import android.graphics.Bitmap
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
                val repeats = if (part.count <= 0) 2 else part.count.coerceIn(1, 3)
                val baseLabel = when (part.id) {
                    "simple_intro" -> introLabel
                    "simple_loop" -> loopLabel
                    "simple_outro" -> outroLabel
                    else -> part.folder
                }
                for (r in 1..repeats) {
                    val label = if (repeats > 1) "$baseLabel ($r/$repeats)" else baseLabel
                    add(SimSegment(label, part.startSec, part.endSec))
                }
            }
        }
    }

    var runCounter by remember { mutableIntStateOf(0) }
    var simTimeSec by remember { mutableFloatStateOf(segments.firstOrNull()?.startSec ?: 0f) }
    var currentPhaseLabel by remember { mutableStateOf(segments.firstOrNull()?.label ?: "") }
    var finished by remember { mutableStateOf(false) }
    var fallbackBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val session = remember { MediaFrameSession() }

    DisposableEffect(Unit) {
        onDispose {
            session.close()
        }
    }

    LaunchedEffect(runCounter, segments) {
        if (segments.isEmpty()) {
            finished = true
            return@LaunchedEffect
        }
        finished = false
        val fps = project.output.fps.coerceIn(12, 60)
        val stepMs = (1000L / fps).coerceAtLeast(16L)
        val stepSec = stepMs / 1000f

        for (seg in segments) {
            currentPhaseLabel = seg.label
            var t = seg.startSec
            while (isActive && t <= seg.endSec) {
                simTimeSec = t
                val active = resolveActiveSourceSlice(project.sources, t)
                if (active != null && active.source.type != SourceMediaType.VIDEO) {
                    val bmp = withContext(Dispatchers.IO) {
                        val ratio = project.output.width.toFloat() / project.output.height.coerceAtLeast(1).toFloat()
                        val previewH = 480
                        val previewW = (previewH * ratio).toInt().coerceIn(160, 640)
                        val raw = session.extractMasterFrame(project.sources, t, maxDimension = 640, exact = false)
                        val composed = FrameCompositor.composeFrame(
                            sourceBitmap = raw,
                            outWidth = previewW,
                            outHeight = previewH,
                            framingMode = project.output.framingMode,
                            focusX = project.output.focusX,
                            focusY = project.output.focusY,
                            layers = emptyList(),
                            timeSec = t,
                        )
                        raw?.recycle()
                        composed
                    }
                    fallbackBitmap = bmp
                }
                delay(stepMs)
                t += stepSec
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
                    sources = project.sources,
                    playheadSec = simTimeSec,
                    totalDurationSec = project.totalDurationSec.coerceAtLeast(0.1f),
                    isPlaying = false,
                    muted = true,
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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = { runCounter++ },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BasColors.Accent,
                        contentColor = BasColors.OnAccent,
                    ),
                ) {
                    Icon(Icons.Rounded.Replay, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sim_replay))
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_close), color = Color.White)
                }
            }
        }
    }
}
