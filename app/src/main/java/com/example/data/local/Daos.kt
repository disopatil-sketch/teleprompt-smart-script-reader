package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScriptDao {
    @Query("SELECT * FROM scripts ORDER BY updatedAt DESC")
    fun observeAllScripts(): Flow<List<ScriptEntity>>

    @Query("SELECT * FROM scripts ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun observeRecentScripts(limit: Int = 6): Flow<List<ScriptEntity>>

    @Query("SELECT * FROM scripts WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavoriteScripts(): Flow<List<ScriptEntity>>

    @Query("SELECT * FROM scripts WHERE id = :id")
    fun observeScriptById(id: Long): Flow<ScriptEntity?>

    @Query("SELECT * FROM scripts WHERE id = :id")
    suspend fun getScriptById(id: Long): ScriptEntity?

    @Query("SELECT * FROM scripts ORDER BY updatedAt DESC")
    suspend fun getAllScriptsOnce(): List<ScriptEntity>

    @Query("SELECT COUNT(*) FROM scripts")
    suspend fun getScriptCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScript(script: ScriptEntity): Long

    @Update
    suspend fun updateScript(script: ScriptEntity)

    @Query("UPDATE scripts SET lastOpenedAt = :timestamp WHERE id = :id")
    suspend fun markScriptOpened(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE scripts SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE scripts SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameScript(id: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE scripts SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun moveScriptToFolder(id: Long, folderId: Long?, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM scripts WHERE id = :id")
    suspend fun deleteScriptById(id: Long)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name ASC")
    fun observeAllFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY name ASC")
    suspend fun getAllFoldersOnce(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Delete
    suspend fun deleteFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteFolderById(id: Long)
}

@Dao
interface ReadingPresetDao {
    @Query("SELECT * FROM reading_presets ORDER BY createdAt ASC")
    fun observeAllPresets(): Flow<List<ReadingPresetEntity>>

    @Query("SELECT * FROM reading_presets ORDER BY createdAt ASC")
    suspend fun getAllPresetsOnce(): List<ReadingPresetEntity>

    @Query("SELECT COUNT(*) FROM reading_presets")
    suspend fun getPresetCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: ReadingPresetEntity): Long

    @Update
    suspend fun updatePreset(preset: ReadingPresetEntity)

    @Query("DELETE FROM reading_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}

@Dao
interface VideoTakeDao {
    @Query("SELECT * FROM video_takes ORDER BY createdAt DESC")
    fun observeAllTakes(): Flow<List<VideoTakeEntity>>

    @Query("SELECT * FROM video_takes WHERE scriptId = :scriptId ORDER BY createdAt DESC")
    fun observeTakesForScript(scriptId: Long): Flow<List<VideoTakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTake(take: VideoTakeEntity): Long

    @Query("DELETE FROM video_takes WHERE id = :id")
    suspend fun deleteTakeById(id: Long)
}
