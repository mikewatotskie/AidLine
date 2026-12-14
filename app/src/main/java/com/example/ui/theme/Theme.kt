package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class ThemeMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class FirstAidExtendedColors(
    val emergencyCardBg: Color,
    val emergencyCardOnBg: Color,
    val warningSurface: Color,
    val warningBorder: Color,
    val warningText: Color,
    val sageSurface: Color,
    val sageBorder: Color,
    val sageText: Color,
    val amberSurface: Color,
    val amberBorder: Color,
    val amberText: Color,
    val cardBorder: Color,
    val softSand: Color,
    val mutedText: Color,
    val borderWidth: Dp
)

private val LightExtendedColors = FirstAidExtendedColors(
    emergencyCardBg = CrimsonPrimary,
    emergencyCardOnBg = Color.White,
    warningSurface = CrimsonTintLight,
    warningBorder = CrimsonBorderLight,
    warningText = CrimsonPrimary,
    sageSurface = SageTintLight,
    sageBorder = SageBorderLight,
    sageText = SageSuccess,
    amberSurface = AmberNoticeTintLight,
    amberBorder = AmberNoticeBorderLight,
    amberText = AmberNoticeTextLight,
    cardBorder = SubtleBorderLight,
    softSand = SoftSandLight,
    mutedText = InkMutedLight,
    borderWidth = 1.dp
)

private val HighContrastLightExtendedColors = LightExtendedColors.copy(
    emergencyCardBg = HighContrastCrimsonLight,
    warningBorder = HighContrastCrimsonLight,
    warningText = HighContrastCrimsonLight,
    sageBorder = SageSuccess,
    cardBorder = HighContrastBorderLight,
    mutedText = InkPrimaryLight,
    borderWidth = 1.5.dp
)

private val DarkExtendedColors = FirstAidExtendedColors(
    emergencyCardBg = CrimsonPrimary,
    emergencyCardOnBg = Color.White,
    warningSurface = CrimsonTintDark,
    warningBorder = CrimsonBorderDark,
    warningText = CrimsonLight,
    sageSurface = SageTintDark,
    sageBorder = SageBorderDark,
    sageText = SageSuccessDark,
    amberSurface = AmberNoticeTintDark,
    amberBorder = AmberNoticeBorderDark,
    amberText = AmberNoticeTextDark,
    cardBorder = SubtleBorderDark,
    softSand = SoftSandDark,
    mutedText = InkMutedDark,
    borderWidth = 1.dp
)

private val HighContrastDarkExtendedColors = DarkExtendedColors.copy(
    emergencyCardBg = HighContrastCrimsonLight,
    warningBorder = HighContrastCrimsonDark,
    warningText = HighContrastCrimsonDark,
    sageBorder = HighContrastSageDark,
    sageText = HighContrastSageDark,
    cardBorder = HighContrastBorderDark,
    mutedText = Color.White,
    borderWidth = 1.5.dp
)

val LocalFirstAidColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonTintLight,
    onPrimaryContainer = CrimsonDark,
    secondary = SageSuccess,
    onSecondary = Color.White,
    secondaryContainer = SageTintLight,
    onSecondaryContainer = SageSuccess,
    background = WarmCanvasLight,
    onBackground = InkPrimaryLight,
    surface = CardSurfaceLight,
    onSurface = InkPrimaryLight,
    surfaceVariant = SoftSandLight,
    onSurfaceVariant = InkSecondaryLight,
    outline = SubtleBorderLight,
    error = CrimsonPrimary,
    onError = Color.White
)

private val HighContrastLightColorScheme = LightColorScheme.copy(
    primary = HighContrastCrimsonLight,
    background = HighContrastCanvasLight,
    surface = HighContrastCanvasLight,
    onBackground = Color.Black,
    onSurface = Color.Black,
    onSurfaceVariant = Color(0xFF1F1B18),
    outline = HighContrastBorderLight
)

private val DarkColorScheme = darkColorScheme(
    primary = CrimsonLight,
    onPrimary = Color(0xFF2B0606),
    primaryContainer = CrimsonTintDark,
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = SageSuccessDark,
    onSecondary = Color(0xFF002117),
    secondaryContainer = SageTintDark,
    onSecondaryContainer = Color(0xFFB7F0DC),
    background = WarmCanvasDark,
    onBackground = InkPrimaryDark,
    surface = CardSurfaceDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SoftSandDark,
    onSurfaceVariant = InkSecondaryDark,
    outline = SubtleBorderDark,
    error = CrimsonLight,
    onError = Color(0xFF2B0606)
)

private val HighContrastDarkColorScheme = DarkColorScheme.copy(
    primary = HighContrastCrimsonDark,
    onPrimary = Color.Black,
    background = HighContrastCanvasDark,
    surface = HighContrastCardDark,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFEAEAEA),
    outline = HighContrastBorderDark
)

@Composable
fun FirstAidCompanionTheme(
    themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    highContrast: Boolean = false,
    textScalePercent: Int = 100,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.FOLLOW_SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = when {
        isDark && highContrast -> HighContrastDarkColorScheme
        isDark -> DarkColorScheme
        highContrast -> HighContrastLightColorScheme
        else -> LightColorScheme
    }

    val extendedColors = when {
        isDark && highContrast -> HighContrastDarkExtendedColors
        isDark -> DarkExtendedColors
        highContrast -> HighContrastLightExtendedColors
        else -> LightExtendedColors
    }

    val currentDensity = LocalDensity.current
    val scaleFactor = (textScalePercent.coerceIn(100, 150) / 100f)
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * scaleFactor
    )

    CompositionLocalProvider(
        LocalFirstAidColors provides extendedColors,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FirstAidTypography,
            content = content
        )
    }
}
