package com.bootcreator.studio.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object FrameCompositor {

    fun composeFrame(
        sourceBitmap: Bitmap?,
        outWidth: Int,
        outHeight: Int,
        framingMode: FramingMode,
        focusX: Float,
        focusY: Float,
        layers: List<CompositionLayer>,
        timeSec: Float,
        backgroundColor: Int = Color.BLACK,
    ): Bitmap {
        val w = outWidth.coerceIn(16, 4096)
        val h = outHeight.coerceIn(16, 4096)
        val output = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(backgroundColor)

        if (sourceBitmap != null && !sourceBitmap.isRecycled && sourceBitmap.width > 0 && sourceBitmap.height > 0) {
            drawFramedBitmap(canvas, sourceBitmap, w, h, framingMode, focusX.coerceIn(0f, 1f), focusY.coerceIn(0f, 1f))
        }

        val activeLayers = layers.filter {
            it.visible && timeSec >= it.startSec - 0.001f && timeSec <= it.endSec + 0.001f
        }
        for (layer in activeLayers) {
            drawLayer(canvas, layer, w, h)
        }

        return output
    }

    private fun drawFramedBitmap(
        canvas: Canvas,
        src: Bitmap,
        dstW: Int,
        dstH: Int,
        mode: FramingMode,
        focusX: Float,
        focusY: Float,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val srcW = src.width.toFloat()
        val srcH = src.height.toFloat()
        val dstWf = dstW.toFloat()
        val dstHf = dstH.toFloat()

        when (mode) {
            FramingMode.STRETCH -> {
                canvas.drawBitmap(src, null, RectF(0f, 0f, dstWf, dstHf), paint)
            }
            FramingMode.FIT -> {
                val scale = min(dstWf / srcW, dstHf / srcH)
                val drawW = srcW * scale
                val drawH = srcH * scale
                val left = (dstWf - drawW) * focusX
                val top = (dstHf - drawH) * focusY
                canvas.drawBitmap(src, null, RectF(left, top, left + drawW, top + drawH), paint)
            }
            FramingMode.FILL -> {
                val scale = max(dstWf / srcW, dstHf / srcH)
                val cropW = (dstWf / scale).coerceAtMost(srcW)
                val cropH = (dstHf / scale).coerceAtMost(srcH)
                val srcLeft = ((srcW - cropW) * focusX).roundToInt().coerceIn(0, (srcW - cropW).roundToInt().coerceAtLeast(0))
                val srcTop = ((srcH - cropH) * focusY).roundToInt().coerceIn(0, (srcH - cropH).roundToInt().coerceAtLeast(0))
                val srcRect = Rect(
                    srcLeft,
                    srcTop,
                    (srcLeft + cropW.roundToInt()).coerceAtMost(src.width),
                    (srcTop + cropH.roundToInt()).coerceAtMost(src.height),
                )
                canvas.drawBitmap(src, srcRect, RectF(0f, 0f, dstWf, dstHf), paint)
            }
        }
    }

    private fun drawLayer(canvas: Canvas, layer: CompositionLayer, dstW: Int, dstH: Int) {
        val alpha = (layer.opacity.coerceIn(0f, 1f) * 255f).roundToInt()
        if (alpha <= 0) return
        val cx = dstW * layer.xFraction.coerceIn(0f, 1f)
        val cy = dstH * layer.yFraction.coerceIn(0f, 1f)

        when (layer.kind) {
            CompositionLayerKind.TEXT -> {
                val content = layer.text.trim()
                if (content.isEmpty()) return
                val baseScale = min(dstW, dstH) / 720f
                val textSizePx = (layer.fontSizeSp * baseScale * layer.scale.coerceIn(0.2f, 5f)).coerceIn(12f, 480f)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = layer.colorArgb
                    this.alpha = alpha
                    textSize = textSizePx
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    setShadowLayer(textSizePx * 0.12f, 0f, textSizePx * 0.06f, Color.argb((alpha * 0.7f).roundToInt(), 0, 0, 0))
                }
                val lines = content.split('\n')
                val lineHeight = paint.fontSpacing
                val startY = cy - ((lines.size - 1) * lineHeight / 2f) - ((paint.descent() + paint.ascent()) / 2f)
                lines.forEachIndexed { idx, line ->
                    canvas.drawText(line, cx, startY + idx * lineHeight, paint)
                }
            }
            CompositionLayerKind.IMAGE -> {
                val path = layer.imagePath ?: return
                val file = File(path)
                if (!file.isFile) return
                val img = BitmapFactory.decodeFile(file.absolutePath) ?: return
                try {
                    val baseTarget = min(dstW, dstH) * 0.35f * layer.scale.coerceIn(0.1f, 5f)
                    val ratio = img.width.toFloat() / img.height.coerceAtLeast(1).toFloat()
                    val drawW = if (ratio >= 1f) baseTarget else baseTarget * ratio
                    val drawH = if (ratio >= 1f) baseTarget / ratio else baseTarget
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        this.alpha = alpha
                    }
                    val rect = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
                    canvas.drawBitmap(img, null, rect, paint)
                } finally {
                    img.recycle()
                }
            }
        }
    }

    fun encodeFrame(bitmap: Bitmap, format: OutputImageFormat, jpegQuality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        when (format) {
            OutputImageFormat.PNG -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            OutputImageFormat.JPEG -> bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(40, 100), out)
        }
        return out.toByteArray()
    }
}
