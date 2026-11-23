package com.bonk.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class NeumorphicColors(
    val surface: Color,
    val lightShadow: Color,
    val darkShadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val border: Color,
    val accent: Color,
    val isDark: Boolean
)

val DarkNeumorphicColors = NeumorphicColors(
    surface = MonoDarkSurface,
    lightShadow = MonoDarkLightShadow,
    darkShadow = MonoDarkDarkShadow,
    textPrimary = MonoDarkTextPrimary,
    textSecondary = MonoDarkTextSecondary,
    border = MonoDarkBorder,
    accent = MonoDarkAccent,
    isDark = true
)

val LightNeumorphicColors = NeumorphicColors(
    surface = MonoLightSurface,
    lightShadow = MonoLightLightShadow,
    darkShadow = MonoLightDarkShadow,
    textPrimary = MonoLightTextPrimary,
    textSecondary = MonoLightTextSecondary,
    border = MonoLightBorder,
    accent = MonoLightAccent,
    isDark = false
)

val LocalNeumorphicColors = staticCompositionLocalOf { DarkNeumorphicColors }

@Composable
fun BonkTheme(
    darkTheme: Boolean = true, // Default to sleek matte dark neumorphism
    content: @Composable () -> Unit
) {
    val neumorphicColors = if (darkTheme) DarkNeumorphicColors else LightNeumorphicColors

    CompositionLocalProvider(
        LocalNeumorphicColors provides neumorphicColors
    ) {
        content()
    }
}
