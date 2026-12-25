package com.bootcreator.studio.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootcreator.studio.R
import com.bootcreator.studio.core.media.SimpleMarkers
import com.bootcreator.studio.ui.theme.BasColors
import com.bootcreator.studio.ui.theme.BasRadius
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun CapCutTimeline(
    filmstrip: List<Bitmap>,
    playheadSec: Float,
    totalDurationSec: Float,
    markers: SimpleMarkers,
    showSimpleMarkers: Boolean,
    onScrubStart: () -> Unit,
    onSeekTo: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeDuration = totalDurationSec.coerceAtLeast(0.1f)
    var zoom by remember { mutableFloatStateOf(1.4f) }
    val latestPlayhead by rememberUpdatedState(playheadSec)
    val latestOnSeek by rememberUpdatedState(onSeekTo)
    val latestOnScrubStart by rememberUpdatedState(onScrubStart)
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = String.format(Locale.US, "%.2fs / %.2fs", playheadSec, safeDuration),
                style = MaterialTheme.typography.labelLarge,
                color = BasColors.Accent,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { zoom = (zoom - 0.5f).coerceAtLeast(1.0f) },
                ) {
                    Icon(
                        Icons.Rounded.Remove,
                        contentDescription = stringResource(R.string.cd_zoom_out),
                        tint = BasColors.TextSoft,
                    )
                }
                TextButton(
                    onClick = { zoom = 1.0f },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(stringResource(R.string.timeline_fit), color = BasColors.TextSoft, style = MaterialTheme.typography.labelMedium)
                }
                IconButton(
                    onClick = { zoom = (zoom + 0.5f).coerceAtMost(4.5f) },
                ) {
                    Icon(
                        Icons.Rounded.Add,
                        contentDescription = stringResource(R.string.cd_zoom_in),
                        tint = BasColors.TextSoft,
                    )
                }
            }
        }

        val scrubCd = stringResource(R.string.cd_timeline_scrub)
        val stripAccent = Color(0xFF2ED8F6)
        val stripSuccess = Color(0xFF34D399)
        val stripWarning = Color(0xFFFBBF24)
        val stripDanger = Color(0xFFFB7185)
        val stripOnBadge = Color(0xFF06131C)
        val timelineBg = Color(0xFF0A0F18)
        val cachedThumbs = remember(filmstrip) {
            filmstrip.filter { !it.isRecycled }.map { it.asImageBitmap() }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .clip(RoundedCornerShape(BasRadius.Md))
                .background(timelineBg)
                .border(1.dp, BasColors.Line, RoundedCornerShape(BasRadius.Md))
                .semantics {
                    contentDescription = scrubCd
                },
        ) {
            val density = LocalDensity.current
            val viewportWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val stripWidthPx = viewportWidthPx * zoom
            val centerX = viewportWidthPx / 2f
            val playheadFraction = (playheadSec / safeDuration).coerceIn(0f, 1f)
            val stripOffsetPx = centerX - (playheadFraction * stripWidthPx)
            val badgeHalfWidthPx = with(density) { 10.dp.toPx() }
            val badgeTopPx = with(density) { 3.dp.roundToPx() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(safeDuration, stripWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                                latestOnScrubStart()
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                val deltaSec = -(dragAmount / stripWidthPx) * safeDuration
                                latestOnSeek((latestPlayhead + deltaSec).coerceIn(0f, safeDuration))
                            },
                        )
                    }
                    .pointerInput(safeDuration, stripWidthPx) {
                        detectTapGestures { offset ->
                            haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                            latestOnScrubStart()
                            val currentOffset = centerX - ((latestPlayhead / safeDuration).coerceIn(0f, 1f) * stripWidthPx)
                            val tappedFraction = ((offset.x - currentOffset) / stripWidthPx).coerceIn(0f, 1f)
                            latestOnSeek(tappedFraction * safeDuration)
                        }
                    },
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset(stripOffsetPx.roundToInt(), 0) }
                        .wrapContentWidth(unbounded = true, align = Alignment.Start)
                        .requiredWidth(with(density) { stripWidthPx.toDp() })
                        .fillMaxHeight()
                        .padding(top = 22.dp, bottom = 8.dp),
                ) {
                    if (cachedThumbs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp)),
                        ) {
                            cachedThumbs.forEach { thumb ->
                                Image(
                                    bitmap = thumb,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF151F2D)),
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val stepCount = (safeDuration * 2f).roundToInt().coerceIn(4, 40)
                        for (i in 0..stepCount) {
                            val x = (i.toFloat() / stepCount.toFloat()) * w
                            drawLine(
                                color = Color.White.copy(alpha = 0.22f),
                                start = Offset(x, 0f),
                                end = Offset(x, if (i % 2 == 0) 10f else 6f),
                                strokeWidth = 1.5f,
                            )
                        }

                        if (showSimpleMarkers) {
                            val f0 = (markers.introStart / safeDuration).coerceIn(0f, 1f)
                            val f1 = (markers.loopStart / safeDuration).coerceIn(f0, 1f)
                            val f2 = (markers.loopEnd / safeDuration).coerceIn(f1, 1f)
                            val f3 = (markers.outroEnd / safeDuration).coerceIn(f2, 1f)

                            if (f1 > f0) {
                                drawRect(
                                    color = stripAccent.copy(alpha = 0.32f),
                                    topLeft = Offset(f0 * w, h - 10f),
                                    size = Size((f1 - f0) * w, 10f),
                                )
                            }
                            if (f2 > f1) {
                                drawRect(
                                    color = stripSuccess.copy(alpha = 0.36f),
                                    topLeft = Offset(f1 * w, h - 10f),
                                    size = Size((f2 - f1) * w, 10f),
                                )
                            }
                            if (f3 > f2) {
                                drawRect(
                                    color = stripDanger.copy(alpha = 0.32f),
                                    topLeft = Offset(f2 * w, h - 10f),
                                    size = Size((f3 - f2) * w, 10f),
                                )
                            }

                            val markerPins = listOf(
                                Triple(f0, stripAccent, "1"),
                                Triple(f1, stripSuccess, "2"),
                                Triple(f2, stripWarning, "3"),
                                Triple(f3, stripDanger, "4"),
                            )
                            markerPins.forEach { (frac, color, _) ->
                                val mx = frac * w
                                drawLine(
                                    color = color,
                                    start = Offset(mx, 0f),
                                    end = Offset(mx, h),
                                    strokeWidth = 3.5f,
                                )
                                drawCircle(
                                    color = color,
                                    radius = 6f,
                                    center = Offset(mx, 0f),
                                )
                            }
                        }
                    }
                }

                if (showSimpleMarkers) {
                    val pins = listOf(
                        Pair(markers.introStart, Triple(stripAccent, stripOnBadge, "1")),
                        Pair(markers.loopStart, Triple(stripSuccess, stripOnBadge, "2")),
                        Pair(markers.loopEnd, Triple(stripWarning, stripOnBadge, "3")),
                        Pair(markers.outroEnd, Triple(stripDanger, stripOnBadge, "4")),
                    )
                    pins.forEach { (sec, style) ->
                        val (color, onColor, badge) = style
                        val frac = (sec / safeDuration).coerceIn(0f, 1f)
                        val pinX = stripOffsetPx + frac * stripWidthPx
                        if (pinX in -badgeHalfWidthPx..(viewportWidthPx + badgeHalfWidthPx)) {
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset((pinX - badgeHalfWidthPx).roundToInt(), badgeTopPx) }
                                    .width(20.dp)
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badge,
                                    color = onColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(2.5.dp)
                        .fillMaxHeight()
                        .background(Color.White),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .width(10.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp))
                        .background(Color.White),
                )
            }
        }

        if (showSimpleMarkers) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LegendDot("1 ${stringResource(R.string.sim_phase_intro)}", BasColors.Accent)
                LegendDot("2 ${stringResource(R.string.sim_phase_loop)}", BasColors.Success)
                LegendDot("3 ${stringResource(R.string.marker_loop_end)}", BasColors.Warning)
                LegendDot("4 ${stringResource(R.string.sim_phase_outro)}", BasColors.Danger)
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = BasColors.Muted)
    }
}
