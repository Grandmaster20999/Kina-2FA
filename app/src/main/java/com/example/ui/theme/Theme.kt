package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KinaLightColorScheme = lightColorScheme(
    primary = KinaPlum,
    onPrimary = KinaWhite,
    primaryContainer = KinaLilacBase,
    onPrimaryContainer = KinaPlum,
    secondary = KinaLilacBase,
    onSecondary = KinaInkAlt,
    secondaryContainer = KinaLilacTint,
    onSecondaryContainer = KinaPlum,
    tertiary = KinaPlumHover,
    onTertiary = KinaWhite,
    background = KinaBackground,
    onBackground = KinaInkDark,
    surface = KinaWhite,
    onSurface = KinaInkDark,
    surfaceVariant = KinaLilacTint,
    onSurfaceVariant = KinaMuted,
    outline = KinaBorder,
    outlineVariant = KinaDividerSoft,
    error = KinaDanger,
    onError = KinaWhite
)

val KinaShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KinaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KinaLightColorScheme,
        typography = KinaTypography,
        shapes = KinaShapes,
        content = content
    )
}
