package com.bootcreator.studio.core.media

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

object WavAudioProcessor {

    fun extractWavSegment(
        sourceFile: File,
        startSec: Float,
        endSec: Float,
        fadeInSec: Float = 0f,
        fadeOutSec: Float = 0f,
    ): ByteArray? {
        if (!sourceFile.isFile) return null
        val duration = (endSec - startSec).coerceAtLeast(0.05f)
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(sourceFile.absolutePath)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return null

            extractor.selectTrack(audioTrackIndex)
            val startUs = (startSec.coerceAtLeast(0f) * 1_000_000L).toLong()
            val endUs = ((startSec + duration) * 1_000_000L).toLong()
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val pcmOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx) ?: continue
                        val sampleSize = extractor.readSampleData(inBuf, 0)
                        val sampleTime = extractor.sampleTime
                        if (sampleSize < 0 || sampleTime > endUs) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                when {
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs) {
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            val rawPcm = pcmOut.toByteArray()
            if (rawPcm.isEmpty()) return null
            val fadedPcm = applyFadesToPcm16Le(rawPcm, sampleRate, channels, fadeInSec, fadeOutSec)
            wrapPcmAsWav(fadedPcm, sampleRate, channels)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    fun applyFadesToWav(wavBytes: ByteArray, fadeInSec: Float, fadeOutSec: Float): ByteArray {
        if (fadeInSec <= 0.005f && fadeOutSec <= 0.005f) return wavBytes
        if (wavBytes.size < 44) return wavBytes
        val riff = String(wavBytes, 0, 4, Charsets.US_ASCII)
        val wave = String(wavBytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return wavBytes

        val bb = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
        val audioFormat = bb.getShort(20).toInt()
        val channels = bb.getShort(22).toInt()
        val sampleRate = bb.getInt(24)
        val bitsPerSample = bb.getShort(34).toInt()
        if (audioFormat != 1 || bitsPerSample != 16 || channels !in 1..2 || sampleRate <= 0) {
            return wavBytes
        }

        var pos = 12
        while (pos + 8 <= wavBytes.size) {
            val id = String(wavBytes, pos, 4, Charsets.US_ASCII)
            val size = bb.getInt(pos + 4)
            if (id == "data" && size > 0 && pos + 8 + size <= wavBytes.size) {
                val pcm = wavBytes.copyOfRange(pos + 8, pos + 8 + size)
                val faded = applyFadesToPcm16Le(pcm, sampleRate, channels, fadeInSec, fadeOutSec)
                val result = wavBytes.copyOf()
                System.arraycopy(faded, 0, result, pos + 8, faded.size)
                return result
            }
            if (size < 0) break
            pos += 8 + size
        }
        return wavBytes
    }

    fun applyFadesToPcm16Le(
        pcm16Le: ByteArray,
        sampleRate: Int,
        channels: Int,
        fadeInSec: Float,
        fadeOutSec: Float,
    ): ByteArray {
        if (fadeInSec <= 0.005f && fadeOutSec <= 0.005f) return pcm16Le
        val safeChannels = channels.coerceIn(1, 2)
        val frameSize = safeChannels * 2
        val totalFrames = pcm16Le.size / frameSize
        if (totalFrames <= 1 || sampleRate <= 0) return pcm16Le

        val fadeInFrames = (fadeInSec.coerceAtLeast(0f) * sampleRate).roundToInt().coerceIn(0, totalFrames)
        val fadeOutFrames = (fadeOutSec.coerceAtLeast(0f) * sampleRate).roundToInt().coerceIn(0, totalFrames)
        if (fadeInFrames == 0 && fadeOutFrames == 0) return pcm16Le

        val out = pcm16Le.copyOf()
        val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (frame in 0 until totalFrames) {
            var gain = 1f
            if (fadeInFrames > 0 && frame < fadeInFrames) {
                gain *= frame.toFloat() / fadeInFrames.toFloat()
            }
            if (fadeOutFrames > 0 && frame >= totalFrames - fadeOutFrames) {
                val remaining = (totalFrames - 1 - frame).coerceAtLeast(0)
                gain *= remaining.toFloat() / fadeOutFrames.toFloat()
            }
            if (gain < 0.9999f) {
                val baseByte = frame * frameSize
                for (ch in 0 until safeChannels) {
                    val idx = baseByte + ch * 2
                    val sample = bb.getShort(idx).toInt()
                    val scaled = (sample * gain).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    bb.putShort(idx, scaled.toShort())
                }
            }
        }
        return out
    }

    fun wrapPcmAsWav(pcm16Le: ByteArray, sampleRate: Int, channels: Int): ByteArray {
        val safeChannels = channels.coerceIn(1, 2)
        val safeRate = sampleRate.coerceIn(8000, 96000)
        val byteRate = safeRate * safeChannels * 2
        val blockAlign = safeChannels * 2
        val dataSize = pcm16Le.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(safeChannels.toShort())
            putInt(safeRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(16.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return header + pcm16Le
    }
}
