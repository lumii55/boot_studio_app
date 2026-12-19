package com.bootcreator.studio.core.archive

import android.graphics.Bitmap
import android.graphics.Typeface
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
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
            val width = (((rawW * scaleDown) / 2f).roundToInt() * 2).coerceAtLeast(64)
            val height = (((rawH * scaleDown) / 2f).roundToInt() * 2).coerceAtLeast(64)

            val partsToBuild = bootExporter.resolveBuildParts(project)
            require(partsToBuild.isNotEmpty()) { "No valid animation sections to export" }

            val frameStep = 1f / fps.toFloat()
            val timelineSamples = mutableListOf<Pair<String?, Float>>()
            for (part in partsToBuild) {
                val dur = (part.endSec - part.startSec).coerceAtLeast(frameStep)
                val count = (floor(dur / frameStep).toInt() + 1).coerceAtLeast(1)
                val repeats = if (part.count <= 0) 2 else part.count.coerceIn(1, 3)
                repeat(repeats) {
                    for (frameIdx in 0 until count) {
                        val t = (part.startSec + frameIdx * frameStep).coerceAtMost(part.endSec)
                        timelineSamples += part.sourceId to t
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

            val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            val muxer = MediaMuxer(tempMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var muxerStarted = false
            var trackIndex = -1
            val bufferInfo = MediaCodec.BufferInfo()
            val argbScratch = IntArray(width * height)

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                    }
                }
                while (true) {
                    val outIdx = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000 else 0)
                    when {
                        outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) return
                        }
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                trackIndex = muxer.addTrack(codec.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = codec.getOutputBuffer(outIdx)
                            if (outBuf != null && bufferInfo.size > 0 && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted) {
                                outBuf.position(bufferInfo.offset)
                                outBuf.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                            }
                            codec.releaseOutputBuffer(outIdx, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                return
                            }
                        }
                    }
                }
            }

            try {
                codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                codec.start()

                frameProvider.openSession().use { session ->
                    timelineSamples.forEachIndexed { frameIndex, (sourceId, sampleTime) ->
                        coroutineContext.ensureActive()
                        val specificSource = sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }
                        val rawBmp = if (specificSource != null) {
                            session.extractSourceFrame(specificSource, sampleTime, exact = true)
                        } else {
                            session.extractMasterFrame(project.sources, sampleTime, exact = true)
                        }
                        val composed = FrameCompositor.composeFrame(
                            sourceBitmap = rawBmp,
                            outWidth = width,
                            outHeight = height,
                            framingMode = out.framingMode,
                            focusX = out.focusX,
                            focusY = out.focusY,
                            layers = project.layers,
                            timeSec = sampleTime,
                            fredokaTypeface = fredokaTypeface,
                        )
                        rawBmp?.recycle()

                        var queued = false
                        while (!queued) {
                            drainEncoder(false)
                            val inIdx = codec.dequeueInputBuffer(10_000)
                            if (inIdx >= 0) {
                                val image = codec.getInputImage(inIdx)
                                val ptsUs = frameIndex.toLong() * 1_000_000L / fps.toLong()
                                if (image != null) {
                                    fillYuvImageFromBitmap(image, composed, argbScratch)
                                    val bufferSize = width * height * 3 / 2
                                    codec.queueInputBuffer(inIdx, 0, bufferSize, ptsUs, 0)
                                } else {
                                    val inBuf = codec.getInputBuffer(inIdx)
                                    if (inBuf != null) {
                                        val nv12 = bitmapToNv12(composed, argbScratch)
                                        inBuf.clear()
                                        inBuf.put(nv12)
                                        codec.queueInputBuffer(inIdx, 0, nv12.size, ptsUs, 0)
                                    }
                                }
                                queued = true
                            }
                        }
                        composed.recycle()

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

                drainEncoder(true)
            } catch (t: Throwable) {
                tempMp4.delete()
                throw t
            } finally {
                runCatching { codec.stop() }
                runCatching { codec.release() }
                runCatching { if (muxerStarted) muxer.stop() }
                runCatching { muxer.release() }
            }

            if (outputMp4.exists()) outputMp4.delete()
            if (!tempMp4.renameTo(outputMp4)) {
                tempMp4.copyTo(outputMp4, overwrite = true)
                tempMp4.delete()
            }
            outputMp4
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

    private fun bitmapToNv12(bitmap: Bitmap, argb: IntArray): ByteArray {
        val w = bitmap.width
        val h = bitmap.height
        bitmap.getPixels(argb, 0, w, 0, 0, w, h)
        val yuv = ByteArray(w * h * 3 / 2)
        var yIndex = 0
        var uvIndex = w * h
        for (j in 0 until h) {
            for (i in 0 until w) {
                val c = argb[j * w + i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                val yVal = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = yVal.coerceIn(0, 255).toByte()
                if ((j and 1) == 0 && (i and 1) == 0 && uvIndex + 1 < yuv.size) {
                    val uVal = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val vVal = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = uVal.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = vVal.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }
}
