package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KsWorkDarkColorScheme = darkColorScheme(
    primary = CyanPulse,
    onPrimary = TextInverse,
    primaryContainer = CyanSoft,
    onPrimaryContainer = CyanPulse,
    secondary = BlueCore,
    onSecondary = TextPrimary,
    secondaryContainer = BlueDeep,
    onSecondaryContainer = TextPrimary,
    tertiary = StatusViolet,
    onTertiary = TextInverse,
    tertiaryContainer = StatusVioletBg,
    onTertiaryContainer = StatusViolet,
    background = NavyDeep,
    onBackground = TextPrimary,
    surface = NavyBase,
    onSurface = TextPrimary,
    surfaceVariant = NavySurface,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavyBase,
    surfaceContainer = NavySurface,
    surfaceContainerHigh = NavySurfaceElevated,
    surfaceContainerHighest = NavySurfaceHigh,
    outline = NavyBorder,
    outlineVariant = NavyBorderSubtle,
    error = StatusRose,
    onError = TextPrimary,
    errorContainer = StatusRoseBg,
    onErrorContainer = StatusRose
)

val KsWorkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KsWorkProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KsWorkDarkColorScheme,
        typography = KsWorkTypography,
        shapes = KsWorkShapes,
        content = content
    )
}
