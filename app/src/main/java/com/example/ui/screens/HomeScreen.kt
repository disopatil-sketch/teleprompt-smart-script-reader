package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ads.TelePromptBannerAd
import com.example.data.local.ScriptEntity
import com.example.data.preferences.TeleprompterPreferences
import com.example.ui.components.MoveToFolderDialog
import com.example.ui.components.RenameScriptDialog
import com.example.ui.components.ScriptListCard
import com.example.ui.components.estimateReadingTimeLabel
import com.example.viewmodel.LibraryUiState

@Composable
fun HomeScreen(
    uiState: LibraryUiState,
    preferences: TeleprompterPreferences,
    videoTakeCount: Int,
    onCreateNewScript: () -> Unit,
    onImportScript: () -> Unit,
    onOpenEditor: (Long) -> Unit,
    onOpenTeleprompter: (Long) -> Unit,
    onOpenCameraTeleprompter: (Long) -> Unit,
    onOpenFloating: (ScriptEntity) -> Unit,
    onOpenTakes: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPremium: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleFavorite: (ScriptEntity) -> Unit,
    onRenameScript: (Long, String) -> Unit,
    onMoveScriptToFolder: (Long, Long?) -> Unit,
    onDuplicateScript: (ScriptEntity) -> Unit,
    onDeleteScript: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var scriptToRename by remember { mutableStateOf<ScriptEntity?>(null) }
    var scriptToMove by remember { mutableStateOf<ScriptEntity?>(null) }
    val folderMap = remember(uiState.folders) { uiState.folders.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 840.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "TelePrompt",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Smart Script Reader",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.small)
                                .clickable(onClick = onOpenPremium)
                                .testTag("home_premium_badge"),
                            color = if (preferences.isPremium) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.WorkspacePremium,
                                    contentDescription = "Premium",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (preferences.isPremium) "PRO" else "Premium",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = onOpenTakes,
                            modifier = Modifier.testTag("home_takes_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoLibrary,
                                contentDescription = "Recorded video takes ($videoTakeCount)",
                                tint = if (videoTakeCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Open settings",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Editorial Studio Hero Banner with Create + Import Actions
            item {
                StudioHeroCard(
                    scriptCount = uiState.totalCount,
                    favoriteCount = uiState.favoriteCount,
                    onCreateNewScript = onCreateNewScript,
                    onImportScript = onImportScript
                )
            }

            // Search Scripts Input
            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search scripts, topics, or keywords…") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search scripts"
                        )
                    },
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
                        .testTag("home_search_input")
                )
            }

            // Recent Scripts Carousel
            if (uiState.recentScripts.isNotEmpty() && uiState.searchQuery.isBlank()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recent Scripts",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${uiState.recentScripts.size} recent",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 4.dp)
                        ) {
                            items(uiState.recentScripts.take(6), key = { "recent_${it.id}" }) { script ->
                                RecentScriptCard(
                                    script = script,
                                    defaultSpeed = preferences.defaultScrollSpeed,
                                    onEdit = { onOpenEditor(script.id) },
                                    onPrompt = { onOpenTeleprompter(script.id) },
                                    onRecordVideo = { onOpenCameraTeleprompter(script.id) },
                                    onFloating = { onOpenFloating(script) }
                                )
                            }
                        }
                    }
                }
            }

            // My Scripts Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.searchQuery.isNotBlank()) {
                            "Search Results (${uiState.scripts.size})"
                        } else {
                            "My Scripts"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(
                        onClick = onOpenLibrary,
                        modifier = Modifier.testTag("home_see_all_scripts_btn")
                    ) {
                        Text("Manage All")
                    }
                }
            }

            if (uiState.scripts.isEmpty()) {
                item {
                    EmptyScriptsCard(
                        hasSearchQuery = uiState.searchQuery.isNotBlank(),
                        onCreateNewScript = onCreateNewScript,
                        onImportScript = onImportScript
                    )
                }
            } else {
                items(uiState.scripts.take(8), key = { "home_script_${it.id}" }) { script ->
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
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }

        // Google AdMob Banner Ad on Home screen only (automatically hidden for Premium)
        TelePromptBannerAd(
            isPremium = preferences.isPremium,
            isReadingScript = false,
            modifier = Modifier
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp)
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

@Composable
private fun StudioHeroCard(
    scriptCount: Int,
    favoriteCount: Int,
    onCreateNewScript: () -> Unit,
    onImportScript: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = Color(0xFF0F172A),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_studio_hero_1796463656590),
                contentDescription = "Teleprompter studio background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC0B0F17),
                                Color(0xA60B0F17),
                                Color(0xF00B0F17)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = Color(0x33F59E0B),
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = "OFFLINE STUDIO READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFCD34D),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Deliver every word\nwith natural pace.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color(0xFFF8FAFC)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "$scriptCount",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color(0xFFF59E0B)
                        )
                        Text(
                            text = if (scriptCount == 1) "SCRIPT" else "SCRIPTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFCBD5E1)
                        )
                        if (favoriteCount > 0) {
                            Spacer(Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "$favoriteCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCreateNewScript,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_new_script_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFF59E0B),
                            contentColor = Color(0xFF1A1202)
                        )
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create New Script", fontWeight = FontWeight.Bold, maxLines = 1)
                    }

                    FilledTonalButton(
                        onClick = onImportScript,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("home_import_script_btn"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0x33FFFFFF),
                            contentColor = Color(0xFFF8FAFC)
                        )
                    ) {
                        Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import")
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentScriptCard(
    script: ScriptEntity,
    defaultSpeed: Float,
    onEdit: () -> Unit,
    onPrompt: () -> Unit,
    onRecordVideo: () -> Unit,
    onFloating: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(248.dp)
            .clickable(onClick = onEdit)
            .testTag("recent_script_card_${script.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.extraSmall
                ) {
                    Text(
                        text = "~${estimateReadingTimeLabel(script.wordCount, defaultSpeed)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "${script.wordCount}w",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = script.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = script.content.replace("\n", " ").ifBlank { "Empty draft — tap to write…" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(34.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPrompt,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Read", style = MaterialTheme.typography.labelMedium)
                }
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRecordVideo),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Record video while reading",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onFloating),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PictureInPictureAlt,
                            contentDescription = "Floating reader",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyScriptsCard(
    hasSearchQuery: Boolean,
    onCreateNewScript: () -> Unit,
    onImportScript: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (hasSearchQuery) "No Matching Scripts" else "Your Stage Awaits",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (hasSearchQuery) {
                    "Try searching with a different keyword or clear the filter."
                } else {
                    "Create a new script or import a TXT, PDF, or DOCX file to begin reading."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasSearchQuery) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onCreateNewScript) {
                        Text("New Script")
                    }
                    FilledTonalButton(onClick = onImportScript) {
                        Text("Import File")
                    }
                }
            }
        }
    }
}
