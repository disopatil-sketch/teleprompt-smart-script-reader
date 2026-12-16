package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppThemeMode

private val StudioDarkColorScheme = darkColorScheme(
    primary = StudioAmber,
    onPrimary = OnStudioAmber,
    primaryContainer = StudioAmberContainerDark,
    onPrimaryContainer = OnStudioAmberContainerDark,
    secondary = OnAirCyan,
    onSecondary = Color(0xFF042233),
    secondaryContainer = OnAirCyanContainerDark,
    onSecondaryContainer = OnAirCyanTextDark,
    tertiary = StudioEmerald,
    onTertiary = Color(0xFF022C22),
    error = StudioRose,
    onError = Color(0xFF3F0814),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerHighest = DarkSurfaceElevated,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1F2937)
)

private val EditorialLightColorScheme = lightColorScheme(
    primary = StudioAmberDark,
    onPrimary = Color.White,
    primaryContainer = StudioAmberContainerLight,
    onPrimaryContainer = OnStudioAmberContainerLight,
    secondary = OnAirCyanDark,
    onSecondary = Color.White,
    secondaryContainer = OnAirCyanContainerLight,
    onSecondaryContainer = OnAirCyanTextLight,
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    error = Color(0xFFDC2626),
    onError = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerHighest = Color(0xFFE7E2D8),
    outline = LightOutline,
    outlineVariant = Color(0xFFE5E0D5)
)

val TelePromptShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TelePromptTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
    }
    val colorScheme = if (isDark) StudioDarkColorScheme else EditorialLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TelePromptTypography,
        shapes = TelePromptShapes,
        content = content
    )
}
