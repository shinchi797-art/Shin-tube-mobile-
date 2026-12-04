package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

private val ShinDarkColorScheme = darkColorScheme(
    primary = ShinBrand,
    onPrimary = ShinBrandForeground,
    primaryContainer = ShinBrandDark,
    onPrimaryContainer = ShinBrandForeground,
    secondary = ShinSurface,
    onSecondary = ShinForeground,
    secondaryContainer = ShinSurfaceHover,
    onSecondaryContainer = ShinForeground,
    tertiary = ShinVerified,
    onTertiary = ShinBrandForeground,
    background = ShinBackground,
    onBackground = ShinForeground,
    surface = ShinCard,
    onSurface = ShinForeground,
    surfaceVariant = ShinSurface,
    onSurfaceVariant = ShinMutedForeground,
    surfaceContainerLowest = ShinBackground,
    surfaceContainerLow = ShinCard,
    surfaceContainer = ShinSurface,
    surfaceContainerHigh = ShinSurfaceHover,
    outline = ShinBorder,
    outlineVariant = ShinBorder,
    error = ShinDestructive,
    onError = ShinBrandForeground,
)

private val ShinShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ShinTubeTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = ShinDarkColorScheme,
            typography = ShinTypography,
            shapes = ShinShapes,
            content = content,
        )
    }
}
