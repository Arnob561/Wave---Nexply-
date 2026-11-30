package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.ThemeAccent

val LocalWaveAccent = staticCompositionLocalOf { AccentMonochrome }

@Composable
fun WaveTheme(
    accent: ThemeAccent = ThemeAccent.MONOCHROME,
    content: @Composable () -> Unit
) {
    val accentColor = when (accent) {
        ThemeAccent.MONOCHROME -> AccentMonochrome
        ThemeAccent.AMBER -> AccentAmber
        ThemeAccent.SAGE -> AccentSage
        ThemeAccent.LAVENDER -> AccentLavender
    }

    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = WaveBgTop,
        primaryContainer = WaveCardElevated,
        onPrimaryContainer = WaveTextPrimary,
        secondary = WaveTextSecondary,
        onSecondary = WaveBgTop,
        secondaryContainer = WaveCard,
        onSecondaryContainer = WaveTextPrimary,
        tertiary = accentColor.copy(alpha = 0.8f),
        background = WaveBgTop,
        onBackground = WaveTextPrimary,
        surface = WaveSurface,
        onSurface = WaveTextPrimary,
        surfaceVariant = WaveCard,
        onSurfaceVariant = WaveTextSecondary,
        outline = WaveBorder,
        outlineVariant = WaveBorderStrong,
        error = WaveDanger,
        onError = WaveBgTop
    )

    CompositionLocalProvider(LocalWaveAccent provides accentColor) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WaveTypography,
            content = content
        )
    }
}

fun waveBackgroundBrush(): Brush = Brush.verticalGradient(
    colors = listOf(WaveBgTop, WaveBgBottom)
)
