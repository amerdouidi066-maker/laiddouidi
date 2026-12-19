package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class QuestExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentBlue: Color,
    val accentBlueSoft: Color,
    val emerald: Color,
    val emeraldSoft: Color,
    val amber: Color,
    val amberSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val navBarBg: Color
)

private val LightExtendedColors = QuestExtendedColors(
    isDark = false,
    background = LightBackground,
    cardSurface = LightSurface,
    cardElevated = LightSurfaceElevated,
    cardBorder = LightSurfaceBorder,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    textMuted = LightTextMuted,
    accentBlue = BrandBlue,
    accentBlueSoft = BrandBlueContainerLight,
    emerald = BrandEmerald,
    emeraldSoft = BrandEmeraldContainerLight,
    amber = BrandAmber,
    amberSoft = BrandAmberContainerLight,
    danger = BrandRed,
    dangerSoft = BrandRedContainerLight,
    navBarBg = Color(0xFFFFFFFF)
)

private val DarkExtendedColors = QuestExtendedColors(
    isDark = true,
    background = DarkBackground,
    cardSurface = DarkSurface,
    cardElevated = DarkSurfaceElevated,
    cardBorder = DarkSurfaceBorder,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    textMuted = DarkTextMuted,
    accentBlue = BrandBlueDark,
    accentBlueSoft = BrandBlueContainerDark,
    emerald = BrandEmeraldDark,
    emeraldSoft = BrandEmeraldContainerDark,
    amber = BrandAmberDark,
    amberSoft = BrandAmberContainerDark,
    danger = BrandRedDark,
    dangerSoft = BrandRedContainerDark,
    navBarBg = Color(0xFF0E1728)
)

val LocalQuestColors = staticCompositionLocalOf { LightExtendedColors }

private val LightMaterialColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueContainerLight,
    onPrimaryContainer = BrandBlue,
    secondary = BrandEmerald,
    onSecondary = Color.White,
    secondaryContainer = BrandEmeraldContainerLight,
    onSecondaryContainer = BrandEmerald,
    tertiary = BrandAmber,
    onTertiary = Color.White,
    tertiaryContainer = BrandAmberContainerLight,
    onTertiaryContainer = BrandAmber,
    error = BrandRed,
    onError = Color.White,
    errorContainer = BrandRedContainerLight,
    onErrorContainer = BrandRed,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightSurfaceBorder
)

private val DarkMaterialColors = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Color(0xFF082145),
    primaryContainer = BrandBlueContainerDark,
    onPrimaryContainer = BrandBlueDark,
    secondary = BrandEmeraldDark,
    onSecondary = Color(0xFF062C1E),
    secondaryContainer = BrandEmeraldContainerDark,
    onSecondaryContainer = BrandEmeraldDark,
    tertiary = BrandAmberDark,
    onTertiary = Color(0xFF3A2400),
    tertiaryContainer = BrandAmberContainerDark,
    onTertiaryContainer = BrandAmberDark,
    error = BrandRedDark,
    onError = Color(0xFF420A12),
    errorContainer = BrandRedContainerDark,
    onErrorContainer = BrandRedDark,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkSurfaceBorder
)

private val QuestShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object QuestTheme {
    val colors: QuestExtendedColors
        @Composable get() = LocalQuestColors.current
}

@Composable
fun QuestHelperTheme(
    darkTheme: Boolean,
    isArabic: Boolean,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (darkTheme) DarkMaterialColors else LightMaterialColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalQuestColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isArabic),
            shapes = QuestShapes,
            content = content
        )
    }
}
