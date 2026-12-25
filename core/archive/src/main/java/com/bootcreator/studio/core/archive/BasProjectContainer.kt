package com.bootcreator.studio.core.archive

import com.bootcreator.studio.core.media.StudioProjectSnapshot
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.zip.ZipFile

@Serializable
data class BasProjectManifest(
    val format: String = "boot-animation-studio-project-package",
    val containerVersion: Int = 2,
    val appVersion: String = "2.0",
    val project: StudioProjectSnapshot,
    val assetMap: Map<String, String> = emptyMap(),
)

object BasProjectContainer {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private const val MAX_EXTRACT_ENTRIES = 256
    private const val MAX_EXTRACT_BYTES = 512L * 1024L * 1024L

    fun save(project: StudioProjectSnapshot, outputFile: File): File {
        val assetMap = mutableMapOf<String, String>()
        val filesToPack = mutableListOf<Pair<String, File>>()
        var counter = 1

        fun registerAsset(originalPath: String?): String? {
            if (originalPath.isNullOrBlank()) return null
            val existing = assetMap[originalPath]
            if (existing != null) return existing
            val file = File(originalPath)
            if (!file.isFile) return null
            val safeName = file.name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
            val entryPath = "assets/${counter.toString().padStart(3, '0')}-$safeName"
            counter++
            assetMap[originalPath] = entryPath
            filesToPack += entryPath to file
            return entryPath
        }

        val remappedSources = project.sources.map { src ->
            src.copy(filePath = registerAsset(src.filePath) ?: "")
        }
        val remappedLayers = project.layers.map { layer ->
            layer.copy(imagePath = registerAsset(layer.imagePath))
        }
        val remappedParts = project.parts.map { part ->
            part.copy(audioFilePath = registerAsset(part.audioFilePath))
        }
        val remappedAudio = project.audio.copy(
            introFilePath = registerAsset(project.audio.introFilePath),
            loopFilePath = registerAsset(project.audio.loopFilePath),
            outroFilePath = registerAsset(project.audio.outroFilePath),
        )

        val portableProject = project.copy(
            sources = remappedSources,
            layers = remappedLayers,
            parts = remappedParts,
            audio = remappedAudio,
        )
        val manifest = BasProjectManifest(project = portableProject, assetMap = assetMap)

        outputFile.parentFile?.mkdirs()
        val tempFile = File(outputFile.parentFile, "${outputFile.name}.tmp")
        if (tempFile.exists()) tempFile.delete()
        try {
            StoredZipWriter(tempFile).use { writer ->
                writer.addDeflatedBytes("manifest.json", json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
                for ((entryPath, file) in filesToPack) {
                    writer.addDeflatedFile(entryPath, file)
                }
            }
            if (outputFile.exists()) outputFile.delete()
            if (!tempFile.renameTo(outputFile)) {
                tempFile.copyTo(outputFile, overwrite = true)
                tempFile.delete()
            }
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
        return outputFile
    }

    fun open(projectZip: File, extractDir: File): Result<StudioProjectSnapshot> = runCatching {
        require(projectZip.isFile) { "Project file not found" }
        extractDir.mkdirs()
        val canonicalRoot = extractDir.canonicalPath + File.separator
        ZipFile(projectZip).use { zip ->
            val manifestEntry = zip.getEntry("manifest.json")
                ?: error("Missing manifest.json in .basproject")
            val manifestText = zip.getInputStream(manifestEntry).bufferedReader().use { it.readText() }
            val manifest = json.decodeFromString<BasProjectManifest>(manifestText)

            val extractedPaths = mutableMapOf<String, String>()
            val entries = zip.entries()
            var entryCount = 0
            var totalExtractedBytes = 0L
            val buffer = ByteArray(16_384)
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (entry.isDirectory || !entry.name.startsWith("assets/")) continue
                if (entry.name.contains("..") || entry.name.contains('\\') || entry.name.startsWith("/")) continue
                entryCount++
                require(entryCount <= MAX_EXTRACT_ENTRIES) { "Project archive has too many entries" }
                val dest = File(extractDir, entry.name)
                if (!dest.canonicalPath.startsWith(canonicalRoot)) continue
                dest.parentFile?.mkdirs()
                zip.getInputStream(entry).use { input ->
                    dest.outputStream().buffered().use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalExtractedBytes += read
                            require(totalExtractedBytes <= MAX_EXTRACT_BYTES) { "Project archive exceeds size limit" }
                            output.write(buffer, 0, read)
                        }
                    }
                }
                extractedPaths[entry.name] = dest.absolutePath
            }

            fun resolvePath(path: String?): String? =
                if (path.isNullOrBlank()) null else extractedPaths[path] ?: path

            val p = manifest.project
            p.copy(
                sources = p.sources.map { it.copy(filePath = resolvePath(it.filePath) ?: it.filePath) },
                layers = p.layers.map { it.copy(imagePath = resolvePath(it.imagePath)) },
                parts = p.parts.map { it.copy(audioFilePath = resolvePath(it.audioFilePath)) },
                audio = p.audio.copy(
                    introFilePath = resolvePath(p.audio.introFilePath),
                    loopFilePath = resolvePath(p.audio.loopFilePath),
                    outroFilePath = resolvePath(p.audio.outroFilePath),
                ),
            )
        }
    }
}
