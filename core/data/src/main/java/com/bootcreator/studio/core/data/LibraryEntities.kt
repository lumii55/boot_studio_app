package com.bootcreator.studio.core.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "history_entries")
data class HistoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sha256: String,
    val filePath: String,
    val thumbnailPath: String? = null,
    val width: Int,
    val height: Int,
    val fps: Int,
    val frameCount: Int,
    val hasAudio: Boolean,
    val sizeBytes: Long,
    val appliedAtMs: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val sortOrder: Int = 0,
    val createdAtMs: Long,
)

@Entity(
    tableName = "playlist_items",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("playlistId")],
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val objectSha256: String,
    val name: String,
    val thumbnailPath: String? = null,
    val width: Int,
    val height: Int,
    val fps: Int,
    val frameCount: Int,
    val hasAudio: Boolean,
    val sizeBytes: Long,
    val sortOrder: Int = 0,
    val addedAtMs: Long,
)

@Entity(tableName = "boot_queue")
data class BootQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val objectSha256: String,
    val name: String,
    val sortOrder: Int = 0,
    val addedAtMs: Long,
)

@Entity(tableName = "rotation_config")
data class RotationConfigEntity(
    @PrimaryKey val id: Int = 1,
    val enabled: Boolean = false,
    val paused: Boolean = false,
    val playlistId: Long? = null,
    val mode: String = "sequential",
    val overrideObjectSha256: String? = null,
    val overrideName: String? = null,
)

@Entity(tableName = "saved_projects")
data class SavedProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val snapshotJson: String,
    val sourceCount: Int,
    val durationSec: Float,
    val updatedAtMs: Long,
)
