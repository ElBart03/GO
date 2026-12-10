package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class GoScannerExtendedColors(
    val success: Color,
    val successBg: Color,
    val successBorder: Color,
    val danger: Color,
    val dangerBg: Color,
    val dangerBorder: Color,
    val info: Color,
    val infoBg: Color,
    val infoBorder: Color,
    val warnText: Color,
    val warnBg: Color,
    val warnBorder: Color,
    val surfaceSec: Color,
    val border: Color,
    val textSec: Color,
    val topBarBg: Color,
    val dockBg: Color,
    val dockBorder: Color,
    val cardGradientEnd: Color,
    val cardSubtleBorder: Color,
    val isDark: Boolean
)

private val LightExtendedColors = GoScannerExtendedColors(
    success = EmeraldSuccess,
    successBg = LightSuccessBg,
    successBorder = LightSuccessBorder,
    danger = CrimsonDanger,
    dangerBg = LightDangerBg,
    dangerBorder = LightDangerBorder,
    info = CyanAccent,
    infoBg = LightInfoBg,
    infoBorder = LightInfoBorder,
    warnText = AmberWarn,
    warnBg = LightWarnBg,
    warnBorder = LightWarnBorder,
    surfaceSec = LightSurfaceSec,
    border = LightBorder,
    textSec = LightTextSec,
    topBarBg = LightTopBarBg,
    dockBg = LightDockBg,
    dockBorder = LightDockBorder,
    cardGradientEnd = LightCardGradientEnd,
    cardSubtleBorder = LightCardSubtleBorder,
    isDark = false
)

private val DarkExtendedColors = GoScannerExtendedColors(
    success = DarkTealSuccess,
    successBg = DarkSuccessBg,
    successBorder = DarkSuccessBorder,
    danger = RoseDangerBright,
    dangerBg = DarkDangerBg,
    dangerBorder = DarkDangerBorder,
    info = CyanAccentLight,
    infoBg = DarkInfoBg,
    infoBorder = DarkInfoBorder,
    warnText = DarkWarnText,
    warnBg = DarkWarnBg,
    warnBorder = DarkWarnBorder,
    surfaceSec = DarkSurfaceSec,
    border = DarkBorder,
    textSec = DarkTextSec,
    topBarBg = DarkTopBarBg,
    dockBg = DarkDockBg,
    dockBorder = DarkDockBorder,
    cardGradientEnd = DarkCardGradientEnd,
    cardSubtleBorder = DarkCardSubtleBorder,
    isDark = true
)

val LocalGoColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = SlatePrimary,
    onPrimary = Color.White,
    secondary = CyanAccent,
    onSecondary = Color.White,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextMain,
    surface = LightSurface,
    onSurface = LightTextMain,
    surfaceVariant = LightSurfaceSec,
    onSurfaceVariant = LightTextSec,
    outline = LightBorder,
    error = CrimsonDanger,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTextMain,
    onPrimary = DarkBg,
    secondary = CyanAccentLight,
    onSecondary = DarkBg,
    tertiary = DarkTealSuccess,
    onTertiary = DarkBg,
    background = DarkBg,
    onBackground = DarkTextMain,
    surface = DarkSurface,
    onSurface = DarkTextMain,
    surfaceVariant = DarkSurfaceSec,
    onSurfaceVariant = DarkTextSec,
    outline = DarkBorder,
    error = RoseDangerBright,
    onError = DarkBg
)

@Composable
fun GoScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalGoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
