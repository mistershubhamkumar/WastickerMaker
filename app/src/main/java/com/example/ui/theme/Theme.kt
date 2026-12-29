package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode

private val StudioDarkColorScheme = darkColorScheme(
    primary = StudioViolet,
    onPrimary = Color.White,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = StudioMagenta,
    onSecondary = Color.White,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = StudioCyan,
    onTertiary = Color(0xFF002028),
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceMuted,
    outline = Color(0xFF3E3762),
    outlineVariant = Color(0xFF282247),
    error = StudioError,
    onError = Color.White
)

private val StudioLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = Color.White,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceMuted,
    outline = Color(0xFFC8C0E0),
    outlineVariant = Color(0xFFE0DAEF),
    error = Color(0xFFD92D20),
    onError = Color.White
)

val StudioShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

data class GlassTokens(
    val isDark: Boolean,
    val cardFill: Color,
    val cardBorder: Color,
    val cardHighlight: Color,
    val subtleFill: Color,
    val backdropTop: Color,
    val backdropBottom: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val glowTertiary: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        isDark = true,
        cardFill = Color(0xAA191432),
        cardBorder = Color(0x38FFFFFF),
        cardHighlight = Color(0x1CFFFFFF),
        subtleFill = Color(0x18FFFFFF),
        backdropTop = DarkBackground,
        backdropBottom = DarkBackgroundDeep,
        glowPrimary = StudioViolet.copy(alpha = 0.24f),
        glowSecondary = StudioMagenta.copy(alpha = 0.20f),
        glowTertiary = StudioCyan.copy(alpha = 0.14f)
    )
}

@Composable
fun StickerStudioTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) StudioDarkColorScheme else StudioLightColorScheme
    val glassTokens = if (useDark) {
        GlassTokens(
            isDark = true,
            cardFill = Color(0xB8181331),
            cardBorder = Color(0x38FFFFFF),
            cardHighlight = Color(0x1EFFFFFF),
            subtleFill = Color(0x18FFFFFF),
            backdropTop = DarkBackground,
            backdropBottom = DarkBackgroundDeep,
            glowPrimary = StudioViolet.copy(alpha = 0.28f),
            glowSecondary = StudioMagenta.copy(alpha = 0.22f),
            glowTertiary = StudioCyan.copy(alpha = 0.16f)
        )
    } else {
        GlassTokens(
            isDark = false,
            cardFill = Color(0xCCFFFFFF),
            cardBorder = Color(0xFFFFFFFF),
            cardHighlight = Color(0x88FFFFFF),
            subtleFill = Color(0x145E35B1),
            backdropTop = Color(0xFFF6F3FF),
            backdropBottom = Color(0xFFEBE6FA),
            glowPrimary = LightPrimary.copy(alpha = 0.14f),
            glowSecondary = LightSecondary.copy(alpha = 0.11f),
            glowTertiary = LightTertiary.copy(alpha = 0.11f)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = StudioShapes,
            content = content
        )
    }
}
