package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.io.DocumentImportExportManager
import com.example.data.local.FolderEntity
import com.example.data.local.ReadingPresetEntity
import com.example.data.local.ScriptEntity
import com.example.data.local.VideoTakeEntity
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.ScriptTextAlignment
import com.example.data.preferences.TeleprompterPreferences
import com.example.data.repository.TelePromptRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScriptLibraryFilter {
    ALL, FAVORITES, RECENT
}

data class LibraryUiState(
    val scripts: List<ScriptEntity> = emptyList(),
    val recentScripts: List<ScriptEntity> = emptyList(),
    val favoriteCount: Int = 0,
    val totalCount: Int = 0,
    val folders: List<FolderEntity> = emptyList(),
    val presets: List<ReadingPresetEntity> = emptyList(),
    val searchQuery: String = "",
    val activeFilter: ScriptLibraryFilter = ScriptLibraryFilter.ALL,
    val selectedFolderId: Long? = null,
    val selectedCategory: String? = null
)

class TelePromptViewModel(
    private val repository: TelePromptRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeFilter = MutableStateFlow(ScriptLibraryFilter.ALL)
    private val _selectedFolderId = MutableStateFlow<Long?>(null)
    private val _selectedCategory = MutableStateFlow<String?>(null)

    private val _statusMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val statusMessage: SharedFlow<String> = _statusMessage.asSharedFlow()

    val preferences: StateFlow<TeleprompterPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TeleprompterPreferences()
        )

    val videoTakes: StateFlow<List<VideoTakeEntity>> = repository.allVideoTakes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val filterParams = combine(
        _searchQuery,
        _activeFilter,
        _selectedFolderId,
        _selectedCategory
    ) { query, filter, folderId, category ->
        FilterParams(query, filter, folderId, category)
    }

    val libraryState: StateFlow<LibraryUiState> = combine(
        repository.allScripts,
        repository.recentScripts,
        repository.allFolders,
        repository.allPresets,
        filterParams
    ) { allScripts, recentScripts, folders, presets, params ->
        val query = params.query.trim().lowercase()
        val filtered = allScripts.filter { script ->
            val matchesFilter = when (params.filter) {
                ScriptLibraryFilter.ALL -> true
                ScriptLibraryFilter.FAVORITES -> script.isFavorite
                ScriptLibraryFilter.RECENT -> true
            }
            val matchesFolder = params.folderId == null || script.folderId == params.folderId
            val matchesCategory = params.category == null || script.category.equals(params.category, ignoreCase = true)
            val matchesSearch = query.isEmpty() ||
                script.title.lowercase().contains(query) ||
                script.content.lowercase().contains(query) ||
                script.category.lowercase().contains(query)
            matchesFilter && matchesFolder && matchesCategory && matchesSearch
        }.let { list ->
            if (params.filter == ScriptLibraryFilter.RECENT) {
                list.sortedByDescending { it.lastOpenedAt }
            } else {
                list
            }
        }

        LibraryUiState(
            scripts = filtered,
            recentScripts = recentScripts,
            favoriteCount = allScripts.count { it.isFavorite },
            totalCount = allScripts.size,
            folders = folders,
            presets = presets,
            searchQuery = params.query,
            activeFilter = params.filter,
            selectedFolderId = params.folderId,
            selectedCategory = params.category
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = LibraryUiState()
    )

    fun observeScript(scriptId: Long): Flow<ScriptEntity?> = repository.observeScript(scriptId)

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onFilterChange(filter: ScriptLibraryFilter) {
        _activeFilter.value = filter
    }

    fun onSelectFolder(folderId: Long?) {
        _selectedFolderId.value = if (_selectedFolderId.value == folderId) null else folderId
    }

    fun onSelectCategory(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun createNewScript(
        title: String = "Untitled Script",
        content: String = "",
        folderId: Long? = null,
        category: String = "General",
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val id = repository.createScript(title, content, folderId, category)
            onCreated(id)
        }
    }

    fun saveScript(script: ScriptEntity) {
        viewModelScope.launch {
            repository.saveScript(script)
        }
    }

    fun markScriptOpened(id: Long) {
        viewModelScope.launch {
            repository.markScriptOpened(id)
        }
    }

    fun toggleFavorite(script: ScriptEntity) {
        viewModelScope.launch {
            repository.toggleFavorite(script)
        }
    }

    fun renameScript(id: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameScript(id, newTitle)
            _statusMessage.tryEmit("Script renamed")
        }
    }

    fun moveScriptToFolder(scriptId: Long, folderId: Long?) {
        viewModelScope.launch {
            repository.moveScriptToFolder(scriptId, folderId)
            _statusMessage.tryEmit("Updated folder assignment")
        }
    }

    fun duplicateScript(script: ScriptEntity) {
        viewModelScope.launch {
            repository.duplicateScript(script)
            _statusMessage.tryEmit("Duplicated \"${script.title}\"")
        }
    }

    fun deleteScript(id: Long) {
        viewModelScope.launch {
            repository.deleteScript(id)
            _statusMessage.tryEmit("Script deleted")
        }
    }

    fun createFolder(name: String, colorArgb: Long = 0xFFF59E0B) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createFolder(name, colorArgb)
            _statusMessage.tryEmit("Folder \"$name\" created")
        }
    }

    fun deleteFolder(id: Long) {
        viewModelScope.launch {
            if (_selectedFolderId.value == id) _selectedFolderId.value = null
            repository.deleteFolder(id)
            _statusMessage.tryEmit("Folder deleted")
        }
    }

    fun importScriptFromUri(context: Context, uri: Uri, onImported: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val result = DocumentImportExportManager.importDocument(context, uri)
            result.onSuccess { imported ->
                val id = repository.createScript(
                    title = imported.title,
                    content = imported.content,
                    folderId = _selectedFolderId.value,
                    category = "General"
                )
                _statusMessage.tryEmit("Imported ${imported.sourceFormat}: ${imported.title}")
                onImported(id)
            }.onFailure { err ->
                _statusMessage.tryEmit(err.message ?: "Failed to import file")
            }
        }
    }

    fun exportScriptAsTxt(context: Context, uri: Uri, script: ScriptEntity, onExportComplete: () -> Unit = {}) {
        viewModelScope.launch {
            DocumentImportExportManager.exportTxt(context, uri, script.title, script.content)
                .onSuccess {
                    _statusMessage.tryEmit("Exported TXT successfully")
                    onExportComplete()
                }
                .onFailure { _statusMessage.tryEmit(it.message ?: "Export failed") }
        }
    }

    fun exportScriptAsPdf(context: Context, uri: Uri, script: ScriptEntity, onExportComplete: () -> Unit = {}) {
        viewModelScope.launch {
            DocumentImportExportManager.exportPdf(context, uri, script.title, script.content)
                .onSuccess {
                    _statusMessage.tryEmit("Exported PDF successfully")
                    onExportComplete()
                }
                .onFailure { _statusMessage.tryEmit(it.message ?: "PDF export failed") }
        }
    }

    fun backupLibraryToUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = repository.exportBackupJson()
                DocumentImportExportManager.writeRawText(context, uri, json).getOrThrow()
            }.onSuccess {
                _statusMessage.tryEmit("Library backup saved")
            }.onFailure {
                _statusMessage.tryEmit(it.message ?: "Backup failed")
            }
        }
    }

    fun restoreLibraryFromUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val json = DocumentImportExportManager.readRawText(context, uri).getOrThrow()
                repository.restoreBackupJson(json)
            }.onSuccess { res ->
                _statusMessage.tryEmit(
                    "Restored ${res.scriptsRestored} scripts, ${res.foldersRestored} folders, ${res.presetsRestored} presets"
                )
            }.onFailure {
                _statusMessage.tryEmit("Invalid backup file: ${it.message ?: "parse error"}")
            }
        }
    }

    // Presets & Preferences
    fun saveCurrentAsPreset(name: String) {
        if (name.isBlank()) return
        val prefs = preferences.value
        viewModelScope.launch {
            repository.savePreset(
                ReadingPresetEntity(
                    name = name.trim(),
                    scrollSpeed = prefs.defaultScrollSpeed,
                    fontSizeSp = prefs.defaultFontSizeSp,
                    lineSpacingMultiplier = prefs.defaultLineSpacing,
                    horizontalMarginDp = prefs.defaultHorizontalMarginDp,
                    textAlignment = prefs.defaultTextAlignment.code,
                    fontKey = prefs.defaultFontKey,
                    textColorArgb = prefs.defaultTextColorArgb,
                    backgroundColorArgb = prefs.defaultBackgroundColorArgb,
                    mirrorMode = prefs.defaultMirrorMode,
                    countdownSeconds = prefs.defaultCountdownSeconds
                )
            )
            _statusMessage.tryEmit("Saved preset \"$name\"")
        }
    }

    fun applyPreset(preset: ReadingPresetEntity) {
        viewModelScope.launch {
            preferencesRepository.applyPreset(preset)
            _statusMessage.tryEmit("Applied \"${preset.name}\"")
        }
    }

    fun deletePreset(id: Long) {
        viewModelScope.launch {
            repository.deletePreset(id)
            _statusMessage.tryEmit("Preset deleted")
        }
    }

    fun recordVideoTakeSaved(
        scriptId: Long,
        scriptTitle: String,
        videoUri: String,
        durationMs: Long,
        qualityLabel: String
    ) {
        viewModelScope.launch {
            repository.saveVideoTake(scriptId, scriptTitle, videoUri, durationMs, qualityLabel)
            _statusMessage.tryEmit("Video saved to Movies/TelePrompt")
        }
    }

    fun deleteVideoTake(id: Long) {
        viewModelScope.launch {
            repository.deleteVideoTake(id)
            _statusMessage.tryEmit("Removed take from history")
        }
    }

    fun updateThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        preferencesRepository.updateThemeMode(mode)
    }

    fun updateScrollSpeed(speed: Float) = viewModelScope.launch {
        preferencesRepository.updateScrollSpeed(speed)
    }

    fun updateFontSize(sizeSp: Float) = viewModelScope.launch {
        preferencesRepository.updateFontSize(sizeSp)
    }

    fun updateLineSpacing(multiplier: Float) = viewModelScope.launch {
        preferencesRepository.updateLineSpacing(multiplier)
    }

    fun updateHorizontalMargin(marginDp: Float) = viewModelScope.launch {
        preferencesRepository.updateHorizontalMargin(marginDp)
    }

    fun updateTextAlignment(alignment: ScriptTextAlignment) = viewModelScope.launch {
        preferencesRepository.updateTextAlignment(alignment)
    }

    fun updateFontKey(fontKey: String) = viewModelScope.launch {
        preferencesRepository.updateFontKey(fontKey)
    }

    fun updateColors(textColorArgb: Long, backgroundColorArgb: Long) = viewModelScope.launch {
        preferencesRepository.updateColors(textColorArgb, backgroundColorArgb)
    }

    fun updateMirrorMode(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateMirrorMode(enabled)
    }

    fun updateCountdownSeconds(seconds: Int) = viewModelScope.launch {
        preferencesRepository.updateCountdownSeconds(seconds)
    }

    fun updateKeepScreenOn(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateKeepScreenOn(enabled)
    }

    fun updateVoiceSettings(
        enabled: Boolean? = null,
        pacedScrolling: Boolean? = null,
        startKeyword: String? = null,
        pauseKeyword: String? = null,
        resumeKeyword: String? = null
    ) = viewModelScope.launch {
        preferencesRepository.updateVoiceSettings(
            enabled = enabled,
            pacedScrolling = pacedScrolling,
            startKeyword = startKeyword,
            pauseKeyword = pauseKeyword,
            resumeKeyword = resumeKeyword
        )
    }

    fun updateFloatingSettings(
        opacity: Float? = null,
        transparentBg: Boolean? = null,
        widthDp: Int? = null,
        heightDp: Int? = null,
        fontSizeSp: Float? = null,
        scrollSpeed: Float? = null
    ) = viewModelScope.launch {
        preferencesRepository.updateFloatingSettings(
            opacity = opacity,
            transparentBg = transparentBg,
            widthDp = widthDp,
            heightDp = heightDp,
            fontSizeSp = fontSizeSp,
            scrollSpeed = scrollSpeed
        )
    }

    fun unlockPremium(planName: String) = viewModelScope.launch {
        preferencesRepository.setPremiumStatus(true, planName)
        _statusMessage.tryEmit("TelePrompt Premium ($planName) activated! All ads removed.")
    }

    fun resetPremiumForTesting() = viewModelScope.launch {
        preferencesRepository.setPremiumStatus(false, "")
        _statusMessage.tryEmit("Switched back to Free plan")
    }

    private data class FilterParams(
        val query: String,
        val filter: ScriptLibraryFilter,
        val folderId: Long?,
        val category: String?
    )

    class Factory(
        private val repository: TelePromptRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TelePromptViewModel(repository, preferencesRepository) as T
        }
    }
}
