package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Long = 0xFFF59E0B,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "scripts",
    foreignKeys = [
        ForeignKey(
            entity = FolderEntity::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["folderId"]), Index(value = ["lastOpenedAt"])]
)
data class ScriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    val folderId: Long? = null,
    val category: String = "General",
    val isFavorite: Boolean = false,
    val wordCount: Int = 0,
    val charCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val lastOpenedAt: Long = System.currentTimeMillis()
) {
    companion object {
        fun computeWordCount(text: String): Int {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return 0
            return trimmed.split(Regex("\\s+")).count { it.isNotBlank() }
        }
    }
}

@Entity(tableName = "reading_presets")
data class ReadingPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val scrollSpeed: Float = 3.2f,
    val fontSizeSp: Float = 36f,
    val lineSpacingMultiplier: Float = 1.45f,
    val horizontalMarginDp: Float = 24f,
    val textAlignment: Int = 0, // 0 = Start, 1 = Center, 2 = End
    val fontKey: String = "lexend",
    val textColorArgb: Long = 0xFFF8FAFC,
    val backgroundColorArgb: Long = 0xFF0B0F17,
    val mirrorMode: Boolean = false,
    val countdownSeconds: Int = 3,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "video_takes")
data class VideoTakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val scriptId: Long,
    val scriptTitle: String,
    val videoUri: String,
    val durationMs: Long = 0L,
    val qualityLabel: String = "HD",
    val createdAt: Long = System.currentTimeMillis()
)
