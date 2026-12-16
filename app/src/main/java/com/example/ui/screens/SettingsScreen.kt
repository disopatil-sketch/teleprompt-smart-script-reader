package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.preferences.AppThemeMode
import com.example.data.preferences.BackgroundColorSwatches
import com.example.data.preferences.TeleprompterPreferences
import com.example.data.preferences.TextColorSwatches
import java.util.Locale

@Composable
fun SettingsScreen(
    preferences: TeleprompterPreferences,
    onUpdateThemeMode: (AppThemeMode) -> Unit,
    onUpdateDefaultScrollSpeed: (Float) -> Unit,
    onUpdateDefaultFontSize: (Float) -> Unit,
    onUpdateDefaultColors: (Long, Long) -> Unit,
    onUpdateKeepScreenOn: (Boolean) -> Unit,
    onUpdateVoiceSettings: (
        enabled: Boolean?,
        pacedScrolling: Boolean?,
        startKeyword: String?,
        pauseKeyword: String?,
        resumeKeyword: String?
    ) -> Unit,
    onBackupLibrary: () -> Unit,
    onRestoreLibrary: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    var startWord by remember(preferences.voiceStartKeyword) { mutableStateOf(preferences.voiceStartKeyword) }
    var pauseWord by remember(preferences.voicePauseKeyword) { mutableStateOf(preferences.voicePauseKeyword) }
    var resumeWord by remember(preferences.voiceResumeKeyword) { mutableStateOf(preferences.voiceResumeKeyword) }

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
                Column {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Defaults, voice commands, backups & app info",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Premium Status Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPremium)
                        .testTag("settings_premium_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column {
                                Text(
                                    text = if (preferences.isPremium) "TelePrompt Premium Active" else "Upgrade to TelePrompt Premium",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (preferences.isPremium) {
                                        "Plan: ${preferences.premiumPlanName.ifBlank { "Pro" }} • Ad-free & all fonts unlocked"
                                    } else {
                                        "Remove ads everywhere & unlock pro fonts & studio palettes"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Theme Selection
            item {
                SettingsGroupCard(title = "Appearance & Theme") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode,
                                onClick = { onUpdateThemeMode(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_chip_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Default Teleprompter Settings
            item {
                SettingsGroupCard(title = "Default Teleprompter Settings") {
                    LabeledSliderRow(
                        label = "Default Scrolling Speed",
                        valueText = String.format(Locale.US, "%.1fx", preferences.defaultScrollSpeed),
                        value = preferences.defaultScrollSpeed,
                        valueRange = 0.5f..10f,
                        onValueChange = onUpdateDefaultScrollSpeed
                    )
                    LabeledSliderRow(
                        label = "Default Font Size",
                        valueText = "${preferences.defaultFontSizeSp.toInt()} sp",
                        value = preferences.defaultFontSizeSp,
                        valueRange = 18f..72f,
                        onValueChange = onUpdateDefaultFontSize
                    )

                    Text("Default Text Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(TextColorSwatches) { swatch ->
                            val locked = swatch.isPremium && !preferences.isPremium
                            ColorSwatchDot(
                                argb = swatch.argb,
                                selected = preferences.defaultTextColorArgb == swatch.argb,
                                locked = locked,
                                onClick = {
                                    if (locked) onOpenPremium()
                                    else onUpdateDefaultColors(swatch.argb, preferences.defaultBackgroundColorArgb)
                                }
                            )
                        }
                    }

                    Text("Default Background Color", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(BackgroundColorSwatches) { swatch ->
                            val locked = swatch.isPremium && !preferences.isPremium
                            ColorSwatchDot(
                                argb = swatch.argb,
                                selected = preferences.defaultBackgroundColorArgb == swatch.argb,
                                locked = locked,
                                onClick = {
                                    if (locked) onOpenPremium()
                                    else onUpdateDefaultColors(preferences.defaultTextColorArgb, swatch.argb)
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Keep Screen Always On", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Prevent screen sleep while reading scripts",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.keepScreenOn,
                            onCheckedChange = onUpdateKeepScreenOn
                        )
                    }
                }
            }

            // Voice Control Settings
            item {
                SettingsGroupCard(title = "Voice-Controlled Scrolling") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Column {
                                Text("Enable Voice Control by Default", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "Hands-free voice commands in teleprompter",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = preferences.voiceControlEnabled,
                            onCheckedChange = { onUpdateVoiceSettings(it, null, null, null, null) },
                            modifier = Modifier.testTag("settings_voice_enabled_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice-Paced Speech Scrolling", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Advances script automatically while speaking",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.voicePacedScrolling,
                            onCheckedChange = { onUpdateVoiceSettings(null, it, null, null, null) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = startWord,
                            onValueChange = {
                                startWord = it
                                onUpdateVoiceSettings(null, null, it, null, null)
                            },
                            label = { Text("Start") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = pauseWord,
                            onValueChange = {
                                pauseWord = it
                                onUpdateVoiceSettings(null, null, null, it, null)
                            },
                            label = { Text("Pause") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = resumeWord,
                            onValueChange = {
                                resumeWord = it
                                onUpdateVoiceSettings(null, null, null, null, it)
                            },
                            label = { Text("Resume") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Offline Backup & Restore
            item {
                SettingsGroupCard(title = "Offline Backup & Restore") {
                    Text(
                        text = "All scripts, folders, and reading presets stay private on your device. Export a JSON backup anytime or restore from a previous backup.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onBackupLibrary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_backup_btn")
                        ) {
                            Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Backup")
                        }
                        OutlinedButton(
                            onClick = onRestoreLibrary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_restore_btn")
                        ) {
                            Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }

            // Legal, Support & About
            item {
                SettingsGroupCard(title = "Support & Information") {
                    SettingsActionRow(
                        icon = Icons.Filled.PrivacyTip,
                        title = "Privacy Policy",
                        subtitle = "Offline storage, microphone & AdMob disclosures",
                        onClick = { showPrivacyDialog = true },
                        testTag = "settings_privacy_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Filled.Email,
                        title = "Contact Support",
                        subtitle = "support@telepromptreader.app",
                        onClick = {
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:support@telepromptreader.app")
                                putExtra(Intent.EXTRA_SUBJECT, "TelePrompt Support Request (v${BuildConfig.VERSION_NAME})")
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        testTag = "settings_contact_row"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        icon = Icons.Filled.Info,
                        title = "About TelePrompt",
                        subtitle = "Version ${BuildConfig.VERSION_NAME} • Dedicated Smart Script Reader",
                        onClick = { showAboutDialog = true },
                        testTag = "settings_about_row"
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "TelePrompt – Smart Script Reader is designed offline-first.\n\n" +
                        "• Scripts, folders, and reading presets are stored locally on your device using Room Database and DataStore.\n" +
                        "• No account, sign-in, or cloud upload is required.\n" +
                        "• Microphone access (RECORD_AUDIO) is used solely for voice-controlled scrolling and audio capture during video recording.\n" +
                        "• Camera access (CAMERA) is used solely when you open Record Video mode to capture video clips saved locally to Movies/TelePrompt.\n" +
                        "• Display-over-apps permission is used solely to show the Floating Teleprompter window when launched by you.\n" +
                        "• Google AdMob may serve banner, native, or interstitial ads on free plans outside of script reading. Upgrading to Premium removes all ads completely."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About TelePrompt") },
            text = {
                Text(
                    "TelePrompt – Smart Script Reader\n" +
                        "Version ${BuildConfig.VERSION_NAME}\n\n" +
                        "A dedicated, lightweight, offline-friendly teleprompter and script-reading studio crafted for speakers, presenters, educators, and broadcasters."
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Done") }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
private fun SettingsActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
