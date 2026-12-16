package com.example.data.preferences

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import com.example.R

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class ScriptTextAlignment(val code: Int, val label: String) {
    START(0, "Left"),
    CENTER(1, "Center"),
    END(2, "Right");

    fun toComposeTextAlign(): TextAlign = when (this) {
        START -> TextAlign.Start
        CENTER -> TextAlign.Center
        END -> TextAlign.End
    }

    companion object {
        fun fromCode(code: Int): ScriptTextAlignment =
            entries.firstOrNull { it.code == code } ?: START
    }
}

enum class ScriptFontOption(val key: String, val displayName: String, val subtitle: String, val isPremiumOnly: Boolean = false) {
    LEXEND("lexend", "Lexend", "High-legibility reading", false),
    PLUS_JAKARTA("plus_jakarta", "Plus Jakarta", "Clean modern sans", false),
    SPACE_GROTESK("space_grotesk", "Space Grotesk", "Broadcast editorial", false),
    LORA("lora", "Lora Serif", "Classic speech serif", true),
    JETBRAINS_MONO("jetbrains_mono", "JetBrains Mono", "Newsroom typewriter", true);

    fun toFontFamily(): FontFamily = when (this) {
        LEXEND -> FontFamily(Font(R.font.lexend))
        PLUS_JAKARTA -> FontFamily(Font(R.font.plus_jakarta_sans))
        SPACE_GROTESK -> FontFamily(Font(R.font.space_grotesk))
        LORA -> FontFamily(Font(R.font.lora))
        JETBRAINS_MONO -> FontFamily(Font(R.font.jetbrains_mono))
    }

    companion object {
        fun fromKey(key: String): ScriptFontOption =
            entries.firstOrNull { it.key == key } ?: LEXEND
    }
}

data class TeleprompterPreferences(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val defaultScrollSpeed: Float = 3.2f, // 1.0f..10.0f
    val defaultFontSizeSp: Float = 36f, // 18f..72f
    val defaultLineSpacing: Float = 1.45f, // 1.1f..2.2f
    val defaultHorizontalMarginDp: Float = 24f, // 8f..72f
    val defaultTextAlignment: ScriptTextAlignment = ScriptTextAlignment.START,
    val defaultFontKey: String = ScriptFontOption.LEXEND.key,
    val defaultTextColorArgb: Long = 0xFFF8FAFC,
    val defaultBackgroundColorArgb: Long = 0xFF0B0F17,
    val defaultMirrorMode: Boolean = false,
    val defaultCountdownSeconds: Int = 3,
    val keepScreenOn: Boolean = true,
    val voiceControlEnabled: Boolean = false,
    val voicePacedScrolling: Boolean = true,
    val voiceStartKeyword: String = "start",
    val voicePauseKeyword: String = "pause",
    val voiceResumeKeyword: String = "resume",
    val floatingOpacity: Float = 0.88f,
    val floatingTransparentBg: Boolean = false,
    val floatingWidthDp: Int = 320,
    val floatingHeightDp: Int = 220,
    val floatingFontSizeSp: Float = 20f,
    val floatingScrollSpeed: Float = 2.8f,
    val isPremium: Boolean = false,
    val premiumPlanName: String = ""
)

val ScriptCategories = listOf(
    "General",
    "Keynote",
    "Podcast",
    "Presentation",
    "News",
    "Tutorial",
    "Speech"
)

data class ColorSwatch(val name: String, val argb: Long, val isPremium: Boolean = false)

val TextColorSwatches = listOf(
    ColorSwatch("Studio Ivory", 0xFFF8FAFC),
    ColorSwatch("Pure White", 0xFFFFFFFF),
    ColorSwatch("Broadcast Amber", 0xFFFBBF24),
    ColorSwatch("Cue Green", 0xFF4ADE80),
    ColorSwatch("Ice Cyan", 0xFF38BDF8, isPremium = true),
    ColorSwatch("Soft Rose", 0xFFFB7185, isPremium = true),
    ColorSwatch("Ink Charcoal", 0xFF111827),
    ColorSwatch("Deep Navy", 0xFF0F172A, isPremium = true)
)

val BackgroundColorSwatches = listOf(
    ColorSwatch("Obsidian", 0xFF0B0F17),
    ColorSwatch("Pure Black", 0xFF000000),
    ColorSwatch("Slate Studio", 0xFF1E293B),
    ColorSwatch("Midnight Navy", 0xFF0C1A2E, isPremium = true),
    ColorSwatch("Forest Dark", 0xFF0A1F18, isPremium = true),
    ColorSwatch("Warm Paper", 0xFFFAF7F0),
    ColorSwatch("Clean White", 0xFFFFFFFF),
    ColorSwatch("Sepia Stage", 0xFFF3E8D2, isPremium = true)
)
