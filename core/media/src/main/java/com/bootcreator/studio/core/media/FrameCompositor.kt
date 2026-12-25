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

    fun parseBackgroundHex(hex: String?, fallback: Int = Color.BLACK): Int {
        if (hex.isNullOrBlank()) return fallback
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length != 6 && cleaned.length != 8) return fallback
        return runCatching { Color.parseColor("#$cleaned") }.getOrDefault(fallback)
    }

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
        fredokaTypeface: Typeface? = null,
        imageCache: MutableMap<String, Bitmap>? = null,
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
            drawLayer(canvas, layer, timeSec, w, h, fredokaTypeface, imageCache)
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
                val cropWi = cropW.roundToInt().coerceIn(1, src.width)
                val cropHi = cropH.roundToInt().coerceIn(1, src.height)
                val srcLeft = ((srcW - cropW) * focusX).roundToInt().coerceIn(0, (src.width - cropWi).coerceAtLeast(0))
                val srcTop = ((srcH - cropH) * focusY).roundToInt().coerceIn(0, (src.height - cropHi).coerceAtLeast(0))
                val srcRect = Rect(
                    srcLeft,
                    srcTop,
                    (srcLeft + cropWi).coerceAtMost(src.width),
                    (srcTop + cropHi).coerceAtMost(src.height),
                )
                canvas.drawBitmap(src, srcRect, RectF(0f, 0f, dstWf, dstHf), paint)
            }
        }
    }

    private fun decodeBoundedBitmap(path: String, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        val limit = maxEdge.coerceIn(128, 2048)
        while (bounds.outWidth / (sample * 2) >= limit || bounds.outHeight / (sample * 2) >= limit) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }

    private fun drawLayer(
        canvas: Canvas,
        layer: CompositionLayer,
        timeSec: Float,
        dstW: Int,
        dstH: Int,
        fredokaTypeface: Typeface?,
        imageCache: MutableMap<String, Bitmap>?,
    ) {
        val eval = layer.evaluateAt(timeSec)
        val opacity = eval.opacity.coerceIn(0f, 1f)
        val alpha = (opacity * 255f).roundToInt()
        if (alpha <= 0) return
        val cx = dstW * eval.xFraction.coerceIn(0f, 1f)
        val cy = dstH * eval.yFraction.coerceIn(0f, 1f)

        canvas.save()
        if (eval.rotationDeg != 0f) {
            canvas.rotate(eval.rotationDeg, cx, cy)
        }
        try {
            when (layer.kind) {
                CompositionLayerKind.TEXT -> {
                    val content = layer.text.trim()
                    if (content.isEmpty()) return
                    val baseScale = min(dstW, dstH) / 720f
                    val textSizePx = (layer.fontSizeSp * baseScale * eval.scale.coerceIn(0.2f, 5f)).coerceIn(12f, 480f)
                    val style = if (layer.bold) Typeface.BOLD else Typeface.NORMAL
                    val baseTypeface = when (layer.fontFamily) {
                        LayerFontFamily.FREDOKA -> fredokaTypeface ?: Typeface.SANS_SERIF
                        LayerFontFamily.SANS -> Typeface.SANS_SERIF
                        LayerFontFamily.SERIF -> Typeface.SERIF
                        LayerFontFamily.MONO -> Typeface.MONOSPACE
                    }
                    val paintAlign = when (layer.textAlign) {
                        LayerTextAlign.LEFT -> Paint.Align.LEFT
                        LayerTextAlign.CENTER -> Paint.Align.CENTER
                        LayerTextAlign.RIGHT -> Paint.Align.RIGHT
                    }
                    val combinedAlpha = ((Color.alpha(layer.colorArgb) / 255f) * opacity * 255f).roundToInt().coerceIn(0, 255)
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = layer.colorArgb
                        this.alpha = combinedAlpha
                        textSize = textSizePx
                        textAlign = paintAlign
                        typeface = Typeface.create(baseTypeface, style)
                        setShadowLayer(textSizePx * 0.12f, 0f, textSizePx * 0.06f, Color.argb((combinedAlpha * 0.7f).roundToInt(), 0, 0, 0))
                    }
                    val lines = content.split('\n')
                    val maxLineWidth = lines.maxOfOrNull { paint.measureText(it) } ?: 0f
                    val halfBlock = (maxLineWidth / 2f).coerceAtMost(dstW * 0.42f)
                    val anchorX = when (layer.textAlign) {
                        LayerTextAlign.LEFT -> cx - halfBlock
                        LayerTextAlign.CENTER -> cx
                        LayerTextAlign.RIGHT -> cx + halfBlock
                    }
                    val lineHeight = paint.fontSpacing
                    val startY = cy - ((lines.size - 1) * lineHeight / 2f) - ((paint.descent() + paint.ascent()) / 2f)
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line, anchorX, startY + idx * lineHeight, paint)
                    }
                }
                CompositionLayerKind.IMAGE -> {
                    val path = layer.imagePath ?: return
                    val file = File(path)
                    if (!file.isFile) return
                    val maxEdge = max(dstW, dstH).coerceAtLeast(512)
                    val cached = imageCache?.get(file.absolutePath)?.takeIf { !it.isRecycled }
                    val img = cached ?: decodeBoundedBitmap(file.absolutePath, maxEdge)?.also { bmp ->
                        if (imageCache != null) imageCache[file.absolutePath] = bmp
                    } ?: return
                    val shouldRecycle = imageCache == null
                    try {
                        val baseTarget = min(dstW, dstH) * 0.35f * eval.scale.coerceIn(0.1f, 5f)
                        val ratio = img.width.toFloat() / img.height.coerceAtLeast(1).toFloat()
                        val drawW = if (ratio >= 1f) baseTarget else baseTarget * ratio
                        val drawH = if (ratio >= 1f) baseTarget / ratio else baseTarget
                        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                            this.alpha = alpha
                        }
                        val rect = RectF(cx - drawW / 2f, cy - drawH / 2f, cx + drawW / 2f, cy + drawH / 2f)
                        canvas.drawBitmap(img, null, rect, paint)
                    } finally {
                        if (shouldRecycle) img.recycle()
                    }
                }
            }
        } finally {
            canvas.restore()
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
