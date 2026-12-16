package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.ReadingPresetEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.telePromptDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "teleprompt_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SCROLL_SPEED = floatPreferencesKey("scroll_speed")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val LINE_SPACING = floatPreferencesKey("line_spacing")
        val HORIZONTAL_MARGIN_DP = floatPreferencesKey("horizontal_margin_dp")
        val TEXT_ALIGNMENT = intPreferencesKey("text_alignment")
        val FONT_KEY = stringPreferencesKey("font_key")
        val TEXT_COLOR_ARGB = longPreferencesKey("text_color_argb")
        val BG_COLOR_ARGB = longPreferencesKey("bg_color_argb")
        val MIRROR_MODE = booleanPreferencesKey("mirror_mode")
        val COUNTDOWN_SECONDS = intPreferencesKey("countdown_seconds")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val VOICE_CONTROL_ENABLED = booleanPreferencesKey("voice_control_enabled")
        val VOICE_PACED_SCROLLING = booleanPreferencesKey("voice_paced_scrolling")
        val VOICE_START_KEYWORD = stringPreferencesKey("voice_start_keyword")
        val VOICE_PAUSE_KEYWORD = stringPreferencesKey("voice_pause_keyword")
        val VOICE_RESUME_KEYWORD = stringPreferencesKey("voice_resume_keyword")
        val FLOATING_OPACITY = floatPreferencesKey("floating_opacity")
        val FLOATING_TRANSPARENT_BG = booleanPreferencesKey("floating_transparent_bg")
        val FLOATING_WIDTH_DP = intPreferencesKey("floating_width_dp")
        val FLOATING_HEIGHT_DP = intPreferencesKey("floating_height_dp")
        val FLOATING_FONT_SIZE_SP = floatPreferencesKey("floating_font_size_sp")
        val FLOATING_SCROLL_SPEED = floatPreferencesKey("floating_scroll_speed")
        val IS_PREMIUM = booleanPreferencesKey("is_premium")
        val PREMIUM_PLAN_NAME = stringPreferencesKey("premium_plan_name")
    }

    val preferencesFlow: Flow<TeleprompterPreferences> = context.telePromptDataStore.data.map { prefs ->
        TeleprompterPreferences(
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { AppThemeMode.valueOf(it) }.getOrDefault(AppThemeMode.DARK)
            } ?: AppThemeMode.DARK,
            defaultScrollSpeed = prefs[Keys.SCROLL_SPEED] ?: 3.2f,
            defaultFontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 36f,
            defaultLineSpacing = prefs[Keys.LINE_SPACING] ?: 1.45f,
            defaultHorizontalMarginDp = prefs[Keys.HORIZONTAL_MARGIN_DP] ?: 24f,
            defaultTextAlignment = ScriptTextAlignment.fromCode(prefs[Keys.TEXT_ALIGNMENT] ?: 0),
            defaultFontKey = prefs[Keys.FONT_KEY] ?: ScriptFontOption.LEXEND.key,
            defaultTextColorArgb = prefs[Keys.TEXT_COLOR_ARGB] ?: 0xFFF8FAFC,
            defaultBackgroundColorArgb = prefs[Keys.BG_COLOR_ARGB] ?: 0xFF0B0F17,
            defaultMirrorMode = prefs[Keys.MIRROR_MODE] ?: false,
            defaultCountdownSeconds = prefs[Keys.COUNTDOWN_SECONDS] ?: 3,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            voiceControlEnabled = prefs[Keys.VOICE_CONTROL_ENABLED] ?: false,
            voicePacedScrolling = prefs[Keys.VOICE_PACED_SCROLLING] ?: true,
            voiceStartKeyword = prefs[Keys.VOICE_START_KEYWORD] ?: "start",
            voicePauseKeyword = prefs[Keys.VOICE_PAUSE_KEYWORD] ?: "pause",
            voiceResumeKeyword = prefs[Keys.VOICE_RESUME_KEYWORD] ?: "resume",
            floatingOpacity = prefs[Keys.FLOATING_OPACITY] ?: 0.88f,
            floatingTransparentBg = prefs[Keys.FLOATING_TRANSPARENT_BG] ?: false,
            floatingWidthDp = prefs[Keys.FLOATING_WIDTH_DP] ?: 320,
            floatingHeightDp = prefs[Keys.FLOATING_HEIGHT_DP] ?: 220,
            floatingFontSizeSp = prefs[Keys.FLOATING_FONT_SIZE_SP] ?: 20f,
            floatingScrollSpeed = prefs[Keys.FLOATING_SCROLL_SPEED] ?: 2.8f,
            isPremium = prefs[Keys.IS_PREMIUM] ?: false,
            premiumPlanName = prefs[Keys.PREMIUM_PLAN_NAME] ?: ""
        )
    }

    suspend fun updateThemeMode(mode: AppThemeMode) {
        context.telePromptDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateScrollSpeed(speed: Float) {
        context.telePromptDataStore.edit { it[Keys.SCROLL_SPEED] = speed.coerceIn(0.5f, 10f) }
    }

    suspend fun updateFontSize(sizeSp: Float) {
        context.telePromptDataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(18f, 72f) }
    }

    suspend fun updateLineSpacing(multiplier: Float) {
        context.telePromptDataStore.edit { it[Keys.LINE_SPACING] = multiplier.coerceIn(1.1f, 2.2f) }
    }

    suspend fun updateHorizontalMargin(marginDp: Float) {
        context.telePromptDataStore.edit { it[Keys.HORIZONTAL_MARGIN_DP] = marginDp.coerceIn(8f, 72f) }
    }

    suspend fun updateTextAlignment(alignment: ScriptTextAlignment) {
        context.telePromptDataStore.edit { it[Keys.TEXT_ALIGNMENT] = alignment.code }
    }

    suspend fun updateFontKey(fontKey: String) {
        context.telePromptDataStore.edit { it[Keys.FONT_KEY] = fontKey }
    }

    suspend fun updateColors(textColorArgb: Long, backgroundColorArgb: Long) {
        context.telePromptDataStore.edit {
            it[Keys.TEXT_COLOR_ARGB] = textColorArgb
            it[Keys.BG_COLOR_ARGB] = backgroundColorArgb
        }
    }

    suspend fun updateMirrorMode(enabled: Boolean) {
        context.telePromptDataStore.edit { it[Keys.MIRROR_MODE] = enabled }
    }

    suspend fun updateCountdownSeconds(seconds: Int) {
        context.telePromptDataStore.edit { it[Keys.COUNTDOWN_SECONDS] = seconds.coerceIn(0, 15) }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        context.telePromptDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun updateVoiceSettings(
        enabled: Boolean? = null,
        pacedScrolling: Boolean? = null,
        startKeyword: String? = null,
        pauseKeyword: String? = null,
        resumeKeyword: String? = null
    ) {
        context.telePromptDataStore.edit { prefs ->
            enabled?.let { prefs[Keys.VOICE_CONTROL_ENABLED] = it }
            pacedScrolling?.let { prefs[Keys.VOICE_PACED_SCROLLING] = it }
            startKeyword?.let { prefs[Keys.VOICE_START_KEYWORD] = it.trim().lowercase().ifEmpty { "start" } }
            pauseKeyword?.let { prefs[Keys.VOICE_PAUSE_KEYWORD] = it.trim().lowercase().ifEmpty { "pause" } }
            resumeKeyword?.let { prefs[Keys.VOICE_RESUME_KEYWORD] = it.trim().lowercase().ifEmpty { "resume" } }
        }
    }

    suspend fun updateFloatingSettings(
        opacity: Float? = null,
        transparentBg: Boolean? = null,
        widthDp: Int? = null,
        heightDp: Int? = null,
        fontSizeSp: Float? = null,
        scrollSpeed: Float? = null
    ) {
        context.telePromptDataStore.edit { prefs ->
            opacity?.let { prefs[Keys.FLOATING_OPACITY] = it.coerceIn(0.25f, 1.0f) }
            transparentBg?.let { prefs[Keys.FLOATING_TRANSPARENT_BG] = it }
            widthDp?.let { prefs[Keys.FLOATING_WIDTH_DP] = it.coerceIn(200, 520) }
            heightDp?.let { prefs[Keys.FLOATING_HEIGHT_DP] = it.coerceIn(130, 520) }
            fontSizeSp?.let { prefs[Keys.FLOATING_FONT_SIZE_SP] = it.coerceIn(14f, 40f) }
            scrollSpeed?.let { prefs[Keys.FLOATING_SCROLL_SPEED] = it.coerceIn(0.5f, 10f) }
        }
    }

    suspend fun applyPreset(preset: ReadingPresetEntity) {
        context.telePromptDataStore.edit { prefs ->
            prefs[Keys.SCROLL_SPEED] = preset.scrollSpeed
            prefs[Keys.FONT_SIZE_SP] = preset.fontSizeSp
            prefs[Keys.LINE_SPACING] = preset.lineSpacingMultiplier
            prefs[Keys.HORIZONTAL_MARGIN_DP] = preset.horizontalMarginDp
            prefs[Keys.TEXT_ALIGNMENT] = preset.textAlignment
            prefs[Keys.FONT_KEY] = preset.fontKey
            prefs[Keys.TEXT_COLOR_ARGB] = preset.textColorArgb
            prefs[Keys.BG_COLOR_ARGB] = preset.backgroundColorArgb
            prefs[Keys.MIRROR_MODE] = preset.mirrorMode
            prefs[Keys.COUNTDOWN_SECONDS] = preset.countdownSeconds
        }
    }

    suspend fun setPremiumStatus(isPremium: Boolean, planName: String = "") {
        context.telePromptDataStore.edit { prefs ->
            prefs[Keys.IS_PREMIUM] = isPremium
            prefs[Keys.PREMIUM_PLAN_NAME] = if (isPremium) planName else ""
        }
    }
}
