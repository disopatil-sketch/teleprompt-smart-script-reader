package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.FolderEntity
import com.example.data.local.ReadingPresetEntity
import com.example.data.local.ScriptEntity
import com.example.data.local.VideoTakeEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class TelePromptRepository(private val database: AppDatabase) {

    private val scriptDao = database.scriptDao()
    private val folderDao = database.folderDao()
    private val presetDao = database.readingPresetDao()
    private val videoTakeDao = database.videoTakeDao()

    val allScripts: Flow<List<ScriptEntity>> = scriptDao.observeAllScripts()
    val recentScripts: Flow<List<ScriptEntity>> = scriptDao.observeRecentScripts(8)
    val favoriteScripts: Flow<List<ScriptEntity>> = scriptDao.observeFavoriteScripts()
    val allFolders: Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    val allPresets: Flow<List<ReadingPresetEntity>> = presetDao.observeAllPresets()
    val allVideoTakes: Flow<List<VideoTakeEntity>> = videoTakeDao.observeAllTakes()

    fun observeScript(id: Long): Flow<ScriptEntity?> = scriptDao.observeScriptById(id)

    suspend fun getScriptById(id: Long): ScriptEntity? = scriptDao.getScriptById(id)

    suspend fun createScript(
        title: String = "Untitled Script",
        content: String = "",
        folderId: Long? = null,
        category: String = "General"
    ): Long {
        val now = System.currentTimeMillis()
        val script = ScriptEntity(
            title = title.ifBlank { "Untitled Script" },
            content = content,
            folderId = folderId,
            category = category,
            wordCount = ScriptEntity.computeWordCount(content),
            charCount = content.length,
            createdAt = now,
            updatedAt = now,
            lastOpenedAt = now
        )
        return scriptDao.insertScript(script)
    }

    suspend fun saveScript(script: ScriptEntity) {
        val updated = script.copy(
            wordCount = ScriptEntity.computeWordCount(script.content),
            charCount = script.content.length,
            updatedAt = System.currentTimeMillis()
        )
        scriptDao.updateScript(updated)
    }

    suspend fun markScriptOpened(id: Long) {
        scriptDao.markScriptOpened(id)
    }

    suspend fun toggleFavorite(script: ScriptEntity) {
        scriptDao.setFavorite(script.id, !script.isFavorite)
    }

    suspend fun renameScript(id: Long, newTitle: String) {
        if (newTitle.isNotBlank()) {
            scriptDao.renameScript(id, newTitle.trim())
        }
    }

    suspend fun moveScriptToFolder(scriptId: Long, folderId: Long?) {
        scriptDao.moveScriptToFolder(scriptId, folderId)
    }

    suspend fun deleteScript(id: Long) {
        scriptDao.deleteScriptById(id)
    }

    suspend fun duplicateScript(script: ScriptEntity): Long {
        val now = System.currentTimeMillis()
        return scriptDao.insertScript(
            script.copy(
                id = 0L,
                title = "${script.title} (Copy)",
                createdAt = now,
                updatedAt = now,
                lastOpenedAt = now
            )
        )
    }

    suspend fun createFolder(name: String, colorArgb: Long = 0xFFF59E0B): Long {
        return folderDao.insertFolder(
            FolderEntity(name = name.trim(), colorArgb = colorArgb)
        )
    }

    suspend fun renameFolder(folder: FolderEntity, newName: String) {
        if (newName.isNotBlank()) {
            folderDao.updateFolder(folder.copy(name = newName.trim()))
        }
    }

    suspend fun deleteFolder(id: Long) {
        folderDao.deleteFolderById(id)
    }

    suspend fun savePreset(preset: ReadingPresetEntity): Long {
        return presetDao.insertPreset(preset)
    }

    suspend fun deletePreset(id: Long) {
        presetDao.deletePresetById(id)
    }

    suspend fun saveVideoTake(
        scriptId: Long,
        scriptTitle: String,
        videoUri: String,
        durationMs: Long,
        qualityLabel: String
    ): Long {
        return videoTakeDao.insertTake(
            VideoTakeEntity(
                scriptId = scriptId,
                scriptTitle = scriptTitle,
                videoUri = videoUri,
                durationMs = durationMs,
                qualityLabel = qualityLabel
            )
        )
    }

    suspend fun deleteVideoTake(id: Long) {
        videoTakeDao.deleteTakeById(id)
    }

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        if (presetDao.getPresetCount() == 0) {
            presetDao.insertPreset(
                ReadingPresetEntity(
                    name = "Studio Dark",
                    scrollSpeed = 3.2f,
                    fontSizeSp = 38f,
                    lineSpacingMultiplier = 1.45f,
                    horizontalMarginDp = 24f,
                    textAlignment = 0,
                    fontKey = "lexend",
                    textColorArgb = 0xFFF8FAFC,
                    backgroundColorArgb = 0xFF0B0F17,
                    mirrorMode = false,
                    countdownSeconds = 3
                )
            )
            presetDao.insertPreset(
                ReadingPresetEntity(
                    name = "Broadcast Glass (Mirror)",
                    scrollSpeed = 3.8f,
                    fontSizeSp = 44f,
                    lineSpacingMultiplier = 1.5f,
                    horizontalMarginDp = 20f,
                    textAlignment = 1,
                    fontKey = "space_grotesk",
                    textColorArgb = 0xFFFFFFFF,
                    backgroundColorArgb = 0xFF000000,
                    mirrorMode = true,
                    countdownSeconds = 5
                )
            )
            presetDao.insertPreset(
                ReadingPresetEntity(
                    name = "Daylight Stage",
                    scrollSpeed = 2.8f,
                    fontSizeSp = 34f,
                    lineSpacingMultiplier = 1.55f,
                    horizontalMarginDp = 32f,
                    textAlignment = 0,
                    fontKey = "plus_jakarta",
                    textColorArgb = 0xFF111827,
                    backgroundColorArgb = 0xFFFAF7F0,
                    mirrorMode = false,
                    countdownSeconds = 3
                )
            )
        }

        if (scriptDao.getScriptCount() == 0) {
            val keynoteFolderId = folderDao.insertFolder(
                FolderEntity(name = "Keynotes", colorArgb = 0xFFF59E0B)
            )
            val podcastFolderId = folderDao.insertFolder(
                FolderEntity(name = "Podcasts", colorArgb = 0xFF38BDF8)
            )

            val now = System.currentTimeMillis()
            val sample1 = """
                Good morning everyone, and thank you for joining us today.

                Over the past year, we asked ourselves one simple question: how can speakers deliver every word with natural confidence, without ever losing eye contact or breaking rhythm?

                Great delivery isn't about memorizing every syllable. It's about clarity, pacing, and staying present with your audience.

                Pause briefly here and take a breath.

                Let's walk through the three pillars that make a presentation unforgettable:
                First, open with a story that anchors the room in the first fifteen seconds.
                Second, keep your cadence steady—let key ideas land with intentional pauses.
                Third, close with a single, memorable takeaway that stays with your listeners long after the lights come up.

                You can tap anywhere on this screen to pause or resume, drag to scroll manually at any moment, or enable Voice Control to keep your delivery completely hands-free.

                Thank you, and enjoy the stage!
            """.trimIndent()

            val sample2 = """
                Welcome back to Creative Frequency—the weekly podcast where we unpack the craft behind clear communication, storytelling, and independent publishing.

                In today's episode, we're diving into how audio hosts structure tight, engaging intros that hook listeners without sounding overly scripted.

                Before we bring on our guest, a quick reminder: all show notes, chapter markers, and reading references are linked in today's episode summary.

                Let's jump right into our conversation!
            """.trimIndent()

            scriptDao.insertScript(
                ScriptEntity(
                    title = "Annual Product Keynote Opening",
                    content = sample1,
                    folderId = keynoteFolderId,
                    category = "Keynote",
                    isFavorite = true,
                    wordCount = ScriptEntity.computeWordCount(sample1),
                    charCount = sample1.length,
                    createdAt = now - 3600_000,
                    updatedAt = now - 1200_000,
                    lastOpenedAt = now - 600_000
                )
            )

            scriptDao.insertScript(
                ScriptEntity(
                    title = "Episode 14 — Podcast Intro",
                    content = sample2,
                    folderId = podcastFolderId,
                    category = "Podcast",
                    isFavorite = false,
                    wordCount = ScriptEntity.computeWordCount(sample2),
                    charCount = sample2.length,
                    createdAt = now - 86400_000,
                    updatedAt = now - 43200_000,
                    lastOpenedAt = now - 4000_000
                )
            )
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val folders = folderDao.getAllFoldersOnce()
        val scripts = scriptDao.getAllScriptsOnce()
        val presets = presetDao.getAllPresetsOnce()

        val root = JSONObject().apply {
            put("app", "TelePrompt")
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())

            put("folders", JSONArray().apply {
                folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("colorArgb", f.colorArgb)
                        put("createdAt", f.createdAt)
                    })
                }
            })

            put("scripts", JSONArray().apply {
                scripts.forEach { s ->
                    put(JSONObject().apply {
                        put("title", s.title)
                        put("content", s.content)
                        put("folderId", s.folderId ?: JSONObject.NULL)
                        put("category", s.category)
                        put("isFavorite", s.isFavorite)
                        put("createdAt", s.createdAt)
                        put("updatedAt", s.updatedAt)
                    })
                }
            })

            put("presets", JSONArray().apply {
                presets.forEach { p ->
                    put(JSONObject().apply {
                        put("name", p.name)
                        put("scrollSpeed", p.scrollSpeed.toDouble())
                        put("fontSizeSp", p.fontSizeSp.toDouble())
                        put("lineSpacingMultiplier", p.lineSpacingMultiplier.toDouble())
                        put("horizontalMarginDp", p.horizontalMarginDp.toDouble())
                        put("textAlignment", p.textAlignment)
                        put("fontKey", p.fontKey)
                        put("textColorArgb", p.textColorArgb)
                        put("backgroundColorArgb", p.backgroundColorArgb)
                        put("mirrorMode", p.mirrorMode)
                        put("countdownSeconds", p.countdownSeconds)
                    })
                }
            })
        }
        root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String): RestoreResult = withContext(Dispatchers.IO) {
        val root = JSONObject(jsonString)
        val folderIdMap = mutableMapOf<Long, Long>()
        var restoredFolders = 0
        var restoredScripts = 0
        var restoredPresets = 0

        val existingFolders = folderDao.getAllFoldersOnce()
        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until foldersArr.length()) {
            val obj = foldersArr.getJSONObject(i)
            val oldId = obj.optLong("id", -1L)
            val name = obj.optString("name", "Imported Folder")
            val existing = existingFolders.firstOrNull { it.name.equals(name, ignoreCase = true) }
            val newId = existing?.id ?: folderDao.insertFolder(
                FolderEntity(
                    name = name,
                    colorArgb = obj.optLong("colorArgb", 0xFFF59E0B),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            ).also { restoredFolders++ }
            if (oldId != -1L) folderIdMap[oldId] = newId
        }

        val scriptsArr = root.optJSONArray("scripts") ?: JSONArray()
        for (i in 0 until scriptsArr.length()) {
            val obj = scriptsArr.getJSONObject(i)
            val content = obj.optString("content", "")
            val oldFolderId = if (obj.isNull("folderId")) null else obj.optLong("folderId")
            val mappedFolderId = oldFolderId?.let { folderIdMap[it] }
            val now = System.currentTimeMillis()
            scriptDao.insertScript(
                ScriptEntity(
                    title = obj.optString("title", "Restored Script"),
                    content = content,
                    folderId = mappedFolderId,
                    category = obj.optString("category", "General"),
                    isFavorite = obj.optBoolean("isFavorite", false),
                    wordCount = ScriptEntity.computeWordCount(content),
                    charCount = content.length,
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                    lastOpenedAt = now
                )
            )
            restoredScripts++
        }

        val presetsArr = root.optJSONArray("presets") ?: JSONArray()
        for (i in 0 until presetsArr.length()) {
            val obj = presetsArr.getJSONObject(i)
            presetDao.insertPreset(
                ReadingPresetEntity(
                    name = obj.optString("name", "Restored Preset"),
                    scrollSpeed = obj.optDouble("scrollSpeed", 3.2).toFloat(),
                    fontSizeSp = obj.optDouble("fontSizeSp", 36.0).toFloat(),
                    lineSpacingMultiplier = obj.optDouble("lineSpacingMultiplier", 1.45).toFloat(),
                    horizontalMarginDp = obj.optDouble("horizontalMarginDp", 24.0).toFloat(),
                    textAlignment = obj.optInt("textAlignment", 0),
                    fontKey = obj.optString("fontKey", "lexend"),
                    textColorArgb = obj.optLong("textColorArgb", 0xFFF8FAFC),
                    backgroundColorArgb = obj.optLong("backgroundColorArgb", 0xFF0B0F17),
                    mirrorMode = obj.optBoolean("mirrorMode", false),
                    countdownSeconds = obj.optInt("countdownSeconds", 3)
                )
            )
            restoredPresets++
        }

        RestoreResult(
            scriptsRestored = restoredScripts,
            foldersRestored = restoredFolders,
            presetsRestored = restoredPresets
        )
    }
}

data class RestoreResult(
    val scriptsRestored: Int,
    val foldersRestored: Int,
    val presetsRestored: Int
)
