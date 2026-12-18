package com.bootcreator.studio.core.archive

import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile

data class BootAnimationInspection(
    val width: Int,
    val height: Int,
    val fps: Int,
    val frameCount: Int,
    val partCount: Int,
    val frameFormat: String,
    val hasAudio: Boolean,
    val sizeBytes: Long,
    val sha256: String,
    val warnings: List<String>,
    val desc: BootAnimationDesc,
    val firstFrameBytes: ByteArray?,
)

sealed interface ValidationResult {
    data class Valid(val inspection: BootAnimationInspection) : ValidationResult
    data class Invalid(val reason: String) : ValidationResult
}

object BootAnimationValidator {

    const val MAX_ARCHIVE_BYTES: Long = 2L * 1024L * 1024L * 1024L
    const val WARNING_ARCHIVE_BYTES: Long = 25L * 1024L * 1024L
    const val MAX_UNCOMPRESSED_BYTES: Long = 8L * 1024L * 1024L * 1024L
    const val MAX_ENTRIES: Int = 12_000
    const val MAX_DESC_BYTES: Long = 256L * 1024L
    const val MAX_FIRST_FRAME_BYTES: Long = 16L * 1024L * 1024L

    fun inspect(zipFile: File): ValidationResult {
        if (!zipFile.isFile) return ValidationResult.Invalid("Animation file not found")
        val fileSize = zipFile.length()
        if (fileSize <= 0L) return ValidationResult.Invalid("Animation file is empty")
        if (fileSize > MAX_ARCHIVE_BYTES) {
            return ValidationResult.Invalid("bootanimation.zip exceeds the maximum allowed size")
        }

        val sha256 = computeSha256(zipFile)

        return try {
            ZipFile(zipFile).use { zip ->
                val seenNames = HashSet<String>()
                var entryCount = 0
                var totalUncompressed = 0L
                var descText: String? = null
                var hasAudio = false
                val framesByFolder = mutableMapOf<String, MutableList<String>>()
                val formats = mutableSetOf<String>()

                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        return ValidationResult.Invalid("ZIP contains too many entries")
                    }

                    val name = entry.name
                    if (!isSafeEntryPath(name)) {
                        return ValidationResult.Invalid("ZIP contains an unsafe path: $name")
                    }

                    val normalized = name.trimEnd('/')
                    if (!seenNames.add(normalized)) {
                        return ValidationResult.Invalid("ZIP contains duplicate entry: $name")
                    }

                    if (entry.size > 0L) {
                        totalUncompressed += entry.size
                        if (totalUncompressed > MAX_UNCOMPRESSED_BYTES) {
                            return ValidationResult.Invalid("ZIP uncompressed size exceeds safety limit")
                        }
                        if (entry.compressedSize > 0L && entry.size / entry.compressedSize > 500L && entry.size > 10L * 1024L * 1024L) {
                            return ValidationResult.Invalid("ZIP compression ratio exceeds safety limit")
                        }
                    }

                    if (entry.isDirectory) continue

                    if (normalized == "desc.txt") {
                        if (entry.size > MAX_DESC_BYTES) {
                            return ValidationResult.Invalid("desc.txt is too large")
                        }
                        descText = zip.getInputStream(entry).bufferedReader().use { it.readText() }
                        continue
                    }

                    val lower = normalized.lowercase()
                    if (lower.endsWith("/audio.wav") || lower == "audio_conf.txt" || lower.endsWith("/audio_conf.txt")) {
                        hasAudio = true
                        continue
                    }

                    val slash = normalized.indexOf('/')
                    if (slash > 0 && normalized.indexOf('/', slash + 1) == -1) {
                        val folder = normalized.substring(0, slash)
                        val ext = extensionOf(lower)
                        if (ext != null) {
                            framesByFolder.getOrPut(folder) { mutableListOf() }.add(normalized)
                            formats.add(ext)
                        }
                    }
                }

                val rawDesc = descText ?: return ValidationResult.Invalid("Missing desc.txt in bootanimation.zip")
                val parsedDesc = parseDescText(rawDesc)
                    ?: return ValidationResult.Invalid("Invalid desc.txt format")

                var totalFrames = 0
                var firstFrameEntry: String? = null
                for (part in parsedDesc.parts) {
                    val frames = framesByFolder[part.folder]
                    if (frames.isNullOrEmpty()) {
                        return ValidationResult.Invalid("Part folder '${part.folder}' has no valid frames")
                    }
                    frames.sort()
                    if (firstFrameEntry == null) {
                        firstFrameEntry = frames.first()
                    }
                    totalFrames += frames.size
                }

                if (totalFrames == 0) {
                    return ValidationResult.Invalid("No animation frames found")
                }

                val firstFrameBytes = firstFrameEntry?.let { entryName ->
                    val e = zip.getEntry(entryName)
                    if (e != null && e.size in 1..MAX_FIRST_FRAME_BYTES) {
                        zip.getInputStream(e).use { it.readBytes() }
                    } else {
                        null
                    }
                }

                val frameFormat = when {
                    formats.size == 1 -> formats.first().uppercase()
                    formats.isEmpty() -> "UNKNOWN"
                    else -> "MIXED"
                }

                val warnings = mutableListOf<String>()
                if (fileSize > WARNING_ARCHIVE_BYTES) {
                    warnings += "large_boot_animation"
                }
                if (parsedDesc.fps > 60) {
                    warnings += "high_fps"
                }

                ValidationResult.Valid(
                    BootAnimationInspection(
                        width = parsedDesc.width,
                        height = parsedDesc.height,
                        fps = parsedDesc.fps,
                        frameCount = totalFrames,
                        partCount = parsedDesc.parts.size,
                        frameFormat = frameFormat,
                        hasAudio = hasAudio,
                        sizeBytes = fileSize,
                        sha256 = sha256,
                        warnings = warnings,
                        desc = parsedDesc,
                        firstFrameBytes = firstFrameBytes,
                    )
                )
            }
        } catch (t: Throwable) {
            ValidationResult.Invalid(t.message ?: "Could not read bootanimation.zip")
        }
    }

    fun parseDescText(text: String): BootAnimationDesc? {
        val lines = text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
        if (lines.size < 2) return null

        val headerTokens = lines[0].split(Regex("\\s+"))
        if (headerTokens.size < 3) return null
        val width = headerTokens[0].toIntOrNull() ?: return null
        val height = headerTokens[1].toIntOrNull() ?: return null
        val fps = headerTokens[2].toIntOrNull() ?: return null
        if (width !in 1..8192 || height !in 1..8192 || fps !in 1..240) return null

        val parts = mutableListOf<BootAnimationPart>()
        for (i in 1 until lines.size) {
            val tokens = lines[i].split(Regex("\\s+"))
            if (tokens.size < 4) continue
            val type = tokens[0]
            if (type !in setOf("p", "c", "f")) continue
            val count = tokens[1].toIntOrNull() ?: return null
            val pause = tokens[2].toIntOrNull() ?: return null
            val folder = tokens[3]
            if (count < 0 || pause < 0 || !isSafeFolderName(folder)) return null
            val bg = tokens.getOrNull(4)?.takeIf { it.startsWith("#") }
            parts += BootAnimationPart(
                type = type,
                count = count,
                pause = pause,
                folder = folder,
                backgroundHex = bg,
            )
        }
        if (parts.isEmpty()) return null
        return BootAnimationDesc(width = width, height = height, fps = fps, parts = parts)
    }

    private fun isSafeEntryPath(name: String): Boolean {
        if (name.isBlank() || name.length > 512) return false
        if (name.startsWith("/") || name.contains("\\") || name.contains("\u0000")) return false
        val segments = name.split('/')
        for (segment in segments) {
            if (segment == ".." || segment == ".") return false
        }
        return true
    }

    private fun isSafeFolderName(folder: String): Boolean {
        if (folder.isBlank() || folder.length > 128) return false
        return folder.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' } &&
            folder != "." && folder != ".."
    }

    private fun extensionOf(lowerPath: String): String? = when {
        lowerPath.endsWith(".png") -> "png"
        lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg") -> "jpg"
        lowerPath.endsWith(".webp") -> "webp"
        else -> null
    }

    private fun computeSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(16_384)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                digest.update(buf, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
