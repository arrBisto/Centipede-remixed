package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CyberDarkColorScheme =
  darkColorScheme(
    primary = NeonCyan,
    onPrimary = CyberVoid,
    primaryContainer = CyberSteelMid,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = CyberVoid,
    tertiary = ToxicGreen,
    onTertiary = CyberVoid,
    background = CyberVoid,
    onBackground = HudTextPrimary,
    surface = CyberSteelDark,
    onSurface = HudTextPrimary,
    surfaceVariant = CyberSteelMid,
    onSurfaceVariant = HudTextSecondary,
    outline = CyberSteelBorder,
    error = AlertCrimson,
    onError = CyberVoid,
  )

@Composable
fun CyberpedeTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = CyberDarkColorScheme,
    typography = CyberTypography,
    content = content,
  )
}
