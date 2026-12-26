package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class SemanticColors(
    val positive: Color,
    val positiveContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val critical: Color,
    val criticalContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val heroTint: Color,
    val chartGrid: Color,
)

private val LightSemanticColors = SemanticColors(
    positive = Color(0xFF059669),
    positiveContainer = Color(0xFFECFDF5),
    warning = Color(0xFFD97706),
    warningContainer = Color(0xFFFEF3C7),
    critical = Color(0xFFD90429),
    criticalContainer = Color(0xFFFFE5E9),
    info = Color(0xFF0284C7),
    infoContainer = Color(0xFFE0F2FE),
    cardBorder = Color(0xFFE5E7EB),
    heroTint = Color(0xFF9E001A),
    chartGrid = Color(0xFFEBEEF2),
)

private val DarkSemanticColors = SemanticColors(
    positive = Color(0xFF34D399),
    positiveContainer = Color(0xFF0C3B2D),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF3E2905),
    critical = Color(0xFFFF5C6A),
    criticalContainer = Color(0xFF4A1219),
    info = Color(0xFF38BDF8),
    infoContainer = Color(0xFF0E3046),
    cardBorder = Color(0xFF262D3B),
    heroTint = Color(0xFF7D0016),
    chartGrid = Color(0xFF232A38),
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

private val DarkColorScheme = darkColorScheme(
    primary = DarkTelecomRed,
    onPrimary = DarkOnTelecomRed,
    primaryContainer = DarkTelecomRedContainer,
    onPrimaryContainer = DarkOnTelecomRedContainer,
    secondary = DarkSlate,
    onSecondary = DarkOnSlate,
    secondaryContainer = DarkSlateContainer,
    onSecondaryContainer = DarkOnSlateContainer,
    tertiary = DarkEmerald,
    onTertiary = DarkOnEmerald,
    tertiaryContainer = DarkEmeraldContainer,
    onTertiaryContainer = DarkOnEmeraldContainer,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4C1414),
    onErrorContainer = Color(0xFFFECACA),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurf,
    onSurface = DarkText,
    surfaceVariant = DarkSurfVar,
    onSurfaceVariant = DarkTextMuted,
    surfaceContainerLow = DarkSurfLow,
    surfaceContainer = DarkSurfCont,
    surfaceContainerHigh = DarkSurfHigh,
    outline = DarkOut,
    outlineVariant = DarkOutVar,
)

private val LightColorScheme = lightColorScheme(
    primary = TelecomRed,
    onPrimary = OnTelecomRed,
    primaryContainer = TelecomRedContainer,
    onPrimaryContainer = OnTelecomRedContainer,
    secondary = TelecomDeep,
    onSecondary = OnTelecomDeep,
    secondaryContainer = TelecomDeepContainer,
    onSecondaryContainer = OnTelecomDeepContainer,
    tertiary = EmeraldAccent,
    onTertiary = OnEmeraldAccent,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    error = DangerCrimson,
    onError = OnDangerCrimson,
    errorContainer = DangerContainer,
    onErrorContainer = OnDangerContainer,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurf,
    onSurface = LightText,
    surfaceVariant = LightSurfVar,
    onSurfaceVariant = LightTextMuted,
    surfaceContainerLow = LightSurfLow,
    surfaceContainer = LightSurfCont,
    surfaceContainerHigh = LightSurfHigh,
    outline = LightOut,
    outlineVariant = LightOutVar,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BaPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
