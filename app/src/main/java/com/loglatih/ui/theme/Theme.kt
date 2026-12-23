package com.loglatih.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Ink, onPrimary = Lime,
    secondary = Lime, onSecondary = Ink,
    background = Cream, onBackground = Ink,
    surface = CardWhite, onSurface = Ink,
    surfaceVariant = SoftBeige, onSurfaceVariant = Muted,
    primaryContainer = LimeSoft, onPrimaryContainer = Ink
)

private val DarkColors = darkColorScheme(
    primary = Lime, onPrimary = Ink,
    secondary = Lime, onSecondary = Ink,
    background = Color(0xFF0F1115), onBackground = Color(0xFFF2F3F5),
    surface = Color(0xFF1A1D24), onSurface = Color(0xFFF2F3F5),
    surfaceVariant = Color(0xFF2A2E37), onSurfaceVariant = Color(0xFF9AA0AA),
    primaryContainer = Color(0xFF2E3A10), onPrimaryContainer = Color(0xFFF2F3F5)
)

/** tema: "sistem", "terang", atau "gelap" (nilai dari settings.json). */
@Composable
fun LogLatihTheme(tema: String = "sistem", content: @Composable () -> Unit) {
    val dark = when (tema) {
        "gelap" -> true
        "terang" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (dark) DarkColors else LightColors, content = content)
}
