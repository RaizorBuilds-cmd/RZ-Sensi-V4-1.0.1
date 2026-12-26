package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RzDarkColorScheme = darkColorScheme(
    primary = RzCyan,
    onPrimary = RzOnCyan,
    primaryContainer = RzCyanContainer,
    onPrimaryContainer = RzCyan,
    secondary = RzEmber,
    onSecondary = RzOnEmber,
    secondaryContainer = RzEmberContainer,
    onSecondaryContainer = RzEmber,
    tertiary = RzEmerald,
    onTertiary = RzOnCyan,
    tertiaryContainer = RzEmeraldContainer,
    onTertiaryContainer = RzEmerald,
    background = RzBackground,
    onBackground = RzTextPrimary,
    surface = RzSurface,
    onSurface = RzTextPrimary,
    surfaceVariant = RzSurfaceVariant,
    onSurfaceVariant = RzTextSecondary,
    surfaceContainerLowest = RzBackground,
    surfaceContainerLow = RzSurface,
    surfaceContainer = RzSurfaceVariant,
    surfaceContainerHigh = RzSurfaceElevated,
    surfaceContainerHighest = Color(0xFF2B3240),
    outline = RzOutline,
    outlineVariant = RzOutlineBright,
    error = RzRed,
    onError = RzTextPrimary,
)

// Tighter, technical corner geometry for a crisp professional hardware utility feel
val RzShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(14.dp),
)

@Composable
fun RzSensiTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = RzDarkColorScheme,
        typography = Typography,
        shapes = RzShapes,
        content = content,
    )
}
