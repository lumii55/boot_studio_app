@file:Suppress("DEPRECATION")

package com.bootcreator.studio.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Movie
import java.io.File

data class GifProbeInfo(
    val width: Int,
    val height: Int,
    val durationMs: Int,
    val frameCount: Int,
)

object GifFrameDecoder {

    fun probe(file: File): GifProbeInfo {
        val bytes = file.readBytes()
        val parsed = parseHeaderAndDelays(bytes)
        val movie = runCatching { Movie.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        val w = (movie?.width() ?: 0).takeIf { it > 0 } ?: parsed.width
        val h = (movie?.height() ?: 0).takeIf { it > 0 } ?: parsed.height
        val dur = parsed.durationMs.takeIf { it > 0 } ?: (movie?.duration() ?: 1000).coerceAtLeast(100)
        return GifProbeInfo(
            width = w.coerceAtLeast(1),
            height = h.coerceAtLeast(1),
            durationMs = dur,
            frameCount = parsed.frameCount.coerceAtLeast(1),
        )
    }

    fun decodeFrameAt(file: File, timeMs: Int): Bitmap? {
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
        val movie = runCatching { Movie.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        if (movie != null && movie.width() > 0 && movie.height() > 0) {
            val dur = movie.duration().takeIf { it > 0 } ?: parseHeaderAndDelays(bytes).durationMs.coerceAtLeast(100)
            val safeTime = if (dur > 0) (timeMs.coerceAtLeast(0) % dur) else 0
            movie.setTime(safeTime)
            val bmp = Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            movie.draw(canvas, 0f, 0f)
            return bmp
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }

    internal fun parseHeaderAndDelays(bytes: ByteArray): GifProbeInfo {
        if (bytes.size < 13) return GifProbeInfo(1, 1, 1000, 1)
        val sig = String(bytes, 0, 6, Charsets.US_ASCII)
        if (sig != "GIF87a" && sig != "GIF89a") return GifProbeInfo(1, 1, 1000, 1)
        val width = (bytes[6].toInt() and 0xFF) or ((bytes[7].toInt() and 0xFF) shl 8)
        val height = (bytes[8].toInt() and 0xFF) or ((bytes[9].toInt() and 0xFF) shl 8)
        var pos = 13
        val packed = bytes[10].toInt() and 0xFF
        if ((packed and 0x80) != 0) {
            val gctSize = 3 * (1 shl ((packed and 0x07) + 1))
            pos += gctSize
        }

        var totalMs = 0
        var frames = 0
        var pendingDelayMs = 100

        while (pos < bytes.size) {
            when (bytes[pos].toInt() and 0xFF) {
                0x21 -> {
                    if (pos + 2 >= bytes.size) break
                    val label = bytes[pos + 1].toInt() and 0xFF
                    pos += 2
                    if (label == 0xF9 && pos + 5 < bytes.size && (bytes[pos].toInt() and 0xFF) == 4) {
                        val delayCs = (bytes[pos + 2].toInt() and 0xFF) or ((bytes[pos + 3].toInt() and 0xFF) shl 8)
                        pendingDelayMs = if (delayCs <= 1) 100 else delayCs * 10
                        pos += 6
                    } else {
                        pos = skipSubBlocks(bytes, pos)
                    }
                }
                0x2C -> {
                    if (pos + 10 >= bytes.size) break
                    val localPacked = bytes[pos + 9].toInt() and 0xFF
                    pos += 10
                    if ((localPacked and 0x80) != 0) {
                        pos += 3 * (1 shl ((localPacked and 0x07) + 1))
                    }
                    if (pos >= bytes.size) break
                    pos += 1
                    pos = skipSubBlocks(bytes, pos)
                    frames++
                    totalMs += pendingDelayMs
                    pendingDelayMs = 100
                }
                0x3B -> break
                else -> pos++
            }
        }
        return GifProbeInfo(
            width = width.coerceAtLeast(1),
            height = height.coerceAtLeast(1),
            durationMs = if (frames > 0) totalMs.coerceAtLeast(100) else 1000,
            frameCount = frames.coerceAtLeast(1),
        )
    }

    private fun skipSubBlocks(bytes: ByteArray, start: Int): Int {
        var pos = start
        while (pos < bytes.size) {
            val size = bytes[pos].toInt() and 0xFF
            pos += 1
            if (size == 0) break
            pos += size
        }
        return pos
    }
}
