package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val VibexDarkColorScheme = darkColorScheme(
    primary = VibexPink,
    onPrimary = TextPrimary,
    primaryContainer = VibexPinkDeep,
    onPrimaryContainer = TextPrimary,
    secondary = VibexCyan,
    onSecondary = OnAccentDark,
    secondaryContainer = ElevatedSurface,
    onSecondaryContainer = VibexCyan,
    tertiary = VibexAmber,
    onTertiary = OnAccentDark,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedSurface,
    onSurfaceVariant = TextSecondary,
    outline = CardStroke,
    error = VibexError,
    onError = TextPrimary,
)

private val VibexShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun VibexTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = VibexDarkColorScheme,
            typography = Typography,
            shapes = VibexShapes,
            content = content
        )
    }
}
