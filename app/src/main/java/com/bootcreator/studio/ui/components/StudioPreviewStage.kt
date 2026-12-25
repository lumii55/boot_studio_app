package com.bootcreator.studio.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bootcreator.studio.core.media.CompositionLayer
import com.bootcreator.studio.core.media.CompositionLayerKind
import com.bootcreator.studio.core.media.FramingMode
import com.bootcreator.studio.core.media.LayerFontFamily
import com.bootcreator.studio.core.media.LayerTextAlign
import com.bootcreator.studio.core.media.SourceMediaType
import com.bootcreator.studio.core.media.StudioSource
import com.bootcreator.studio.ui.theme.BasColors
import com.bootcreator.studio.ui.theme.FredokaFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ActiveSourceSlice(
    val source: StudioSource,
    val startMasterSec: Float,
    val localTimeSec: Float,
)

fun resolveActiveSourceSlice(sources: List<StudioSource>, masterTimeSec: Float): ActiveSourceSlice? {
    if (sources.isEmpty()) return null
    var acc = 0f
    for (src in sources) {
        val end = acc + src.durationSec
        if (masterTimeSec <= end + 0.001f) {
            return ActiveSourceSlice(
                source = src,
                startMasterSec = acc,
                localTimeSec = (masterTimeSec - acc).coerceIn(0f, src.durationSec),
            )
        }
        acc = end
    }
    val last = sources.last()
    val start = (acc - last.durationSec).coerceAtLeast(0f)
    return ActiveSourceSlice(last, start, last.durationSec)
}

@Composable
fun StudioPreviewStage(
    sources: List<StudioSource>,
    playheadSec: Float,
    totalDurationSec: Float,
    isPlaying: Boolean,
    muted: Boolean,
    outputWidth: Int,
    outputHeight: Int,
    framingMode: FramingMode,
    focusX: Float,
    focusY: Float,
    layers: List<CompositionLayer>,
    selectedLayerId: String?,
    fallbackBitmap: Bitmap?,
    onPlaybackTick: (Float) -> Unit,
    onPlaybackEnded: () -> Unit,
    onDragPreview: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Black,
    interactive: Boolean = true,
    showDeviceChrome: Boolean = true,
    onDragStart: () -> Unit = {},
) {
    val activeSlice = remember(sources, playheadSec) { resolveActiveSourceSlice(sources, playheadSec) }
    val aspect = (outputWidth.toFloat() / outputHeight.coerceAtLeast(1).toFloat()).coerceIn(0.42f, 1.75f)
    val isVideo = activeSlice?.source?.type == SourceMediaType.VIDEO
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragPreview by rememberUpdatedState(onDragPreview)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .background(BasColors.Surface)
            .border(
                width = 1.5.dp,
                brush = androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(
                        BasColors.Accent.copy(alpha = 0.5f),
                        BasColors.Line,
                        BasColors.Accent2.copy(alpha = 0.45f),
                    )
                ),
                shape = RoundedCornerShape(26.dp),
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .aspectRatio(aspect, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(20.dp))
                .background(backgroundColor)
                .then(
                    if (interactive) {
                        Modifier.pointerInput(selectedLayerId) {
                            detectDragGestures(
                                onDragStart = { latestOnDragStart() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val w = size.width.coerceAtLeast(1).toFloat()
                                    val h = size.height.coerceAtLeast(1).toFloat()
                                    latestOnDragPreview(dragAmount.x / w, dragAmount.y / h)
                                },
                            )
                        }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center,
        ) {
            val boxWidthPx = with(LocalDensity.current) { maxWidth.toPx() }
            val boxHeightPx = with(LocalDensity.current) { maxHeight.toPx() }

            if (activeSlice != null && isVideo) {
                HardwareVideoSurface(
                    source = activeSlice.source,
                    startMasterSec = activeSlice.startMasterSec,
                    localTimeSec = activeSlice.localTimeSec,
                    totalDurationSec = totalDurationSec,
                    isPlaying = isPlaying,
                    muted = muted,
                    framingMode = framingMode,
                    focusX = focusX,
                    focusY = focusY,
                    onPlaybackTick = onPlaybackTick,
                    onSourceCompleted = {
                        val nextStart = activeSlice.startMasterSec + activeSlice.source.durationSec
                        if (nextStart >= totalDurationSec - 0.04f) {
                            onPlaybackTick(0f)
                            onPlaybackEnded()
                        } else {
                            onPlaybackTick(nextStart + 0.01f)
                        }
                    },
                )
            } else if (fallbackBitmap != null && !fallbackBitmap.isRecycled) {
                Image(
                    bitmap = fallbackBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            val quantizedTick = (playheadSec * 30f).roundToInt()
            val activeLayers = remember(layers, quantizedTick) {
                layers.filter {
                    it.visible && playheadSec >= it.startSec - 0.01f && playheadSec <= it.endSec + 0.01f
                }
            }
            activeLayers.forEach { layer ->
                PreviewLayerOverlay(
                    layer = layer,
                    playheadSec = playheadSec,
                    selected = interactive && layer.id == selectedLayerId,
                    boxWidthPx = boxWidthPx,
                    boxHeightPx = boxHeightPx,
                )
            }

            if (showDeviceChrome) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                        .size(width = 30.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 5.dp)
                        .size(width = 42.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(BasColors.Accent.copy(alpha = 0.35f)),
                )
            }
        }
    }
}

@Composable
private fun HardwareVideoSurface(
    source: StudioSource,
    startMasterSec: Float,
    localTimeSec: Float,
    totalDurationSec: Float,
    isPlaying: Boolean,
    muted: Boolean,
    framingMode: FramingMode,
    focusX: Float,
    focusY: Float,
    onPlaybackTick: (Float) -> Unit,
    onSourceCompleted: () -> Unit,
) {
    val latestOnTick by rememberUpdatedState(onPlaybackTick)
    val latestOnCompleted by rememberUpdatedState(onSourceCompleted)
    val latestStartMaster by rememberUpdatedState(startMasterSec)
    val latestTotalDuration by rememberUpdatedState(totalDurationSec)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestLocalTime by rememberUpdatedState(localTimeSec)
    val latestMuted by rememberUpdatedState(muted)
    val latestFraming by rememberUpdatedState(framingMode)
    val latestFocusX by rememberUpdatedState(focusX)
    val latestFocusY by rememberUpdatedState(focusY)

    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var surfaceRef by remember { mutableStateOf<Surface?>(null) }
    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var prepared by remember { mutableStateOf(false) }
    var videoW by remember { mutableIntStateOf(source.width.coerceAtLeast(1)) }
    var videoH by remember { mutableIntStateOf(source.height.coerceAtLeast(1)) }
    var lastReportedPosMs by remember { mutableIntStateOf(-1) }

    fun applyTransform() {
        val tv = textureViewRef ?: return
        if (tv.width <= 0 || tv.height <= 0 || videoW <= 0 || videoH <= 0) return
        val matrix = computeFramingMatrix(
            viewW = tv.width.toFloat(),
            viewH = tv.height.toFloat(),
            videoW = videoW.toFloat(),
            videoH = videoH.toFloat(),
            mode = latestFraming,
            focusX = latestFocusX,
            focusY = latestFocusY,
        )
        tv.setTransform(matrix)
        tv.invalidate()
    }

    DisposableEffect(source.filePath) {
        prepared = false
        lastReportedPosMs = -1
        val mp = MediaPlayer()
        playerRef = mp
        runCatching {
            mp.setDataSource(source.filePath)
            mp.setOnErrorListener { _, _, _ -> true }
            mp.setOnVideoSizeChangedListener { _, w, h ->
                if (w > 0 && h > 0) {
                    videoW = w
                    videoH = h
                    applyTransform()
                }
            }
            mp.setOnPreparedListener { readyPlayer ->
                prepared = true
                if (readyPlayer.videoWidth > 0 && readyPlayer.videoHeight > 0) {
                    videoW = readyPlayer.videoWidth
                    videoH = readyPlayer.videoHeight
                }
                val vol = if (latestMuted) 0f else 1f
                readyPlayer.setVolume(vol, vol)
                val targetMs = (latestLocalTime * 1000f).roundToInt().coerceAtLeast(0)
                runCatching { readyPlayer.seekTo(targetMs.toLong(), MediaPlayer.SEEK_CLOSEST) }
                applyTransform()
                if (latestIsPlaying) {
                    readyPlayer.start()
                }
            }
            mp.setOnCompletionListener {
                if (latestIsPlaying) {
                    latestOnCompleted()
                }
            }
            surfaceRef?.let { mp.setSurface(it) }
            mp.prepareAsync()
        }
        onDispose {
            prepared = false
            playerRef = null
            runCatching { mp.setOnPreparedListener(null) }
            runCatching { mp.setOnCompletionListener(null) }
            runCatching { mp.setOnErrorListener(null) }
            runCatching { mp.setOnVideoSizeChangedListener(null) }
            runCatching { mp.setSurface(null) }
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
    }

    LaunchedEffect(framingMode, focusX, focusY, videoW, videoH, prepared) {
        applyTransform()
    }

    LaunchedEffect(muted, prepared) {
        val mp = playerRef ?: return@LaunchedEffect
        if (!prepared) return@LaunchedEffect
        val vol = if (muted) 0f else 1f
        runCatching { mp.setVolume(vol, vol) }
    }

    LaunchedEffect(isPlaying, prepared) {
        val mp = playerRef ?: return@LaunchedEffect
        if (!prepared) return@LaunchedEffect
        if (isPlaying) {
            if (!mp.isPlaying) {
                val targetMs = (latestLocalTime * 1000f).roundToInt().coerceAtLeast(0)
                if (abs(mp.currentPosition - targetMs) > 120) {
                    runCatching { mp.seekTo(targetMs.toLong(), MediaPlayer.SEEK_CLOSEST) }
                }
                runCatching { mp.start() }
            }
        } else {
            if (mp.isPlaying) {
                runCatching { mp.pause() }
            }
        }
    }

    LaunchedEffect(localTimeSec, isPlaying, prepared) {
        val mp = playerRef ?: return@LaunchedEffect
        if (!prepared || isPlaying) return@LaunchedEffect
        val targetMs = (localTimeSec * 1000f).roundToInt().coerceAtLeast(0)
        if (abs(targetMs - lastReportedPosMs) > 16) {
            lastReportedPosMs = targetMs
            runCatching { mp.seekTo(targetMs.toLong(), MediaPlayer.SEEK_CLOSEST) }
        }
    }

    LaunchedEffect(isPlaying, prepared, source.filePath) {
        if (!isPlaying || !prepared) return@LaunchedEffect
        while (isActive) {
            val mp = playerRef
            if (mp != null && prepared) {
                val posMs = runCatching { mp.currentPosition }.getOrDefault(-1)
                if (posMs >= 0) {
                    lastReportedPosMs = posMs
                    val master = (latestStartMaster + posMs / 1000f).coerceIn(0f, latestTotalDuration)
                    latestOnTick(master)
                }
            }
            delay(16L)
        }
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = true
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                        surfaceRef?.release()
                        val s = Surface(st)
                        surfaceRef = s
                        runCatching { playerRef?.setSurface(s) }
                        applyTransform()
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                        applyTransform()
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        runCatching { playerRef?.setSurface(null) }
                        surfaceRef?.release()
                        surfaceRef = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
                textureViewRef = this
            }
        },
        modifier = Modifier.fillMaxSize(),
    )
}

@Composable
private fun PreviewLayerOverlay(
    layer: CompositionLayer,
    playheadSec: Float,
    selected: Boolean,
    boxWidthPx: Float,
    boxHeightPx: Float,
) {
    val density = LocalDensity.current
    val eval = layer.evaluateAt(playheadSec)
    val cx = boxWidthPx * eval.xFraction.coerceIn(0f, 1f)
    val cy = boxHeightPx * eval.yFraction.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(eval.opacity.coerceIn(0f, 1f)),
    ) {
        when (layer.kind) {
            CompositionLayerKind.TEXT -> {
                val baseScale = min(boxWidthPx, boxHeightPx) / 720f
                val textSizePx = (layer.fontSizeSp * baseScale * eval.scale.coerceIn(0.2f, 5f)).coerceIn(8f, 320f)
                val fontSp = with(density) { textSizePx.toSp() }
                val fontFamily = when (layer.fontFamily) {
                    LayerFontFamily.FREDOKA -> FredokaFontFamily
                    LayerFontFamily.SANS -> FontFamily.SansSerif
                    LayerFontFamily.SERIF -> FontFamily.Serif
                    LayerFontFamily.MONO -> FontFamily.Monospace
                }
                val align = when (layer.textAlign) {
                    LayerTextAlign.LEFT -> TextAlign.Start
                    LayerTextAlign.CENTER -> TextAlign.Center
                    LayerTextAlign.RIGHT -> TextAlign.End
                }
                var measuredW by remember { mutableIntStateOf(0) }
                var measuredH by remember { mutableIntStateOf(0) }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                x = (cx - measuredW / 2f).roundToInt(),
                                y = (cy - measuredH / 2f).roundToInt(),
                            )
                        }
                        .graphicsLayer { rotationZ = eval.rotationDeg }
                        .then(
                            if (selected) {
                                Modifier.border(1.5.dp, BasColors.Accent, RoundedCornerShape(8.dp))
                            } else {
                                Modifier
                            }
                        )
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = layer.text,
                        color = Color(layer.colorArgb),
                        textAlign = align,
                        modifier = Modifier
                            .onSizeChanged {
                                measuredW = it.width
                                measuredH = it.height
                            },
                        style = TextStyle(
                            fontFamily = fontFamily,
                            fontSize = fontSp,
                            fontWeight = if (layer.bold) FontWeight.Bold else FontWeight.Normal,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.75f),
                                offset = Offset(0f, textSizePx * 0.06f),
                                blurRadius = textSizePx * 0.12f,
                            ),
                        ),
                    )
                }
            }
            CompositionLayerKind.IMAGE -> {
                val imgBmp by produceState<ImageBitmap?>(initialValue = null, layer.imagePath) {
                    value = withContext(Dispatchers.IO) {
                        val path = layer.imagePath
                        if (!path.isNullOrBlank() && File(path).isFile) {
                            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeFile(path, bounds)
                            var sample = 1
                            while (bounds.outWidth / (sample * 2) >= 1024 || bounds.outHeight / (sample * 2) >= 1024) {
                                sample *= 2
                            }
                            BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
                        } else {
                            null
                        }
                    }
                }
                val bmp = imgBmp ?: return
                val basePx = min(boxWidthPx, boxHeightPx) * 0.35f * eval.scale.coerceIn(0.1f, 5f)
                val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                val drawW = if (ratio >= 1f) basePx else basePx * ratio
                val drawH = if (ratio >= 1f) basePx / ratio else basePx
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset {
                            IntOffset(
                                x = (cx - drawW / 2f).roundToInt(),
                                y = (cy - drawH / 2f).roundToInt(),
                            )
                        }
                        .size(
                            width = with(density) { drawW.toDp() },
                            height = with(density) { drawH.toDp() },
                        )
                        .graphicsLayer { rotationZ = eval.rotationDeg }
                        .then(
                            if (selected) {
                                Modifier
                                    .border(1.5.dp, BasColors.Accent, RoundedCornerShape(6.dp))
                                    .padding(2.dp)
                            } else {
                                Modifier
                            }
                        ),
                ) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

private fun computeFramingMatrix(
    viewW: Float,
    viewH: Float,
    videoW: Float,
    videoH: Float,
    mode: FramingMode,
    focusX: Float,
    focusY: Float,
): Matrix {
    val matrix = Matrix()
    when (mode) {
        FramingMode.STRETCH -> Unit
        FramingMode.FIT -> {
            val scale = min(viewW / videoW, viewH / videoH)
            val drawnW = videoW * scale
            val drawnH = videoH * scale
            val sx = drawnW / viewW
            val sy = drawnH / viewH
            val tx = (viewW - drawnW) * focusX.coerceIn(0f, 1f)
            val ty = (viewH - drawnH) * focusY.coerceIn(0f, 1f)
            matrix.setScale(sx, sy)
            matrix.postTranslate(tx, ty)
        }
        FramingMode.FILL -> {
            val scale = max(viewW / videoW, viewH / videoH)
            val drawnW = videoW * scale
            val drawnH = videoH * scale
            val sx = drawnW / viewW
            val sy = drawnH / viewH
            val tx = -(drawnW - viewW) * focusX.coerceIn(0f, 1f)
            val ty = -(drawnH - viewH) * focusY.coerceIn(0f, 1f)
            matrix.setScale(sx, sy)
            matrix.postTranslate(tx, ty)
        }
    }
    return matrix
}
