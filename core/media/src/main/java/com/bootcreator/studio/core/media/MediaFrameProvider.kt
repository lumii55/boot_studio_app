package com.bootcreator.studio.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import java.io.File
import java.util.UUID
import java.util.zip.ZipFile
import kotlin.math.roundToInt

class MediaFrameProvider {

    fun probeSource(file: File, displayName: String, mimeHint: String? = null): StudioSource {
        val lower = displayName.lowercase()
        val id = UUID.randomUUID().toString().take(12)
        val type = when {
            lower.endsWith(".zip") || mimeHint == "application/zip" -> SourceMediaType.BOOTANIMATION_ZIP
            lower.endsWith(".gif") || mimeHint == "image/gif" -> SourceMediaType.GIF
            lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") ||
                (mimeHint?.startsWith("image/") == true) -> SourceMediaType.IMAGE
            else -> SourceMediaType.VIDEO
        }

        return when (type) {
            SourceMediaType.VIDEO -> probeVideo(id, file, displayName)
            SourceMediaType.GIF -> {
                val info = GifFrameDecoder.probe(file)
                val durSec = (info.durationMs / 1000f).coerceAtLeast(0.2f)
                val fps = (info.frameCount / durSec).roundToInt().coerceIn(1, 60)
                StudioSource(
                    id = id,
                    name = displayName,
                    type = SourceMediaType.GIF,
                    filePath = file.absolutePath,
                    durationSec = durSec,
                    width = info.width,
                    height = info.height,
                    fps = fps,
                    frameCount = info.frameCount,
                    hasAudio = false,
                )
            }
            SourceMediaType.IMAGE -> {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                StudioSource(
                    id = id,
                    name = displayName,
                    type = SourceMediaType.IMAGE,
                    filePath = file.absolutePath,
                    durationSec = 3.0f,
                    width = opts.outWidth.coerceAtLeast(1),
                    height = opts.outHeight.coerceAtLeast(1),
                    fps = 30,
                    frameCount = 1,
                    hasAudio = false,
                )
            }
            SourceMediaType.BOOTANIMATION_ZIP -> probeBootAnimationZip(id, file, displayName)
        }
    }

    private fun probeVideo(id: String, file: File, displayName: String): StudioSource {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3000L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1080
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1920
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            val hasAudio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            val w = if (rotation == 90 || rotation == 270) rawH else rawW
            val h = if (rotation == 90 || rotation == 270) rawW else rawH
            val durSec = (durMs / 1000f).coerceAtLeast(0.2f)
            val frameCountMeta = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_FRAME_COUNT)?.toIntOrNull()
            val fps = if (frameCountMeta != null && frameCountMeta > 0 && durSec > 0f) {
                (frameCountMeta / durSec).roundToInt().coerceIn(1, 60)
            } else {
                30
            }
            StudioSource(
                id = id,
                name = displayName,
                type = SourceMediaType.VIDEO,
                filePath = file.absolutePath,
                durationSec = durSec,
                width = w.coerceAtLeast(1),
                height = h.coerceAtLeast(1),
                fps = fps,
                frameCount = frameCountMeta ?: (durSec * fps).roundToInt().coerceAtLeast(1),
                hasAudio = hasAudio,
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun probeBootAnimationZip(id: String, file: File, displayName: String): StudioSource {
        var width = 1080
        var height = 1920
        var fps = 30
        var frameCount = 0
        var hasAudio = false

        ZipFile(file).use { zip ->
            val descEntry = zip.getEntry("desc.txt")
            val folders = mutableListOf<String>()
            if (descEntry != null) {
                val lines = zip.getInputStream(descEntry).bufferedReader().readLines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && !it.startsWith("#") }
                if (lines.isNotEmpty()) {
                    val hdr = lines[0].split(Regex("\\s+"))
                    if (hdr.size >= 3) {
                        width = hdr[0].toIntOrNull() ?: width
                        height = hdr[1].toIntOrNull() ?: height
                        fps = (hdr[2].toIntOrNull() ?: fps).coerceIn(1, 120)
                    }
                }
                for (i in 1 until lines.size) {
                    val tok = lines[i].split(Regex("\\s+"))
                    if (tok.size >= 4 && tok[0] in setOf("p", "c", "f")) {
                        folders += tok[3]
                    }
                }
            }
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                if (e.isDirectory) continue
                val lower = e.name.lowercase()
                if (lower.endsWith("/audio.wav") || lower == "audio_conf.txt") {
                    hasAudio = true
                } else if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")) {
                    val folder = e.name.substringBefore('/', "")
                    if (folders.isEmpty() || folder in folders) {
                        frameCount++
                    }
                }
            }
        }
        val durSec = (frameCount.coerceAtLeast(1).toFloat() / fps.toFloat()).coerceAtLeast(0.2f)
        return StudioSource(
            id = id,
            name = displayName,
            type = SourceMediaType.BOOTANIMATION_ZIP,
            filePath = file.absolutePath,
            durationSec = durSec,
            width = width,
            height = height,
            fps = fps,
            frameCount = frameCount.coerceAtLeast(1),
            hasAudio = hasAudio,
        )
    }

    fun extractMasterFrame(
        sources: List<StudioSource>,
        masterTimeSec: Float,
        maxDimension: Int? = null,
    ): Bitmap? {
        if (sources.isEmpty()) return null
        var acc = 0f
        var chosen = sources.last()
        var localTime = chosen.durationSec
        for (src in sources) {
            val end = acc + src.durationSec
            if (masterTimeSec <= end + 0.0005f) {
                chosen = src
                localTime = (masterTimeSec - acc).coerceIn(0f, src.durationSec)
                break
            }
            acc = end
        }
        return extractSourceFrame(chosen, localTime, maxDimension)
    }

    fun extractSourceFrame(
        source: StudioSource,
        localTimeSec: Float,
        maxDimension: Int? = null,
    ): Bitmap? {
        val file = File(source.filePath)
        if (!file.isFile) return null
        val raw = when (source.type) {
            SourceMediaType.VIDEO -> {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.absolutePath)
                    val timeUs = (localTimeSec.coerceAtLeast(0f) * 1_000_000L).toLong()
                    if (maxDimension != null) {
                        retriever.getScaledFrameAtTime(
                            timeUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                            maxDimension,
                            maxDimension,
                        ) ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } else {
                        retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                            ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                } catch (_: Throwable) {
                    null
                } finally {
                    runCatching { retriever.release() }
                }
            }
            SourceMediaType.GIF -> GifFrameDecoder.decodeFrameAt(file, (localTimeSec * 1000f).roundToInt())
            SourceMediaType.IMAGE -> BitmapFactory.decodeFile(file.absolutePath)
            SourceMediaType.BOOTANIMATION_ZIP -> extractZipFrameAt(file, source.fps, localTimeSec)
        } ?: return null

        if (maxDimension != null && (raw.width > maxDimension || raw.height > maxDimension)) {
            val scale = maxDimension.toFloat() / maxOf(raw.width, raw.height).toFloat()
            val sw = (raw.width * scale).roundToInt().coerceAtLeast(1)
            val sh = (raw.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(raw, sw, sh, true)
            if (scaled != raw) raw.recycle()
            return scaled
        }
        return raw
    }

    fun extractFilmstrip(sources: List<StudioSource>, count: Int = 10): List<Bitmap> {
        val total = sources.sumOf { it.durationSec.toDouble() }.toFloat()
        if (total <= 0f || count <= 0) return emptyList()
        val result = mutableListOf<Bitmap>()
        for (i in 0 until count) {
            val t = if (count == 1) 0f else (i.toFloat() / (count - 1).toFloat()) * total
            val bmp = extractMasterFrame(sources, t, maxDimension = 160)
            if (bmp != null) result += bmp
        }
        return result
    }

    private fun extractZipFrameAt(zipFile: File, fps: Int, localTimeSec: Float): Bitmap? {
        return runCatching {
            ZipFile(zipFile).use { zip ->
                val orderedFrames = mutableListOf<String>()
                val descEntry = zip.getEntry("desc.txt")
                val partFolders = mutableListOf<String>()
                if (descEntry != null) {
                    zip.getInputStream(descEntry).bufferedReader().readLines()
                        .map { it.trim() }
                        .filter { it.isNotEmpty() && !it.startsWith("#") }
                        .drop(1)
                        .forEach { line ->
                            val tok = line.split(Regex("\\s+"))
                            if (tok.size >= 4 && tok[0] in setOf("p", "c", "f")) partFolders += tok[3]
                        }
                }
                val byFolder = mutableMapOf<String, MutableList<String>>()
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.isDirectory) continue
                    val lower = e.name.lowercase()
                    if (lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp")) {
                        val folder = e.name.substringBefore('/', "")
                        byFolder.getOrPut(folder) { mutableListOf() }.add(e.name)
                    }
                }
                val foldersToUse = if (partFolders.isNotEmpty()) partFolders else byFolder.keys.sorted()
                for (folder in foldersToUse) {
                    byFolder[folder]?.sorted()?.let { orderedFrames.addAll(it) }
                }
                if (orderedFrames.isEmpty()) return@use null
                val idx = (localTimeSec * fps).roundToInt().coerceIn(0, orderedFrames.lastIndex)
                val target = zip.getEntry(orderedFrames[idx]) ?: return@use null
                zip.getInputStream(target).use { BitmapFactory.decodeStream(it) }
            }
        }.getOrNull()
    }
}
