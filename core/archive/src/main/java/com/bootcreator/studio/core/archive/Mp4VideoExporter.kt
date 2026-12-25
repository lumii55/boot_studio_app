package com.bootcreator.studio.core.archive

import android.graphics.Bitmap
import android.graphics.Typeface
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import com.bootcreator.studio.core.media.FrameCompositor
import com.bootcreator.studio.core.media.MediaFrameProvider
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt

class Mp4VideoExporter(
    private val frameProvider: MediaFrameProvider = MediaFrameProvider(),
    private val bootExporter: BootAnimationExporter = BootAnimationExporter(frameProvider),
) {

    private data class Mp4Sample(
        val sourceId: String?,
        val timeSec: Float,
        val backgroundColor: Int,
    )

    suspend fun exportMp4Video(
        project: StudioProjectSnapshot,
        outputMp4: File,
        fredokaTypeface: Typeface? = null,
        onProgress: (ExportProgress) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(project.sources.isNotEmpty()) { "Add at least one media source first" }

            val out = project.output
            val fps = out.fps.coerceIn(1, 60)
            val maxEdge = 1920
            val rawW = out.width.coerceIn(64, 4096)
            val rawH = out.height.coerceIn(64, 4096)
            val scaleDown = if (max(rawW, rawH) > maxEdge) maxEdge.toFloat() / max(rawW, rawH).toFloat() else 1f
            val width = (((rawW * scaleDown) / 16f).roundToInt() * 16).coerceAtLeast(64)
            val height = (((rawH * scaleDown) / 16f).roundToInt() * 16).coerceAtLeast(64)

            val partsToBuild = bootExporter.resolveBuildParts(project)
            require(partsToBuild.isNotEmpty()) { "No valid animation sections to export" }

            val frameStep = 1f / fps.toFloat()
            val timelineSamples = mutableListOf<Mp4Sample>()
            for (part in partsToBuild) {
                val dur = (part.endSec - part.startSec).coerceAtLeast(frameStep)
                val count = floor(dur / frameStep).toInt().coerceAtLeast(1)
                val repeats = if (part.count <= 0) 2 else part.count.coerceIn(1, 3)
                val bgColor = FrameCompositor.parseBackgroundHex(part.backgroundHex)
                val pauseFrames = part.pause.coerceIn(0, fps * 5)
                repeat(repeats) {
                    var lastTime = part.startSec
                    for (frameIdx in 0 until count) {
                        val t = (part.startSec + frameIdx * frameStep).coerceAtMost(part.endSec)
                        lastTime = t
                        timelineSamples += Mp4Sample(part.sourceId, t, bgColor)
                    }
                    repeat(pauseFrames) {
                        timelineSamples += Mp4Sample(part.sourceId, lastTime, bgColor)
                    }
                }
            }
            val totalFrames = timelineSamples.size.coerceAtLeast(1)
            require(totalFrames <= 6_000) { "Video too long ($totalFrames frames). Lower FPS or shorten duration." }

            outputMp4.parentFile?.mkdirs()
            val tempMp4 = File(outputMp4.parentFile, "${outputMp4.name}.tmp")
            if (tempMp4.exists()) tempMp4.delete()

            val bitrate = (width.toLong() * height.toLong() * fps.toLong() * 14L / 100L)
                .coerceIn(1_500_000L, 12_000_000L)
                .toInt()
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
                setInteger(MediaFormat.KEY_FRAME_RATE, fps)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            var codec: MediaCodec? = null
            var muxer: MediaMuxer? = null
            var muxerStarted = false
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()
            val argbScratch = IntArray(width * height)
            val layerImageCache = mutableMapOf<String, Bitmap>()
            var exportFailed = false

            suspend fun drainEncoder(activeCodec: MediaCodec, activeMuxer: MediaMuxer, endOfStream: Boolean) {
                if (endOfStream) {
                    var eosQueued = false
                    var eosAttempts = 0
                    while (!eosQueued && eosAttempts < 200) {
                        coroutineContext.ensureActive()
                        eosAttempts++
                        val inIdx = activeCodec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            activeCodec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            eosQueued = true
                        } else {
                            drainEncoder(activeCodec, activeMuxer, false)
                        }
                    }
                }
                var emptyTries = 0
                while (true) {
                    coroutineContext.ensureActive()
                    val outIdx = activeCodec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) return
                            emptyTries++
                            if (emptyTries > 250) return
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = activeMuxer.addTrack(activeCodec.outputFormat)
                                activeMuxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            emptyTries = 0
                            val outBuf = activeCodec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                activeMuxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            activeCodec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                return
                            }
                        }
                    }
                }
            }

            try {
                val activeCodec = createAndConfigureAvcEncoder(format, width, height)
                codec = activeCodec
                val activeMuxer = MediaMuxer(tempMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
                muxer = activeMuxer
                activeCodec.start()

                val inputFmt = runCatching { activeCodec.inputFormat }.getOrNull()
                val stride = inputFmt?.takeIf { it.containsKey(MediaFormat.KEY_STRIDE) }?.getInteger(MediaFormat.KEY_STRIDE)?.coerceAtLeast(width) ?: width
                val sliceHeight = inputFmt?.takeIf { it.containsKey(MediaFormat.KEY_SLICE_HEIGHT) }?.getInteger(MediaFormat.KEY_SLICE_HEIGHT)?.coerceAtLeast(height) ?: height
                val negotiatedColor = inputFmt?.takeIf { it.containsKey(MediaFormat.KEY_COLOR_FORMAT) }?.getInteger(MediaFormat.KEY_COLOR_FORMAT)
                    ?: MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar

                frameProvider.openSession().use { session ->
                    timelineSamples.forEachIndexed { frameIndex, sample ->
                        coroutineContext.ensureActive()
                        val specificSource = sample.sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }
                        val rawBmp = if (specificSource != null) {
                            session.extractSourceFrame(specificSource, sample.timeSec, exact = true)
                        } else {
                            session.extractMasterFrame(project.sources, sample.timeSec, exact = true)
                        }
                        var composed: Bitmap? = null
                        try {
                            composed = FrameCompositor.composeFrame(
                                sourceBitmap = rawBmp,
                                outWidth = width,
                                outHeight = height,
                                framingMode = out.framingMode,
                                focusX = out.focusX,
                                focusY = out.focusY,
                                layers = project.layers,
                                timeSec = sample.timeSec,
                                backgroundColor = sample.backgroundColor,
                                fredokaTypeface = fredokaTypeface,
                                imageCache = layerImageCache,
                            )
                            rawBmp?.recycle()

                            var queued = false
                            var queueAttempts = 0
                            while (!queued && queueAttempts < 400) {
                                coroutineContext.ensureActive()
                                queueAttempts++
                                drainEncoder(activeCodec, activeMuxer, false)
                                val inIdx = activeCodec.dequeueInputBuffer(10_000)
                                if (inIdx >= 0) {
                                    val image = runCatching { activeCodec.getInputImage(inIdx) }.getOrNull()
                                    val ptsUs = frameIndex.toLong() * 1_000_000L / fps.toLong()
                                    if (image != null) {
                                        fillYuvImageFromBitmap(image, composed, argbScratch)
                                        val bufLimit = runCatching { activeCodec.getInputBuffer(inIdx)?.capacity() }.getOrNull()
                                        val minYuv = stride * sliceHeight * 3 / 2
                                        val bufferSize = if (bufLimit != null && bufLimit >= minYuv) minYuv else (width * height * 3 / 2)
                                        activeCodec.queueInputBuffer(inIdx, 0, bufferSize, ptsUs, 0)
                                        queued = true
                                    } else {
                                        val inBuf = activeCodec.getInputBuffer(inIdx)
                                        if (inBuf != null) {
                                            val planar = negotiatedColor == MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar
                                            val yuv = bitmapToYuv(composed, argbScratch, stride, sliceHeight, planar)
                                            val writeSize = yuv.size.coerceAtMost(inBuf.capacity())
                                            inBuf.clear()
                                            inBuf.put(yuv, 0, writeSize)
                                            activeCodec.queueInputBuffer(inIdx, 0, writeSize, ptsUs, 0)
                                            queued = true
                                        } else {
                                            activeCodec.queueInputBuffer(inIdx, 0, 0, ptsUs, 0)
                                            queued = true
                                        }
                                    }
                                }
                            }
                            if (!queued) error("Video encoder timed out")
                        } finally {
                            if (rawBmp != null && !rawBmp.isRecycled) rawBmp.recycle()
                            composed?.recycle()
                        }

                        val rendered = frameIndex + 1
                        if (rendered % 3 == 0 || rendered == totalFrames) {
                            onProgress(
                                ExportProgress(
                                    fraction = (rendered.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f),
                                    renderedFrames = rendered,
                                    totalFrames = totalFrames,
                                )
                            )
                        }
                    }
                }

                drainEncoder(activeCodec, activeMuxer, true)
                if (!muxerStarted) error("Video encoder produced no output")
            } catch (t: Throwable) {
                exportFailed = true
                throw t
            } finally {
                layerImageCache.values.forEach { if (!it.isRecycled) it.recycle() }
                layerImageCache.clear()
                runCatching { codec?.stop() }
                runCatching { codec?.release() }
                runCatching { if (muxerStarted) muxer?.stop() }
                runCatching { muxer?.release() }
                if (exportFailed) tempMp4.delete()
            }

            if (!tempMp4.isFile || tempMp4.length() <= 0L) {
                tempMp4.delete()
                error("Exported MP4 file is empty")
            }

            if (outputMp4.exists()) outputMp4.delete()
            if (!tempMp4.renameTo(outputMp4)) {
                tempMp4.copyTo(outputMp4, overwrite = true)
                tempMp4.delete()
            }
            outputMp4
        }
    }

    private fun createAndConfigureAvcEncoder(format: MediaFormat, width: Int, height: Int): MediaCodec {
        val candidates = mutableListOf<String>()
        val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        for (info in list.codecInfos) {
            if (!info.isEncoder) continue
            if (info.supportedTypes.none { it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, ignoreCase = true) }) continue
            val caps = runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC) }.getOrNull() ?: continue
            val vc = caps.videoCapabilities
            if (vc == null || vc.isSizeSupported(width, height)) {
                candidates += info.name
            }
        }
        var lastError: Throwable? = null
        for (name in candidates) {
            var attempt: MediaCodec? = null
            try {
                attempt = MediaCodec.createByCodecName(name)
                attempt.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                return attempt
            } catch (t: Throwable) {
                lastError = t
                runCatching { attempt?.release() }
            }
        }
        val fallback = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        try {
            fallback.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            return fallback
        } catch (t: Throwable) {
            runCatching { fallback.release() }
            throw lastError ?: t
        }
    }

    private fun fillYuvImageFromBitmap(image: Image, bitmap: Bitmap, argb: IntArray) {
        val w = bitmap.width
        val h = bitmap.height
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]

        val yBuf = yPlane.buffer
        val uBuf = uPlane.buffer
        val vBuf = vPlane.buffer

        val yRowStride = yPlane.rowStride
        val yPixelStride = yPlane.pixelStride
        val uRowStride = uPlane.rowStride
        val uPixelStride = uPlane.pixelStride
        val vRowStride = vPlane.rowStride
        val vPixelStride = vPlane.pixelStride

        for (j in 0 until h) {
            val rowOffset = j * w
            val yRowBase = j * yRowStride
            val uvRow = j shr 1
            val uRowBase = uvRow * uRowStride
            val vRowBase = uvRow * vRowStride
            for (i in 0 until w) {
                val c = argb[rowOffset + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF

                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuf.put(yRowBase + i * yPixelStride, yVal.coerceIn(0, 255).toByte())

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uvCol = i shr 1
                    uBuf.put(uRowBase + uvCol * uPixelStride, uVal.coerceIn(0, 255).toByte())
                    vBuf.put(vRowBase + uvCol * vPixelStride, vVal.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun bitmapToYuv(
        bitmap: Bitmap,
        argb: IntArray,
        stride: Int,
        sliceHeight: Int,
        planarI420: Boolean,
    ): ByteArray {
        val w = bitmap.width
        val h = bitmap.height
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)
        val yPlaneSize = stride * sliceHeight
        val yuv = ByteArray(yPlaneSize * 3 / 2)
        val uvStride = stride / 2
        val uPlaneOffset = yPlaneSize
        val vPlaneOffset = yPlaneSize + (stride * sliceHeight) / 4

        for (j in 0 until h) {
            val yRow = j * stride
            val uvRow = j shr 1
            for (i in 0 until w) {
                val c = argb[j * w + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yRow + i] = yVal.coerceIn(0, 255).toByte()
                if ((j and 1) == 0 && (i and 1) == 0) {
                    val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uvCol = i shr 1
                    if (planarI420) {
                        val uIdx = uPlaneOffset + uvRow * uvStride + uvCol
                        val vIdx = vPlaneOffset + uvRow * uvStride + uvCol
                        if (uIdx < yuv.size) yuv[uIdx] = uVal.coerceIn(0, 255).toByte()
                        if (vIdx < yuv.size) yuv[vIdx] = vVal.coerceIn(0, 255).toByte()
                    } else {
                        val uvIdx = yPlaneSize + uvRow * stride + uvCol * 2
                        if (uvIdx + 1 < yuv.size) {
                            yuv[uvIdx] = uVal.coerceIn(0, 255).toByte()
                            yuv[uvIdx + 1] = vVal.coerceIn(0, 255).toByte()
                        }
                    }
                }
            }
        }
        return yuv
    }
}
