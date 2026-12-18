package com.bootcreator.studio.core.data

import android.content.Context
import com.bootcreator.studio.core.archive.BootAnimationInspection
import com.bootcreator.studio.core.root.RootBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class LibraryRepository(private val context: Context) {

    private val dao = BasDatabase.getInstance(context).libraryDao()

    private val objectsDir: File
        get() = File(context.filesDir, "objects").apply { mkdirs() }

    private val thumbnailsDir: File
        get() = File(context.filesDir, "thumbnails").apply { mkdirs() }

    val history: Flow<List<HistoryEntryEntity>> = dao.observeHistory()
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allPlaylistItems: Flow<List<PlaylistItemEntity>> = dao.observeAllPlaylistItems()
    val bootQueue: Flow<List<BootQueueEntity>> = dao.observeQueue()
    val rotationConfig: Flow<RotationConfigEntity> = dao.observeRotationConfig().map {
        it ?: RotationConfigEntity()
    }

    fun objectFile(sha256: String): File = File(objectsDir, "$sha256.zip")

    private fun ensureStoredObject(sourceZip: File, inspection: BootAnimationInspection): Pair<File, String?> {
        val targetZip = objectFile(inspection.sha256)
        if (!targetZip.isFile) {
            val tmp = File(objectsDir, "${inspection.sha256}.zip.tmp")
            sourceZip.copyTo(tmp, overwrite = true)
            if (!tmp.renameTo(targetZip)) {
                tmp.copyTo(targetZip, overwrite = true)
                tmp.delete()
            }
        }
        val thumbPath = inspection.firstFrameBytes?.let { bytes ->
            val thumbFile = File(thumbnailsDir, "${inspection.sha256}.img")
            if (!thumbFile.isFile) {
                thumbFile.writeBytes(bytes)
            }
            thumbFile.absolutePath
        }
        return targetZip to thumbPath
    }

    suspend fun recordAppliedHistory(
        name: String,
        sourceZip: File,
        inspection: BootAnimationInspection,
    ): HistoryEntryEntity = withContext(Dispatchers.IO) {
        val (storedZip, thumbPath) = ensureStoredObject(sourceZip, inspection)
        val entry = HistoryEntryEntity(
            name = cleanLabel(name),
            sha256 = inspection.sha256,
            filePath = storedZip.absolutePath,
            thumbnailPath = thumbPath,
            width = inspection.width,
            height = inspection.height,
            fps = inspection.fps,
            frameCount = inspection.frameCount,
            hasAudio = inspection.hasAudio,
            sizeBytes = inspection.sizeBytes,
            appliedAtMs = System.currentTimeMillis(),
        )
        val id = dao.insertHistory(entry)
        pruneHistoryAndUnusedObjects()
        entry.copy(id = id)
    }

    suspend fun deleteHistoryEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteHistory(id)
        pruneUnusedLocalObjects()
    }

    suspend fun createPlaylist(name: String): Long = withContext(Dispatchers.IO) {
        val existing = dao.getPlaylists()
        dao.insertPlaylist(
            PlaylistEntity(
                name = cleanLabel(name),
                sortOrder = existing.size,
                createdAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun renamePlaylist(id: Long, newName: String) = withContext(Dispatchers.IO) {
        dao.renamePlaylist(id, cleanLabel(newName))
    }

    suspend fun duplicatePlaylist(sourceId: Long, newName: String): Long = withContext(Dispatchers.IO) {
        val newId = createPlaylist(newName)
        val items = dao.getPlaylistItems(sourceId)
        val now = System.currentTimeMillis()
        items.forEachIndexed { idx, item ->
            dao.insertPlaylistItem(
                item.copy(
                    id = 0,
                    playlistId = newId,
                    sortOrder = idx,
                    addedAtMs = now + idx,
                )
            )
        }
        newId
    }

    suspend fun deletePlaylist(id: Long) = withContext(Dispatchers.IO) {
        val cfg = dao.getRotationConfig()
        if (cfg != null && cfg.playlistId == id) {
            dao.saveRotationConfig(cfg.copy(enabled = false, playlistId = null))
        }
        dao.deletePlaylist(id)
        pruneUnusedLocalObjects()
    }

    suspend fun addZipToPlaylist(
        playlistId: Long,
        name: String,
        sourceZip: File,
        inspection: BootAnimationInspection,
    ): Long = withContext(Dispatchers.IO) {
        val (_, thumbPath) = ensureStoredObject(sourceZip, inspection)
        val count = dao.getPlaylistItems(playlistId).size
        dao.insertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                objectSha256 = inspection.sha256,
                name = cleanLabel(name),
                thumbnailPath = thumbPath,
                width = inspection.width,
                height = inspection.height,
                fps = inspection.fps,
                frameCount = inspection.frameCount,
                hasAudio = inspection.hasAudio,
                sizeBytes = inspection.sizeBytes,
                sortOrder = count,
                addedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun addHistoryItemToPlaylist(playlistId: Long, entry: HistoryEntryEntity): Long = withContext(Dispatchers.IO) {
        val count = dao.getPlaylistItems(playlistId).size
        dao.insertPlaylistItem(
            PlaylistItemEntity(
                playlistId = playlistId,
                objectSha256 = entry.sha256,
                name = entry.name,
                thumbnailPath = entry.thumbnailPath,
                width = entry.width,
                height = entry.height,
                fps = entry.fps,
                frameCount = entry.frameCount,
                hasAudio = entry.hasAudio,
                sizeBytes = entry.sizeBytes,
                sortOrder = count,
                addedAtMs = System.currentTimeMillis(),
            )
        )
    }

    suspend fun removePlaylistItem(itemId: Long) = withContext(Dispatchers.IO) {
        dao.deletePlaylistItem(itemId)
        pruneUnusedLocalObjects()
    }

    suspend fun enqueueObject(sha256: String, name: String, sourceZip: File? = null, inspection: BootAnimationInspection? = null) =
        withContext(Dispatchers.IO) {
            if (sourceZip != null && inspection != null) {
                ensureStoredObject(sourceZip, inspection)
            }
            val count = dao.getQueue().size
            dao.insertQueueItem(
                BootQueueEntity(
                    objectSha256 = sha256,
                    name = cleanLabel(name),
                    sortOrder = count,
                    addedAtMs = System.currentTimeMillis(),
                )
            )
        }

    suspend fun removeQueueItem(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteQueueItem(id)
        pruneUnusedLocalObjects()
    }

    suspend fun clearQueue() = withContext(Dispatchers.IO) {
        dao.clearQueue()
        pruneUnusedLocalObjects()
    }

    suspend fun setNextBootOverride(
        sha256: String,
        name: String,
        sourceZip: File? = null,
        inspection: BootAnimationInspection? = null,
    ) = withContext(Dispatchers.IO) {
        if (sourceZip != null && inspection != null) {
            ensureStoredObject(sourceZip, inspection)
        }
        val current = dao.getRotationConfig() ?: RotationConfigEntity()
        dao.saveRotationConfig(
            current.copy(
                overrideObjectSha256 = sha256,
                overrideName = cleanLabel(name),
            )
        )
    }

    suspend fun clearNextBootOverride() = withContext(Dispatchers.IO) {
        val current = dao.getRotationConfig() ?: RotationConfigEntity()
        dao.saveRotationConfig(current.copy(overrideObjectSha256 = null, overrideName = null))
        pruneUnusedLocalObjects()
    }

    suspend fun saveRotation(enabled: Boolean, paused: Boolean, playlistId: Long?, mode: String) =
        withContext(Dispatchers.IO) {
            val current = dao.getRotationConfig() ?: RotationConfigEntity()
            val normalizedMode = when (mode.lowercase()) {
                "random", "shuffle" -> mode.lowercase()
                else -> "sequential"
            }
            dao.saveRotationConfig(
                current.copy(
                    enabled = enabled,
                    paused = paused,
                    playlistId = playlistId,
                    mode = normalizedMode,
                )
            )
        }

    suspend fun collectReferencedModuleHashes(): Set<String> = withContext(Dispatchers.IO) {
        val hashes = mutableSetOf<String>()
        val config = dao.getRotationConfig()
        config?.overrideObjectSha256?.takeIf { it.isNotBlank() }?.let { hashes += it }
        if (config != null && config.enabled && config.playlistId != null) {
            dao.getPlaylistItems(config.playlistId).forEach { hashes += it.objectSha256 }
        }
        dao.getQueue().forEach { hashes += it.objectSha256 }
        hashes
    }

    suspend fun syncAutomationToModule(rootBridge: RootBridge, resetShuffleBag: Boolean = false): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val config = dao.getRotationConfig() ?: RotationConfigEntity()
                val poolItems = if (config.playlistId != null) {
                    dao.getPlaylistItems(config.playlistId)
                } else {
                    emptyList()
                }
                val queueItems = dao.getQueue()

                val neededHashes = mutableSetOf<String>()
                if (config.enabled) {
                    poolItems.forEach { neededHashes += it.objectSha256 }
                }
                queueItems.forEach { neededHashes += it.objectSha256 }
                config.overrideObjectSha256?.takeIf { it.isNotBlank() }?.let { neededHashes += it }

                for (hash in neededHashes) {
                    val file = objectFile(hash)
                    if (file.isFile) {
                        val res = rootBridge.syncObjectFile(hash, file)
                        if (!res.success) error("Could not sync object $hash: ${res.output}")
                    }
                }

                val rotationConf = buildString {
                    appendLine("ENABLED=${if (config.enabled) 1 else 0}")
                    appendLine("PAUSED=${if (config.paused) 1 else 0}")
                    appendLine("MODE=${config.mode}")
                    appendLine("LAST_INDEX=0")
                }

                val poolTsv = poolItems.joinToString("\n") {
                    "${it.objectSha256}\t${sanitizeTsv(it.name)}"
                }.let { if (it.isEmpty()) "" else "$it\n" }

                val queueTsv = queueItems.joinToString("\n") {
                    "${it.objectSha256}\t${sanitizeTsv(it.name)}"
                }.let { if (it.isEmpty()) "" else "$it\n" }

                val overrideTsv = if (!config.overrideObjectSha256.isNullOrBlank()) {
                    "${config.overrideObjectSha256}\t${sanitizeTsv(config.overrideName ?: "Override")}\n"
                } else {
                    null
                }

                val writeRes = rootBridge.writeAutomationFiles(
                    rotationConf = rotationConf,
                    poolTsv = poolTsv,
                    queueTsv = queueTsv,
                    overrideTsv = overrideTsv,
                    resetShuffleBag = resetShuffleBag,
                )
                if (!writeRes.success) error(writeRes.output)
            }
        }

    private suspend fun pruneHistoryAndUnusedObjects() {
        val list = dao.getHistoryList()
        if (list.size > HISTORY_LIMIT) {
            list.drop(HISTORY_LIMIT).forEach { dao.deleteHistory(it.id) }
        }
        pruneUnusedLocalObjects()
    }

    private suspend fun pruneUnusedLocalObjects() {
        val keep = mutableSetOf<String>()
        dao.getHistoryList().forEach { keep += it.sha256 }
        dao.getPlaylists().forEach { pl ->
            dao.getPlaylistItems(pl.id).forEach { keep += it.objectSha256 }
        }
        dao.getQueue().forEach { keep += it.objectSha256 }
        dao.getRotationConfig()?.overrideObjectSha256?.let { keep += it }

        objectsDir.listFiles()?.forEach { f ->
            if (f.name.endsWith(".zip")) {
                val hash = f.name.removeSuffix(".zip")
                if (hash !in keep) f.delete()
            }
        }
        thumbnailsDir.listFiles()?.forEach { f ->
            if (f.name.endsWith(".img")) {
                val hash = f.name.removeSuffix(".img")
                if (hash !in keep) f.delete()
            }
        }
    }

    private fun cleanLabel(raw: String): String =
        raw.trim().removeSuffix(".zip").ifBlank { "bootanimation" }.take(64)

    private fun sanitizeTsv(raw: String): String =
        raw.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ').trim().ifBlank { "bootanimation" }

    companion object {
        const val HISTORY_LIMIT = 5
    }
}
