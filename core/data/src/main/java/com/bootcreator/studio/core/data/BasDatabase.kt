package com.bootcreator.studio.core.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    @Query("SELECT * FROM history_entries ORDER BY appliedAtMs DESC")
    fun observeHistory(): Flow<List<HistoryEntryEntity>>

    @Query("SELECT * FROM history_entries ORDER BY appliedAtMs DESC")
    suspend fun getHistoryList(): List<HistoryEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: HistoryEntryEntity): Long

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("SELECT * FROM playlists ORDER BY sortOrder ASC, createdAtMs ASC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists ORDER BY sortOrder ASC, createdAtMs ASC")
    suspend fun getPlaylists(): List<PlaylistEntity>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT * FROM playlist_items ORDER BY sortOrder ASC, addedAtMs ASC")
    fun observeAllPlaylistItems(): Flow<List<PlaylistItemEntity>>

    @Query("SELECT * FROM playlist_items WHERE playlistId = :playlistId ORDER BY sortOrder ASC, addedAtMs ASC")
    suspend fun getPlaylistItems(playlistId: Long): List<PlaylistItemEntity>

    @Insert
    suspend fun insertPlaylistItem(item: PlaylistItemEntity): Long

    @Query("DELETE FROM playlist_items WHERE id = :id")
    suspend fun deletePlaylistItem(id: Long)

    @Query("SELECT * FROM boot_queue ORDER BY sortOrder ASC, addedAtMs ASC")
    fun observeQueue(): Flow<List<BootQueueEntity>>

    @Query("SELECT * FROM boot_queue ORDER BY sortOrder ASC, addedAtMs ASC")
    suspend fun getQueue(): List<BootQueueEntity>

    @Insert
    suspend fun insertQueueItem(item: BootQueueEntity): Long

    @Query("DELETE FROM boot_queue WHERE id = :id")
    suspend fun deleteQueueItem(id: Long)

    @Query("DELETE FROM boot_queue")
    suspend fun clearQueue()

    @Query("SELECT * FROM rotation_config WHERE id = 1")
    fun observeRotationConfig(): Flow<RotationConfigEntity?>

    @Query("SELECT * FROM rotation_config WHERE id = 1")
    suspend fun getRotationConfig(): RotationConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveRotationConfig(config: RotationConfigEntity)

    @Query("SELECT * FROM saved_projects ORDER BY updatedAtMs DESC LIMIT 12")
    fun observeSavedProjects(): Flow<List<SavedProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedProject(project: SavedProjectEntity)

    @Query("DELETE FROM saved_projects WHERE id = :id")
    suspend fun deleteSavedProject(id: String)
}

@Database(
    entities = [
        HistoryEntryEntity::class,
        PlaylistEntity::class,
        PlaylistItemEntity::class,
        BootQueueEntity::class,
        RotationConfigEntity::class,
        SavedProjectEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class BasDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao

    companion object {
        @Volatile
        private var instance: BasDatabase? = null

        fun getInstance(context: Context): BasDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BasDatabase::class.java,
                    "bas_studio.db",
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
