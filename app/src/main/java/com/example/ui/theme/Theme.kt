package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BsiEmeraldDeep,
    onPrimary = Color(0xFFFFFEFA),
    primaryContainer = BsiEmeraldLightContainer,
    onPrimaryContainer = BsiEmeraldDarkContainer,
    secondary = BsiEmeraldBright,
    onSecondary = Color(0xFFFFFEFA),
    secondaryContainer = Color(0xFFE7F1EB),
    onSecondaryContainer = Color(0xFF213D33),
    tertiary = InbiGold,
    onTertiary = Color(0xFF2A1A00),
    tertiaryContainer = InbiGoldContainer,
    onTertiaryContainer = InbiGoldDeep,
    background = BsiSurfaceLight,
    onBackground = BsiTextPrimaryLight,
    surface = BsiSurfaceCardLight,
    onSurface = BsiTextPrimaryLight,
    surfaceVariant = BsiSurfaceVariantLight,
    onSurfaceVariant = BsiTextSecondaryLight,
    outline = BsiOutlineLight,
    error = BsiError,
    onError = Color(0xFFFFFEFA)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF8CC2AE),
    onPrimary = Color(0xFF102A21),
    primaryContainer = BsiEmeraldDeep,
    onPrimaryContainer = Color(0xFFE0ECE5),
    secondary = BsiEmeraldBright,
    onSecondary = Color(0xFF102820),
    secondaryContainer = Color(0xFF2B4B3F),
    onSecondaryContainer = Color(0xFFE7F1EB),
    tertiary = Color(0xFFE6B761),
    onTertiary = Color(0xFF332000),
    tertiaryContainer = Color(0xFF5D3D08),
    onTertiaryContainer = Color(0xFFF7EEDB),
    background = BsiSurfaceDark,
    onBackground = BsiTextPrimaryDark,
    surface = BsiSurfaceCardDark,
    onSurface = BsiTextPrimaryDark,
    surfaceVariant = BsiSurfaceVariantDark,
    onSurfaceVariant = BsiTextSecondaryDark,
    outline = BsiOutlineDark,
    error = Color(0xFFEC847E),
    onError = Color(0xFF450B0A)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MiniBankInbiTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
