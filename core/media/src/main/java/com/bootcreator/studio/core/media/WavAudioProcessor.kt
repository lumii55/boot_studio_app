package com.bootcreator.studio.core.media

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt

object WavAudioProcessor {

    fun extractWavSegment(
        sourceFile: File,
        startSec: Float,
        endSec: Float,
        fadeInSec: Float = 0f,
        fadeOutSec: Float = 0f,
        fadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
        gainDb: Float = 0f,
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
            val endUs = ((startSec.coerceAtLeast(0f) + duration) * 1_000_000L).toLong()
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            var sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT
            if (format.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                pcmEncoding = format.getInteger(MediaFormat.KEY_PCM_ENCODING)
            }

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val pcmOut = ByteArrayOutputStream()
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var iterations = 0
            val maxIterations = 25_000

            while (!outputDone && iterations < maxIterations) {
                iterations++
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            val sampleTime = extractor.sampleTime
                            if (sampleSize < 0 || sampleTime > endUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, sampleSize, sampleTime, 0)
                                extractor.advance()
                            }
                        } else {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, 0)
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
                            channels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && info.size > 0 && info.presentationTimeUs >= startUs && info.presentationTimeUs <= endUs) {
                            val chunk = ByteArray(info.size)
                            outBuf.position(info.offset)
                            outBuf.get(chunk)
                            val pcm16 = convertToPcm16Le(chunk, pcmEncoding)
                            pcmOut.write(pcm16)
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
            val (stereoPcm, outChannels) = downmixToAtMostStereo(rawPcm, channels)
            val maxBytes = ((duration * sampleRate).roundToInt().coerceAtLeast(1)) * outChannels * 2
            val trimmedPcm = if (stereoPcm.size > maxBytes) stereoPcm.copyOf(maxBytes) else stereoPcm
            val processed = applyProcessingToPcm16Le(
                pcm16Le = trimmedPcm,
                sampleRate = sampleRate,
                channels = outChannels,
                fadeInSec = fadeInSec,
                fadeOutSec = fadeOutSec,
                fadeCurve = fadeCurve,
                gainDb = gainDb,
            )
            wrapPcmAsWav(processed, sampleRate, outChannels)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    fun applyFadesToWav(
        wavBytes: ByteArray,
        fadeInSec: Float,
        fadeOutSec: Float,
        fadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
        gainDb: Float = 0f,
        maxDurationSec: Float? = null,
    ): ByteArray {
        val needsChange = fadeInSec > 0.005f || fadeOutSec > 0.005f || kotlin.math.abs(gainDb) > 0.05f || maxDurationSec != null
        if (!needsChange) return wavBytes
        if (wavBytes.size < 44) return wavBytes
        val riff = String(wavBytes, 0, 4, Charsets.US_ASCII)
        val wave = String(wavBytes, 8, 4, Charsets.US_ASCII)
        if (riff != "RIFF" || wave != "WAVE") return wavBytes

        val bb = ByteBuffer.wrap(wavBytes).order(ByteOrder.LITTLE_ENDIAN)
        var audioFormat = -1
        var channels = -1
        var sampleRate = -1
        var bitsPerSample = -1
        var dataOffset = -1
        var dataSize = -1

        var pos = 12
        while (pos + 8 <= wavBytes.size) {
            val id = String(wavBytes, pos, 4, Charsets.US_ASCII)
            val size = bb.getInt(pos + 4)
            if (size < 0 || pos + 8L + size > wavBytes.size.toLong()) break
            if (id == "fmt " && size >= 16) {
                audioFormat = bb.getShort(pos + 8).toInt() and 0xFFFF
                channels = bb.getShort(pos + 10).toInt() and 0xFFFF
                sampleRate = bb.getInt(pos + 12)
                bitsPerSample = bb.getShort(pos + 22).toInt() and 0xFFFF
            } else if (id == "data" && size > 0) {
                dataOffset = pos + 8
                dataSize = size
            }
            pos += 8 + size + (size and 1)
        }

        if (audioFormat != 1 || bitsPerSample != 16 || channels < 1 || sampleRate <= 0 || dataOffset < 0 || dataSize <= 0) {
            return wavBytes
        }

        val rawPcm = wavBytes.copyOfRange(dataOffset, dataOffset + dataSize)
        val (stereoPcm, outChannels) = downmixToAtMostStereo(rawPcm, channels)
        val trimmedPcm = if (maxDurationSec != null && maxDurationSec > 0.05f) {
            val maxBytes = ((maxDurationSec * sampleRate).roundToInt().coerceAtLeast(1)) * outChannels * 2
            if (stereoPcm.size > maxBytes) stereoPcm.copyOf(maxBytes) else stereoPcm
        } else {
            stereoPcm
        }
        val processed = applyProcessingToPcm16Le(
            pcm16Le = trimmedPcm,
            sampleRate = sampleRate,
            channels = outChannels,
            fadeInSec = fadeInSec,
            fadeOutSec = fadeOutSec,
            fadeCurve = fadeCurve,
            gainDb = gainDb,
        )
        return wrapPcmAsWav(processed, sampleRate, outChannels)
    }

    fun applyFadesToPcm16Le(
        pcm16Le: ByteArray,
        sampleRate: Int,
        channels: Int,
        fadeInSec: Float,
        fadeOutSec: Float,
        fadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
    ): ByteArray = applyProcessingToPcm16Le(
        pcm16Le = pcm16Le,
        sampleRate = sampleRate,
        channels = channels,
        fadeInSec = fadeInSec,
        fadeOutSec = fadeOutSec,
        fadeCurve = fadeCurve,
        gainDb = 0f,
    )

    fun applyProcessingToPcm16Le(
        pcm16Le: ByteArray,
        sampleRate: Int,
        channels: Int,
        fadeInSec: Float,
        fadeOutSec: Float,
        fadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
        gainDb: Float = 0f,
    ): ByteArray {
        val hasFade = fadeInSec > 0.005f || fadeOutSec > 0.005f
        val hasGain = kotlin.math.abs(gainDb) > 0.05f
        if (!hasFade && !hasGain) return pcm16Le
        val safeChannels = channels.coerceIn(1, 2)
        val frameSize = safeChannels * 2
        val totalFrames = pcm16Le.size / frameSize
        if (totalFrames <= 1 || sampleRate <= 0) return pcm16Le

        val fadeInFrames = (fadeInSec.coerceAtLeast(0f) * sampleRate).roundToInt().coerceIn(0, totalFrames)
        val fadeOutFrames = (fadeOutSec.coerceAtLeast(0f) * sampleRate).roundToInt().coerceIn(0, totalFrames)
        val baseGain = if (hasGain) 10.0.pow((gainDb.coerceIn(-36f, 12f) / 20f).toDouble()).toFloat() else 1f
        if (fadeInFrames == 0 && fadeOutFrames == 0 && !hasGain) return pcm16Le

        val out = pcm16Le.copyOf()
        val bb = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (frame in 0 until totalFrames) {
            var gain = baseGain
            if (fadeInFrames > 0 && frame < fadeInFrames) {
                val p = frame.toFloat() / fadeInFrames.toFloat()
                gain *= shapeFadeCurve(p, fadeCurve)
            }
            if (fadeOutFrames > 0 && frame >= totalFrames - fadeOutFrames) {
                val remaining = (totalFrames - 1 - frame).coerceAtLeast(0)
                val p = remaining.toFloat() / fadeOutFrames.toFloat()
                gain *= shapeFadeCurve(p, fadeCurve)
            }
            if (kotlin.math.abs(gain - 1f) > 0.0001f) {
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

    private fun shapeFadeCurve(progress: Float, curve: AudioFadeCurve): Float {
        val p = progress.coerceIn(0f, 1f)
        return when (curve) {
            AudioFadeCurve.LINEAR -> p
            AudioFadeCurve.SMOOTH -> (0.5 - 0.5 * cos(PI * p)).toFloat()
            AudioFadeCurve.EXPONENTIAL -> p * p
        }
    }

    private fun convertToPcm16Le(chunk: ByteArray, encoding: Int): ByteArray {
        if (encoding != AudioFormat.ENCODING_PCM_FLOAT) return chunk
        val sampleCount = chunk.size / 4
        val inBuf = ByteBuffer.wrap(chunk).order(ByteOrder.LITTLE_ENDIAN)
        val out = ByteArray(sampleCount * 2)
        val outBuf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            val f = inBuf.getFloat(i * 4).coerceIn(-1f, 1f)
            val s = (f * Short.MAX_VALUE).roundToInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outBuf.putShort(i * 2, s.toShort())
        }
        return out
    }

    private fun downmixToAtMostStereo(pcm16Le: ByteArray, channels: Int): Pair<ByteArray, Int> {
        if (channels <= 2) return pcm16Le to channels.coerceAtLeast(1)
        val frameSize = channels * 2
        val totalFrames = pcm16Le.size / frameSize
        if (totalFrames <= 0) return pcm16Le to 2
        val inBuf = ByteBuffer.wrap(pcm16Le).order(ByteOrder.LITTLE_ENDIAN)
        val out = ByteArray(totalFrames * 4)
        val outBuf = ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN)
        for (frame in 0 until totalFrames) {
            val base = frame * frameSize
            var leftSum = 0
            var rightSum = 0
            var leftCount = 0
            var rightCount = 0
            for (ch in 0 until channels) {
                val s = inBuf.getShort(base + ch * 2).toInt()
                if (ch % 2 == 0) {
                    leftSum += s
                    leftCount++
                } else {
                    rightSum += s
                    rightCount++
                }
            }
            val l = (leftSum / leftCount.coerceAtLeast(1)).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            val r = (rightSum / rightCount.coerceAtLeast(1)).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            outBuf.putShort(frame * 4, l.toShort())
            outBuf.putShort(frame * 4 + 2, r.toShort())
        }
        return out to 2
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
