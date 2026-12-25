package com.bootcreator.studio.core.archive

import android.graphics.Bitmap
import android.graphics.Typeface
import com.bootcreator.studio.core.media.FrameCompositor
import com.bootcreator.studio.core.media.MediaFrameProvider
import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.PartAudioMode
import com.bootcreator.studio.core.media.StudioPart
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import com.bootcreator.studio.core.media.WavAudioProcessor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.floor

data class ExportProgress(
    val fraction: Float,
    val renderedFrames: Int,
    val totalFrames: Int,
)

class BootAnimationExporter(
    private val frameProvider: MediaFrameProvider = MediaFrameProvider(),
) {

    suspend fun exportBootAnimation(
        project: StudioProjectSnapshot,
        outputZip: File,
        fredokaTypeface: Typeface? = null,
        onProgress: (ExportProgress) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(project.sources.isNotEmpty()) { "Add at least one media source first" }

            val out = project.output
            val fps = out.fps.coerceIn(1, 60)
            val width = out.width.coerceIn(64, 4096)
            val height = out.height.coerceIn(64, 4096)
            val ext = if (out.format == OutputImageFormat.JPEG) "jpg" else "png"
            val partsToBuild = resolveBuildParts(project)
            require(partsToBuild.isNotEmpty()) { "No valid animation sections to export" }

            val frameStep = 1f / fps.toFloat()
            val plannedCounts = partsToBuild.map { part ->
                val dur = (part.endSec - part.startSec).coerceAtLeast(frameStep)
                floor(dur / frameStep).toInt().coerceAtLeast(1)
            }
            val totalFrames = plannedCounts.sum().coerceAtLeast(1)
            require(totalFrames <= 10_000) { "Too many frames ($totalFrames). Lower FPS or shorten duration." }

            outputZip.parentFile?.mkdirs()
            val tempZip = File(outputZip.parentFile, "${outputZip.name}.tmp")
            if (tempZip.exists()) tempZip.delete()

            val descParts = partsToBuild.map { part ->
                BootAnimationPart(
                    type = part.type,
                    count = part.count,
                    pause = part.pause,
                    folder = part.folder,
                    backgroundHex = part.backgroundHex,
                )
            }
            val desc = BootAnimationDesc(width = width, height = height, fps = fps, parts = descParts)

            var rendered = 0
            val layerImageCache = mutableMapOf<String, Bitmap>()
            try {
                frameProvider.openSession().use { session ->
                    StoredZipWriter(tempZip).use { writer ->
                        writer.addStoredBytes("desc.txt", desc.toDescText().toByteArray(Charsets.UTF_8))

                        partsToBuild.forEachIndexed { partIdx, part ->
                            val count = plannedCounts[partIdx]
                            val specificSource = part.sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }
                            val bgColor = FrameCompositor.parseBackgroundHex(part.backgroundHex)

                            for (frameIndex in 0 until count) {
                                coroutineContext.ensureActive()
                                val sampleTime = (part.startSec + frameIndex * frameStep).coerceAtMost(part.endSec)
                                val rawBmp = if (specificSource != null) {
                                    session.extractSourceFrame(specificSource, sampleTime, exact = true)
                                } else {
                                    session.extractMasterFrame(project.sources, sampleTime, exact = true)
                                }
                                var composed: Bitmap? = null
                                val encoded = try {
                                    composed = FrameCompositor.composeFrame(
                                        sourceBitmap = rawBmp,
                                        outWidth = width,
                                        outHeight = height,
                                        framingMode = out.framingMode,
                                        focusX = out.focusX,
                                        focusY = out.focusY,
                                        layers = project.layers,
                                        timeSec = sampleTime,
                                        backgroundColor = bgColor,
                                        fredokaTypeface = fredokaTypeface,
                                        imageCache = layerImageCache,
                                    )
                                    FrameCompositor.encodeFrame(composed, out.format, out.jpegQuality)
                                } finally {
                                    rawBmp?.recycle()
                                    composed?.recycle()
                                }

                                val entryName = "${part.folder}/${frameIndex.toString().padStart(5, '0')}.$ext"
                                writer.addStoredBytes(entryName, encoded)
                                rendered++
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

                            val wavBytes = resolvePartAudio(project, part)
                            if (wavBytes != null && wavBytes.isNotEmpty()) {
                                writer.addStoredBytes("${part.folder}/audio.wav", wavBytes)
                            }
                        }
                    }
                }
                if (outputZip.exists()) outputZip.delete()
                if (!tempZip.renameTo(outputZip)) {
                    tempZip.copyTo(outputZip, overwrite = true)
                    tempZip.delete()
                }
                outputZip
            } catch (t: Throwable) {
                tempZip.delete()
                throw t
            } finally {
                layerImageCache.values.forEach { if (!it.isRecycled) it.recycle() }
                layerImageCache.clear()
            }
        }
    }

    fun resolveBuildParts(project: StudioProjectSnapshot): List<StudioPart> {
        if (project.advancedPartsEnabled && project.parts.isNotEmpty()) {
            val usedFolders = mutableSetOf<String>()
            return project.parts.mapIndexed { idx, part ->
                val base = part.folder
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .trim('_')
                    .ifBlank { "part$idx" }
                var candidate = base
                var suffix = 2
                while (!usedFolders.add(candidate)) {
                    candidate = "${base}_$suffix"
                    suffix++
                }
                val safeType = if (part.type in setOf("p", "c", "f")) part.type else "p"
                part.copy(
                    folder = candidate,
                    type = safeType,
                    count = part.count.coerceAtLeast(0),
                    pause = part.pause.coerceAtLeast(0),
                )
            }
        }
        val m = project.markers
        val total = project.totalDurationSec.coerceAtLeast(0.2f)
        val m0 = m.introStart.coerceIn(0f, total)
        val m1 = m.loopStart.coerceIn(m0, total)
        val m2 = m.loopEnd.coerceIn(m1, total)
        val m3 = (if (m.outroEnd > m0) m.outroEnd else total).coerceIn(m2, total)

        val audio = project.audio
        val result = mutableListOf<StudioPart>()
        var partNum = 0

        if (m1 - m0 > 0.02f) {
            result += StudioPart(
                id = "simple_intro",
                folder = "part${partNum++}",
                type = "p",
                count = 1,
                pause = 0,
                startSec = m0,
                endSec = m1,
                audioMode = if (audio.enabled) audio.introMode else PartAudioMode.NONE,
                audioFilePath = audio.introFilePath,
                audioFadeInSec = audio.introFadeInSec,
                audioFadeOutSec = audio.introFadeOutSec,
                audioFadeCurve = audio.introFadeCurve,
                audioGainDb = audio.introGainDb,
            )
        }
        if (m2 - m1 > 0.02f) {
            result += StudioPart(
                id = "simple_loop",
                folder = "part${partNum++}",
                type = "p",
                count = 0,
                pause = 0,
                startSec = m1,
                endSec = m2,
                audioMode = if (audio.enabled) audio.loopMode else PartAudioMode.NONE,
                audioFilePath = audio.loopFilePath,
                audioFadeInSec = audio.loopFadeInSec,
                audioFadeOutSec = audio.loopFadeOutSec,
                audioFadeCurve = audio.loopFadeCurve,
                audioGainDb = audio.loopGainDb,
            )
        }
        if (m3 - m2 > 0.02f) {
            result += StudioPart(
                id = "simple_outro",
                folder = "part${partNum++}",
                type = "c",
                count = 1,
                pause = 0,
                startSec = m2,
                endSec = m3,
                audioMode = if (audio.enabled) audio.outroMode else PartAudioMode.NONE,
                audioFilePath = audio.outroFilePath,
                audioFadeInSec = audio.outroFadeInSec,
                audioFadeOutSec = audio.outroFadeOutSec,
                audioFadeCurve = audio.outroFadeCurve,
                audioGainDb = audio.outroGainDb,
            )
        }
        if (result.isEmpty()) {
            result += StudioPart(
                id = "simple_full",
                folder = "part0",
                type = "p",
                count = 0,
                pause = 0,
                startSec = 0f,
                endSec = total,
                audioMode = if (audio.enabled) audio.loopMode else PartAudioMode.NONE,
                audioFilePath = audio.loopFilePath,
                audioFadeInSec = audio.loopFadeInSec,
                audioFadeOutSec = audio.loopFadeOutSec,
                audioFadeCurve = audio.loopFadeCurve,
                audioGainDb = audio.loopGainDb,
            )
        }
        return result
    }

    private fun resolvePartAudio(project: StudioProjectSnapshot, part: StudioPart): ByteArray? {
        val partDuration = (part.endSec - part.startSec).coerceAtLeast(0.05f)
        return when (part.audioMode) {
            PartAudioMode.NONE -> null
            PartAudioMode.VIDEO -> {
                val specific = part.sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }
                if (specific != null) {
                    if (!specific.hasAudio) return null
                    WavAudioProcessor.extractWavSegment(
                        sourceFile = File(specific.filePath),
                        startSec = part.startSec.coerceIn(0f, specific.durationSec),
                        endSec = part.endSec.coerceIn(0f, specific.durationSec),
                        fadeInSec = part.audioFadeInSec,
                        fadeOutSec = part.audioFadeOutSec,
                        fadeCurve = part.audioFadeCurve,
                        gainDb = part.audioGainDb,
                    )
                } else {
                    var offset = 0f
                    var chosen = project.sources.firstOrNull { it.hasAudio } ?: return null
                    var localStart = part.startSec
                    var localEnd = part.endSec
                    for (src in project.sources) {
                        val srcEnd = offset + src.durationSec
                        if (src.hasAudio && part.startSec < srcEnd && part.endSec > offset) {
                            chosen = src
                            localStart = (part.startSec - offset).coerceIn(0f, src.durationSec)
                            localEnd = (part.endSec - offset).coerceIn(localStart + 0.05f, src.durationSec)
                            break
                        }
                        offset = srcEnd
                    }
                    WavAudioProcessor.extractWavSegment(
                        sourceFile = File(chosen.filePath),
                        startSec = localStart,
                        endSec = localEnd,
                        fadeInSec = part.audioFadeInSec,
                        fadeOutSec = part.audioFadeOutSec,
                        fadeCurve = part.audioFadeCurve,
                        gainDb = part.audioGainDb,
                    )
                }
            }
            PartAudioMode.FILE -> {
                val path = part.audioFilePath ?: return null
                val file = File(path)
                if (!file.isFile) return null
                if (file.extension.equals("wav", ignoreCase = true)) {
                    WavAudioProcessor.applyFadesToWav(
                        wavBytes = file.readBytes(),
                        fadeInSec = part.audioFadeInSec,
                        fadeOutSec = part.audioFadeOutSec,
                        fadeCurve = part.audioFadeCurve,
                        gainDb = part.audioGainDb,
                        maxDurationSec = partDuration,
                    )
                } else {
                    WavAudioProcessor.extractWavSegment(
                        sourceFile = file,
                        startSec = 0f,
                        endSec = partDuration,
                        fadeInSec = part.audioFadeInSec,
                        fadeOutSec = part.audioFadeOutSec,
                        fadeCurve = part.audioFadeCurve,
                        gainDb = part.audioGainDb,
                    )
                }
            }
        }
    }
}
