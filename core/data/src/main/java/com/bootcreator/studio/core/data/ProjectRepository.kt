package com.bootcreator.studio.core.data

import android.content.Context
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProjectRepository(context: Context) {

    private val dao = BasDatabase.getInstance(context).libraryDao()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    val recentProjects: Flow<List<SavedProjectEntity>> = dao.observeSavedProjects()

    suspend fun autosave(snapshot: StudioProjectSnapshot) = withContext(Dispatchers.IO) {
        if (snapshot.projectId.isBlank() || snapshot.sources.isEmpty()) return@withContext
        val encoded = runCatching { json.encodeToString(snapshot) }.getOrNull() ?: return@withContext
        dao.upsertSavedProject(
            SavedProjectEntity(
                id = snapshot.projectId,
                name = snapshot.projectName.ifBlank { snapshot.output.name },
                snapshotJson = encoded,
                sourceCount = snapshot.sources.size,
                durationSec = snapshot.totalDurationSec.takeIf { it.isFinite() } ?: 0f,
                updatedAtMs = System.currentTimeMillis(),
            )
        )
    }

    fun decodeSnapshot(entity: SavedProjectEntity): StudioProjectSnapshot? =
        runCatching { json.decodeFromString<StudioProjectSnapshot>(entity.snapshotJson) }.getOrNull()

    suspend fun deleteProject(id: String) = withContext(Dispatchers.IO) {
        dao.deleteSavedProject(id)
    }
}
