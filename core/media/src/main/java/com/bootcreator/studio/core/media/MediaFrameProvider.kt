@file:Suppress("DEPRECATION")

package com.bootcreator.studio.core.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Movie
import android.media.MediaMetadataRetriever
import java.io.Closeable
import java.io.File
import java.util.UUID
import java.util.zip.ZipFile
import kotlin.math.roundToInt

class MediaFrameSession : Closeable {
    private val lock = Any()
    private val retrievers = mutableMapOf<String, MediaMetadataRetriever>()
    private val movies = mutableMapOf<String, Pair<Movie, Int>>()
    private val images = mutableMapOf<String, Bitmap>()
    private val zipIndex = mutableMapOf<String, Pair<ZipFile, List<String>>>()

    fun extractMasterFrame(
        sources: List<StudioSource>,
        masterTimeSec: Float,
        maxDimension: Int? = null,
        exact: Boolean = true,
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
        return extractSourceFrame(chosen, localTime, maxDimension, exact)
    }

    fun extractSourceFrame(
        source: StudioSource,
        localTimeSec: Float,
        maxDimension: Int? = null,
        exact: Boolean = true,
    ): Bitmap? = synchronized(lock) {
        val file = File(source.filePath)
        if (!file.isFile) return null
        val raw = when (source.type) {
            SourceMediaType.VIDEO -> {
                val retriever = retrievers[file.absolutePath] ?: run {
                    val r = MediaMetadataRetriever()
                    try {
                        r.setDataSource(file.absolutePath)
                        retrievers[file.absolutePath] = r
                        r
                    } catch (_: Throwable) {
                        runCatching { r.release() }
                        return null
                    }
                }
                val safeLocal = localTimeSec.coerceIn(0f, (source.durationSec - 0.01f).coerceAtLeast(0f))
                val timeUs = (safeLocal * 1_000_000L).toLong()
                val opt = if (exact) MediaMetadataRetriever.OPTION_CLOSEST else MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                runCatching {
                    if (maxDimension != null) {
                        retriever.getScaledFrameAtTime(timeUs, opt, maxDimension, maxDimension)
                            ?: retriever.getScaledFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, maxDimension, maxDimension)
                            ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } else {
                        retriever.getFrameAtTime(timeUs, opt)
                            ?: retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    }
                }.getOrNull()
            }
            SourceMediaType.GIF -> {
                val pair = movies[file.absolutePath] ?: run {
                    val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
                    val m = Movie.decodeByteArray(bytes, 0, bytes.size)
                        ?: return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    val dur = m.duration().takeIf { it > 0 }
                        ?: GifFrameDecoder.parseHeaderAndDelays(bytes).durationMs.coerceAtLeast(100)
                    val created = m to dur
                    movies[file.absolutePath] = created
                    created
                }
                val (movie, dur) = pair
                if (movie.width() <= 0 || movie.height() <= 0) return null
                val t = if (dur > 0) ((localTimeSec * 1000f).roundToInt().coerceAtLeast(0) % dur) else 0
                movie.setTime(t)
                val bmp = Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888)
                movie.draw(Canvas(bmp), 0f, 0f)
                bmp
            }
            SourceMediaType.IMAGE -> {
                val cached = images[file.absolutePath]?.takeIf { !it.isRecycled } ?: run {
                    val decoded = decodeBoundedImage(file.absolutePath, maxEdge = 2048) ?: return null
                    images[file.absolutePath] = decoded
                    decoded
                }
                cached.copy(Bitmap.Config.ARGB_8888, false)
            }
            SourceMediaType.BOOTANIMATION_ZIP -> {
                val (zip, frames) = zipIndex[file.absolutePath] ?: run {
                    val zf = runCatching { ZipFile(file) }.getOrNull() ?: return null
                    try {
                        val indexed = MediaFrameProvider.indexZipFrames(zf)
                        val created = zf to indexed
                        zipIndex[file.absolutePath] = created
                        created
                    } catch (_: Throwable) {
                        runCatching { zf.close() }
                        return null
                    }
                }
                if (frames.isEmpty()) return null
                val idx = (localTimeSec * source.fps).roundToInt().coerceIn(0, frames.lastIndex)
                val entry = zip.getEntry(frames[idx]) ?: return null
                runCatching { zip.getInputStream(entry).use { BitmapFactory.decodeStream(it) } }.getOrNull()
            }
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

    private fun decodeBoundedImage(path: String, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxEdge || bounds.outHeight / (sample * 2) >= maxEdge) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }

    override fun close() = synchronized(lock) {
        retrievers.values.forEach { runCatching { it.release() } }
        retrievers.clear()
        movies.clear()
        images.values.forEach { if (!it.isRecycled) it.recycle() }
        images.clear()
        zipIndex.values.forEach { runCatching { it.first.close() } }
        zipIndex.clear()
    }
}

class MediaFrameProvider {

    fun openSession(): MediaFrameSession = MediaFrameSession()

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
            if (descEntry != null) {
                val lines = zip.getInputStream(descEntry).bufferedReader().use { it.readLines() }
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
            }
            frameCount = indexZipFrames(zip).size
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val e = entries.nextElement()
                val lower = e.name.lowercase()
                if (!e.isDirectory && (lower.endsWith("/audio.wav") || lower == "audio_conf.txt")) {
                    hasAudio = true
                    break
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

    fun extractFilmstrip(sources: List<StudioSource>, count: Int = 16): List<Bitmap> {
        val total = sources.sumOf { it.durationSec.toDouble() }.toFloat()
        if (total <= 0f || count <= 0) return emptyList()
        return openSession().use { session ->
            val result = mutableListOf<Bitmap>()
            for (i in 0 until count) {
                val t = if (count == 1) 0f else (i.toFloat() / (count - 1).toFloat()) * total
                val bmp = session.extractMasterFrame(sources, t, maxDimension = 140, exact = false)
                if (bmp != null) result += bmp
            }
            result
        }
    }

    companion object {
        fun indexZipFrames(zip: ZipFile): List<String> {
            val partFolders = linkedSetOf<String>()
            val descEntry = zip.getEntry("desc.txt")
            if (descEntry != null) {
                zip.getInputStream(descEntry).bufferedReader().use { it.readLines() }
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
            val ordered = mutableListOf<String>()
            val foldersToUse = if (partFolders.isNotEmpty()) partFolders.toList() else byFolder.keys.sorted()
            for (folder in foldersToUse) {
                byFolder[folder]?.sorted()?.let { ordered.addAll(it) }
            }
            return ordered
        }
    }
}
