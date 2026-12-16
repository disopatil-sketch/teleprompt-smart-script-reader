package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ads.TelePromptNativeAdCard
import com.example.data.local.ScriptEntity
import com.example.data.preferences.ScriptCategories
import com.example.data.preferences.TeleprompterPreferences
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.MoveToFolderDialog
import com.example.ui.components.RenameScriptDialog
import com.example.ui.components.ScriptListCard
import com.example.viewmodel.LibraryUiState
import com.example.viewmodel.ScriptLibraryFilter

@Composable
fun LibraryScreen(
    uiState: LibraryUiState,
    preferences: TeleprompterPreferences,
    onCreateNewScript: () -> Unit,
    onImportScript: () -> Unit,
    onBackupLibrary: () -> Unit,
    onRestoreLibrary: () -> Unit,
    onOpenEditor: (Long) -> Unit,
    onOpenTeleprompter: (Long) -> Unit,
    onOpenCameraTeleprompter: (Long) -> Unit,
    onOpenFloating: (ScriptEntity) -> Unit,
    onOpenTakes: () -> Unit,
    onOpenPremium: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (ScriptLibraryFilter) -> Unit,
    onSelectFolder: (Long?) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onCreateFolder: (String, Long) -> Unit,
    onDeleteFolder: (Long) -> Unit,
    onToggleFavorite: (ScriptEntity) -> Unit,
    onRenameScript: (Long, String) -> Unit,
    onMoveScriptToFolder: (Long, Long?) -> Unit,
    onDuplicateScript: (ScriptEntity) -> Unit,
    onDeleteScript: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var scriptToRename by remember { mutableStateOf<ScriptEntity?>(null) }
    var scriptToMove by remember { mutableStateOf<ScriptEntity?>(null) }
    val folderMap = remember(uiState.folders) { uiState.folders.associateBy { it.id } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Script Library",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.totalCount} saved offline • Unlimited storage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row {
                        IconButton(
                            onClick = onOpenTakes,
                            modifier = Modifier.testTag("library_takes_btn")
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = "Recorded video takes")
                        }
                        IconButton(
                            onClick = onImportScript,
                            modifier = Modifier.testTag("library_import_btn")
                        ) {
                            Icon(Icons.Filled.FileUpload, contentDescription = "Import TXT, PDF, or DOCX")
                        }
                        IconButton(
                            onClick = onBackupLibrary,
                            modifier = Modifier.testTag("library_backup_btn")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = "Backup scripts")
                        }
                        IconButton(
                            onClick = onRestoreLibrary,
                            modifier = Modifier.testTag("library_restore_btn")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = "Restore scripts")
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Filter scripts by title or text…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            // Main Filter Row: All / Favorites / Recent
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.activeFilter == ScriptLibraryFilter.ALL,
                        onClick = { onFilterChange(ScriptLibraryFilter.ALL) },
                        label = { Text("All (${uiState.totalCount})") },
                        modifier = Modifier.testTag("filter_all_chip")
                    )
                    FilterChip(
                        selected = uiState.activeFilter == ScriptLibraryFilter.FAVORITES,
                        onClick = { onFilterChange(ScriptLibraryFilter.FAVORITES) },
                        label = { Text("Favorites (${uiState.favoriteCount})") },
                        leadingIcon = { Icon(Icons.Filled.Star, null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("filter_favorites_chip")
                    )
                    FilterChip(
                        selected = uiState.activeFilter == ScriptLibraryFilter.RECENT,
                        onClick = { onFilterChange(ScriptLibraryFilter.RECENT) },
                        label = { Text("Recent") },
                        modifier = Modifier.testTag("filter_recent_chip")
                    )
                }
            }

            // Folders Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "FOLDERS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            AssistChip(
                                onClick = { showCreateFolderDialog = true },
                                label = { Text("New Folder") },
                                leadingIcon = {
                                    Icon(Icons.Filled.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                modifier = Modifier.testTag("new_folder_chip")
                            )
                        }
                        items(uiState.folders, key = { "folder_${it.id}" }) { folder ->
                            val selected = uiState.selectedFolderId == folder.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFolder(folder.id) },
                                label = { Text(folder.name) },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(folder.colorArgb))
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        IconButton(
                                            onClick = { onDeleteFolder(folder.id) },
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete folder",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                } else null
                            )
                        }
                    }
                }
            }

            // Categories Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "CATEGORIES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ScriptCategories) { category ->
                            FilterChip(
                                selected = uiState.selectedCategory == category,
                                onClick = { onSelectCategory(category) },
                                label = { Text(category) }
                            )
                        }
                    }
                }
            }

            // Scripts List with Native Ad seamlessly placed inside the library (never for Premium)
            if (uiState.scripts.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "No scripts match the active filters",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tap + to create a script or clear folder and category filters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                itemsIndexed(uiState.scripts, key = { _, s -> "lib_${s.id}" }) { index, script ->
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ScriptListCard(
                            script = script,
                            folderName = script.folderId?.let { folderMap[it]?.name },
                            defaultScrollSpeed = preferences.defaultScrollSpeed,
                            onEditClick = { onOpenEditor(script.id) },
                            onPromptClick = { onOpenTeleprompter(script.id) },
                            onRecordVideoClick = { onOpenCameraTeleprompter(script.id) },
                            onFloatingClick = { onOpenFloating(script) },
                            onToggleFavorite = { onToggleFavorite(script) },
                            onRenameClick = { scriptToRename = script },
                            onMoveFolderClick = { scriptToMove = script },
                            onDuplicateClick = { onDuplicateScript(script) },
                            onDeleteClick = { onDeleteScript(script.id) }
                        )
                        // Native ad inside the script library after the first item
                        if (index == 0 && !preferences.isPremium) {
                            TelePromptNativeAdCard(
                                isPremium = preferences.isPremium,
                                isReadingScript = false,
                                onUpgradeClick = onOpenPremium
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onCreateNewScript,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("library_fab_new_script")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Create new script")
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            onDismiss = { showCreateFolderDialog = false },
            onCreate = { name, color ->
                onCreateFolder(name, color)
                showCreateFolderDialog = false
            }
        )
    }

    scriptToRename?.let { target ->
        RenameScriptDialog(
            initialTitle = target.title,
            onDismiss = { scriptToRename = null },
            onConfirm = { newTitle ->
                onRenameScript(target.id, newTitle)
                scriptToRename = null
            }
        )
    }

    scriptToMove?.let { target ->
        MoveToFolderDialog(
            folders = uiState.folders,
            currentFolderId = target.folderId,
            onDismiss = { scriptToMove = null },
            onSelectFolder = { folderId ->
                onMoveScriptToFolder(target.id, folderId)
                scriptToMove = null
            }
        )
    }
}
