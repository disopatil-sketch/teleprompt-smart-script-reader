package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderEntity
import com.example.data.local.ScriptEntity
import com.example.data.preferences.ScriptCategories
import com.example.ui.components.MoveToFolderDialog
import com.example.ui.components.estimateReadingTimeLabel
import kotlinx.coroutines.delay

@Composable
fun EditorScreen(
    script: ScriptEntity?,
    folders: List<FolderEntity>,
    defaultScrollSpeed: Float,
    onSave: (ScriptEntity) -> Unit,
    onBack: () -> Unit,
    onStartTeleprompter: (Long) -> Unit,
    onStartCameraTeleprompter: (Long) -> Unit,
    onStartFloating: (ScriptEntity) -> Unit,
    onImportFileIntoEditor: () -> Unit,
    onExportTxt: (ScriptEntity) -> Unit,
    onExportPdf: (ScriptEntity) -> Unit,
    onDeleteScript: (Long) -> Unit
) {
    if (script == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Text("Loading script…", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val clipboardManager = LocalClipboardManager.current

    var title by remember(script.id) { mutableStateOf(script.title) }
    var contentField by remember(script.id) {
        mutableStateOf(TextFieldValue(script.content, TextRange(script.content.length)))
    }
    var category by remember(script.id) { mutableStateOf(script.category) }
    var folderId by remember(script.id) { mutableStateOf(script.folderId) }
    var isFavorite by remember(script.id) { mutableStateOf(script.isFavorite) }
    var previousContent by remember(script.id) { mutableStateOf<String?>(null) }
    var saveStatusText by remember { mutableStateOf("Saved") }

    // Sync external content changes (e.g., if script was updated externally)
    LaunchedEffect(script.folderId, script.isFavorite) {
        folderId = script.folderId
        isFavorite = script.isFavorite
    }

    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showFolderDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    fun buildCurrentEntity(): ScriptEntity = script.copy(
        title = title.ifBlank { "Untitled Script" },
        content = contentField.text,
        category = category,
        folderId = folderId,
        isFavorite = isFavorite,
        wordCount = ScriptEntity.computeWordCount(contentField.text),
        charCount = contentField.text.length
    )

    // Auto-save with debounce whenever title, content, category, folder, or favorite changes
    LaunchedEffect(title, contentField.text, category, folderId, isFavorite) {
        saveStatusText = "Saving…"
        delay(450)
        onSave(buildCurrentEntity())
        saveStatusText = "Saved"
    }

    // Flush final save when leaving screen
    DisposableEffect(Unit) {
        onDispose {
            onSave(buildCurrentEntity())
        }
    }

    val wordCount = remember(contentField.text) { ScriptEntity.computeWordCount(contentField.text) }
    val charCount = contentField.text.length
    val estTime = remember(wordCount, defaultScrollSpeed) {
        estimateReadingTimeLabel(wordCount, defaultScrollSpeed)
    }
    val folderName = remember(folderId, folders) {
        folders.firstOrNull { it.id == folderId }?.name ?: "No Folder"
    }
    val findMatchesCount = remember(findQuery, contentField.text) {
        if (findQuery.isEmpty()) 0
        else Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE).findAll(contentField.text).count()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    onSave(buildCurrentEntity())
                    onBack()
                },
                modifier = Modifier.testTag("editor_back_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = saveStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(
                onClick = { isFavorite = !isFavorite },
                modifier = Modifier.testTag("editor_favorite_btn")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = "Toggle favorite",
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = {
                    onSave(buildCurrentEntity())
                    onStartCameraTeleprompter(script.id)
                },
                modifier = Modifier.testTag("editor_record_video_btn")
            ) {
                Icon(
                    Icons.Filled.Videocam,
                    contentDescription = "Record video while reading script",
                    tint = MaterialTheme.colorScheme.error
                )
            }

            IconButton(
                onClick = {
                    val entity = buildCurrentEntity()
                    onSave(entity)
                    onStartFloating(entity)
                },
                modifier = Modifier.testTag("editor_floating_btn")
            ) {
                Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "Open floating teleprompter")
            }

            Button(
                onClick = {
                    onSave(buildCurrentEntity())
                    onStartTeleprompter(script.id)
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("editor_start_teleprompter_btn")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Prompt")
            }

            Box {
                IconButton(
                    onClick = { showOverflowMenu = true },
                    modifier = Modifier.testTag("editor_more_btn")
                ) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More editor options")
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Import TXT / PDF / DOCX") },
                        leadingIcon = { Icon(Icons.Filled.FileUpload, null) },
                        onClick = { showOverflowMenu = false; onImportFileIntoEditor() }
                    )
                    DropdownMenuItem(
                        text = { Text("Export as TXT") },
                        leadingIcon = { Icon(Icons.Filled.FileDownload, null) },
                        onClick = {
                            showOverflowMenu = false
                            val entity = buildCurrentEntity()
                            onSave(entity)
                            onExportTxt(entity)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Export as PDF") },
                        leadingIcon = { Icon(Icons.Filled.PictureAsPdf, null) },
                        onClick = {
                            showOverflowMenu = false
                            val entity = buildCurrentEntity()
                            onSave(entity)
                            onExportPdf(entity)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Move to Folder") },
                        leadingIcon = { Icon(Icons.Filled.DriveFileMove, null) },
                        onClick = { showOverflowMenu = false; showFolderDialog = true }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Script", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Filled.DeleteSweep, null, tint = MaterialTheme.colorScheme.error) },
                        onClick = { showOverflowMenu = false; showDeleteConfirm = true }
                    )
                }
            }
        }

        // Metadata & Title Header
        Column(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BasicTextField(
                value = title,
                onValueChange = { title = it },
                textStyle = MaterialTheme.typography.headlineSmall.copy(
                    color = MaterialTheme.colorScheme.onBackground
                ),
                singleLine = true,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_title_input"),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = "Script title…",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.clickable { showFolderDialog = true },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Folder: $folderName",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    modifier = Modifier.clickable { showCategoryDialog = true },
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Category: $category",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "$wordCount words • $charCount chars • ~$estTime",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("editor_word_char_count")
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Text Manipulation Toolbar (Copy, Paste, Cut, Clear, Undo, Find & Replace)
        Surface(
            modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        val sel = contentField.selection
                        val textToCopy = if (!sel.collapsed) {
                            contentField.text.substring(sel.min, sel.max)
                        } else {
                            contentField.text
                        }
                        clipboardManager.setText(AnnotatedString(textToCopy))
                    },
                    modifier = Modifier.testTag("editor_copy_btn")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy text", modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = {
                        val sel = contentField.selection
                        previousContent = contentField.text
                        if (!sel.collapsed) {
                            val selected = contentField.text.substring(sel.min, sel.max)
                            clipboardManager.setText(AnnotatedString(selected))
                            val updated = contentField.text.removeRange(sel.min, sel.max)
                            contentField = TextFieldValue(updated, TextRange(sel.min))
                        } else if (contentField.text.isNotEmpty()) {
                            clipboardManager.setText(AnnotatedString(contentField.text))
                            contentField = TextFieldValue("", TextRange.Zero)
                        }
                    },
                    modifier = Modifier.testTag("editor_cut_btn")
                ) {
                    Icon(Icons.Filled.ContentCut, contentDescription = "Cut text", modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = {
                        val clip = clipboardManager.getText()?.text ?: return@IconButton
                        previousContent = contentField.text
                        val sel = contentField.selection
                        val start = sel.min.coerceIn(0, contentField.text.length)
                        val end = sel.max.coerceIn(0, contentField.text.length)
                        val updated = contentField.text.substring(0, start) + clip + contentField.text.substring(end)
                        contentField = TextFieldValue(updated, TextRange(start + clip.length))
                    },
                    modifier = Modifier.testTag("editor_paste_btn")
                ) {
                    Icon(Icons.Filled.ContentPaste, contentDescription = "Paste text", modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = { showClearConfirm = true },
                    modifier = Modifier.testTag("editor_clear_btn")
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear text", modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = {
                        previousContent?.let { prev ->
                            val current = contentField.text
                            contentField = TextFieldValue(prev, TextRange(prev.length))
                            previousContent = current
                        }
                    },
                    enabled = previousContent != null,
                    modifier = Modifier.testTag("editor_undo_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo last change", modifier = Modifier.size(20.dp))
                }

                IconButton(
                    onClick = { showFindReplace = !showFindReplace },
                    modifier = Modifier.testTag("editor_find_replace_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.FindReplace,
                        contentDescription = "Search and replace",
                        tint = if (showFindReplace) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Collapsible Search & Replace Bar
        AnimatedVisibility(visible = showFindReplace) {
            Surface(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            label = { Text("Find ($findMatchesCount)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_find_input")
                        )
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            label = { Text("Replace with") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_replace_input")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (findQuery.isNotEmpty()) {
                                    val idx = contentField.text.indexOf(findQuery, ignoreCase = true)
                                    if (idx >= 0) {
                                        previousContent = contentField.text
                                        val updated = contentField.text.replaceRange(idx, idx + findQuery.length, replaceQuery)
                                        contentField = TextFieldValue(updated, TextRange(idx + replaceQuery.length))
                                    }
                                }
                            },
                            enabled = findMatchesCount > 0,
                            modifier = Modifier.testTag("editor_replace_one_btn")
                        ) {
                            Text("Replace Next")
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = {
                                if (findQuery.isNotEmpty()) {
                                    previousContent = contentField.text
                                    val regex = Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE)
                                    val updated = regex.replace(contentField.text, Regex.escapeReplacement(replaceQuery))
                                    contentField = TextFieldValue(updated, TextRange(updated.length))
                                }
                            },
                            enabled = findMatchesCount > 0,
                            modifier = Modifier.testTag("editor_replace_all_btn")
                        ) {
                            Text("Replace All")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Main Script Body Editor
        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 900.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            BasicTextField(
                value = contentField,
                onValueChange = { contentField = it },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_body_input"),
                decorationBox = { inner ->
                    if (contentField.text.isEmpty()) {
                        Text(
                            text = "Write or paste your script here…\n\nTip: Use short paragraphs and blank lines for natural breathing cues during teleprompter playback.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    inner()
                }
            )
        }
    }

    if (showFolderDialog) {
        MoveToFolderDialog(
            folders = folders,
            currentFolderId = folderId,
            onDismiss = { showFolderDialog = false },
            onSelectFolder = { selected ->
                folderId = selected
                showFolderDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Select Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScriptCategories.forEach { cat ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    category = cat
                                    showCategoryDialog = false
                                },
                            shape = MaterialTheme.shapes.small,
                            color = if (cat == category) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(cat, modifier = Modifier.padding(12.dp))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCategoryDialog = false }) { Text("Close") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Script Text?") },
            text = { Text("This clears the script body. You can immediately restore it with Undo.") },
            confirmButton = {
                TextButton(onClick = {
                    previousContent = contentField.text
                    contentField = TextFieldValue("", TextRange.Zero)
                    showClearConfirm = false
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Script?") },
            text = { Text("Permanently delete \"${title.ifBlank { "Untitled Script" }}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteScript(script.id)
                    onBack()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
