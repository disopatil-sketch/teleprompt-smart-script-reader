package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ReadingPresetEntity
import com.example.data.preferences.BackgroundColorSwatches
import com.example.data.preferences.ScriptFontOption
import com.example.data.preferences.ScriptTextAlignment
import com.example.data.preferences.TeleprompterPreferences
import com.example.data.preferences.TextColorSwatches
import java.util.Locale

@Composable
fun StudioPresetsScreen(
    preferences: TeleprompterPreferences,
    presets: List<ReadingPresetEntity>,
    onUpdateFontKey: (String) -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateScrollSpeed: (Float) -> Unit,
    onUpdateLineSpacing: (Float) -> Unit,
    onUpdateHorizontalMargin: (Float) -> Unit,
    onUpdateTextAlignment: (ScriptTextAlignment) -> Unit,
    onUpdateColors: (Long, Long) -> Unit,
    onUpdateMirrorMode: (Boolean) -> Unit,
    onUpdateCountdown: (Int) -> Unit,
    onSavePreset: (String) -> Unit,
    onApplyPreset: (ReadingPresetEntity) -> Unit,
    onDeletePreset: (Long) -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSavePresetDialog by remember { mutableStateOf(false) }
    val selectedFont = remember(preferences.defaultFontKey) {
        ScriptFontOption.fromKey(preferences.defaultFontKey)
    }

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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Reading Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Customize typography, colors & personal presets",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showSavePresetDialog = true },
                        modifier = Modifier.testTag("save_preset_btn")
                    ) {
                        Icon(Icons.Filled.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save Preset")
                    }
                }
            }

            // Live Interactive Teleprompter Stage Preview
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = Color(preferences.defaultBackgroundColorArgb),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = preferences.defaultHorizontalMarginDp.coerceAtMost(48f).dp)
                                .graphicsLayer {
                                    scaleX = if (preferences.defaultMirrorMode) -1f else 1f
                                }
                        ) {
                            Text(
                                text = "Live preview: Speak naturally at ${String.format(Locale.US, "%.1fx", preferences.defaultScrollSpeed)} speed with crystal-clear studio typography.",
                                fontFamily = selectedFont.toFontFamily(),
                                fontSize = (preferences.defaultFontSizeSp * 0.62f).coerceIn(16f, 34f).sp,
                                lineHeight = (preferences.defaultFontSizeSp * 0.62f * preferences.defaultLineSpacing).coerceIn(22f, 52f).sp,
                                textAlign = preferences.defaultTextAlignment.toComposeTextAlign(),
                                color = Color(preferences.defaultTextColorArgb),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Saved Reading Presets
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Personal Reading Presets",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(presets, key = { "preset_${it.id}" }) { preset ->
                            Surface(
                                modifier = Modifier
                                    .width(196.dp)
                                    .clickable { onApplyPreset(preset) }
                                    .testTag("preset_card_${preset.id}"),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(preset.backgroundColorArgb)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(preset.textColorArgb))
                                                )
                                            }
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeletePreset(preset.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete preset",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${preset.fontSizeSp.toInt()}sp • ${String.format(Locale.US, "%.1fx", preset.scrollSpeed)} • ${if (preset.mirrorMode) "Mirror" else "Standard"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Font Family Selection
            item {
                StudioSectionCard(title = "Script Font Family") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ScriptFontOption.entries) { fontOption ->
                            val locked = fontOption.isPremiumOnly && !preferences.isPremium
                            val selected = preferences.defaultFontKey == fontOption.key
                            Surface(
                                modifier = Modifier
                                    .clickable {
                                        if (locked) onOpenPremium() else onUpdateFontKey(fontOption.key)
                                    }
                                    .testTag("font_option_${fontOption.key}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = fontOption.displayName,
                                            fontFamily = fontOption.toFontFamily(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (locked) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Premium font",
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Text(
                                        text = fontOption.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Typography & Pacing Sliders
            item {
                StudioSectionCard(title = "Typography & Scroll Pacing") {
                    LabeledSliderRow(
                        label = "Font Size",
                        valueText = "${preferences.defaultFontSizeSp.toInt()} sp",
                        value = preferences.defaultFontSizeSp,
                        valueRange = 18f..72f,
                        onValueChange = onUpdateFontSize
                    )
                    LabeledSliderRow(
                        label = "Scroll Speed",
                        valueText = String.format(Locale.US, "%.1fx", preferences.defaultScrollSpeed),
                        value = preferences.defaultScrollSpeed,
                        valueRange = 0.5f..10f,
                        onValueChange = onUpdateScrollSpeed
                    )
                    LabeledSliderRow(
                        label = "Line Spacing",
                        valueText = String.format(Locale.US, "%.2fx", preferences.defaultLineSpacing),
                        value = preferences.defaultLineSpacing,
                        valueRange = 1.1f..2.2f,
                        onValueChange = onUpdateLineSpacing
                    )
                    LabeledSliderRow(
                        label = "Horizontal Margins",
                        valueText = "${preferences.defaultHorizontalMarginDp.toInt()} dp",
                        value = preferences.defaultHorizontalMarginDp,
                        valueRange = 8f..72f,
                        onValueChange = onUpdateHorizontalMargin
                    )
                }
            }

            // Alignment, Mirror Mode, Countdown
            item {
                StudioSectionCard(title = "Alignment & Stage Controls") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScriptTextAlignment.entries.forEach { align ->
                            FilterChip(
                                selected = preferences.defaultTextAlignment == align,
                                onClick = { onUpdateTextAlignment(align) },
                                label = { Text(align.label) },
                                leadingIcon = {
                                    val icon = when (align) {
                                        ScriptTextAlignment.START -> Icons.AutoMirrored.Filled.FormatAlignLeft
                                        ScriptTextAlignment.CENTER -> Icons.Filled.FormatAlignCenter
                                        ScriptTextAlignment.END -> Icons.AutoMirrored.Filled.FormatAlignRight
                                    }
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Flip, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("Mirror Text Mode", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Flip horizontally for beam-splitter glass",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.defaultMirrorMode,
                            onCheckedChange = onUpdateMirrorMode,
                            modifier = Modifier.testTag("studio_mirror_switch")
                        )
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Countdown Before Scroll",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 3, 5, 10).forEach { sec ->
                            FilterChip(
                                selected = preferences.defaultCountdownSeconds == sec,
                                onClick = { onUpdateCountdown(sec) },
                                label = { Text(if (sec == 0) "Off" else "${sec}s") }
                            )
                        }
                    }
                }
            }

            // Text & Background Colors
            item {
                StudioSectionCard(title = "Text & Background Colors") {
                    Text("Text Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(TextColorSwatches) { swatch ->
                            val locked = swatch.isPremium && !preferences.isPremium
                            val selected = preferences.defaultTextColorArgb == swatch.argb
                            ColorSwatchDot(
                                argb = swatch.argb,
                                selected = selected,
                                locked = locked,
                                onClick = {
                                    if (locked) onOpenPremium()
                                    else onUpdateColors(swatch.argb, preferences.defaultBackgroundColorArgb)
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Background Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BackgroundColorSwatches) { swatch ->
                            val locked = swatch.isPremium && !preferences.isPremium
                            val selected = preferences.defaultBackgroundColorArgb == swatch.argb
                            ColorSwatchDot(
                                argb = swatch.argb,
                                selected = selected,
                                locked = locked,
                                onClick = {
                                    if (locked) onOpenPremium()
                                    else onUpdateColors(preferences.defaultTextColorArgb, swatch.argb)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSavePresetDialog) {
        var presetName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text("Save Reading Preset") },
            text = {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Preset name (e.g., Keynote Stage)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("preset_name_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSavePreset(presetName)
                        showSavePresetDialog = false
                    },
                    enabled = presetName.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSavePresetDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudioSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            content()
        }
    }
}

@Composable
fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange
        )
    }
}

@Composable
fun ColorSwatchDot(
    argb: Long,
    selected: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(40.dp)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color(argb),
        border = BorderStroke(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = if (argb == 0xFFFFFFFF || argb == 0xFFFAF7F0 || argb == 0xFFF3E8D2 || argb == 0xFFF8FAFC) {
                        Color(0xFF0F172A)
                    } else Color.White,
                    modifier = Modifier.size(18.dp)
                )
            } else if (locked) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Premium color",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
