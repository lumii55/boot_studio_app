package com.bootcreator.studio.core.archive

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
                (floor(dur / frameStep).toInt() + 1).coerceAtLeast(1)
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
            try {
                frameProvider.openSession().use { session ->
                    StoredZipWriter(tempZip).use { writer ->
                        writer.addStoredBytes("desc.txt", desc.toDescText().toByteArray(Charsets.UTF_8))

                        partsToBuild.forEachIndexed { partIdx, part ->
                            val count = plannedCounts[partIdx]
                            val specificSource = part.sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }

                            for (frameIndex in 0 until count) {
                                coroutineContext.ensureActive()
                                val sampleTime = (part.startSec + frameIndex * frameStep).coerceAtMost(part.endSec)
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
                                val encoded = FrameCompositor.encodeFrame(composed, out.format, out.jpegQuality)
                                composed.recycle()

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
            }
        }
    }

    fun resolveBuildParts(project: StudioProjectSnapshot): List<StudioPart> {
        if (project.advancedPartsEnabled && project.parts.isNotEmpty()) {
            return project.parts.mapIndexed { idx, part ->
                part.copy(folder = part.folder.ifBlank { "part$idx" })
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
            )
        }
        return result
    }

    private fun resolvePartAudio(project: StudioProjectSnapshot, part: StudioPart): ByteArray? {
        return when (part.audioMode) {
            PartAudioMode.NONE -> null
            PartAudioMode.VIDEO -> {
                val src = part.sourceId?.let { id -> project.sources.firstOrNull { it.id == id } }
                    ?: project.sources.firstOrNull { it.hasAudio }
                    ?: return null
                WavAudioProcessor.extractWavSegment(
                    sourceFile = File(src.filePath),
                    startSec = part.startSec,
                    endSec = part.endSec,
                    fadeInSec = part.audioFadeInSec,
                    fadeOutSec = part.audioFadeOutSec,
                )
            }
            PartAudioMode.FILE -> {
                val path = part.audioFilePath ?: return null
                val file = File(path)
                if (!file.isFile) return null
                if (file.extension.equals("wav", ignoreCase = true)) {
                    WavAudioProcessor.applyFadesToWav(file.readBytes(), part.audioFadeInSec, part.audioFadeOutSec)
                } else {
                    WavAudioProcessor.extractWavSegment(
                        sourceFile = file,
                        startSec = 0f,
                        endSec = (part.endSec - part.startSec).coerceAtLeast(1f),
                        fadeInSec = part.audioFadeInSec,
                        fadeOutSec = part.audioFadeOutSec,
                    )
                }
            }
        }
    }
}
