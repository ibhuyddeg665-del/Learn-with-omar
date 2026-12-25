package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val SaboortyLightColors = lightColorScheme(
    primary = DeepTeal,
    onPrimary = Color.White,
    primaryContainer = SeafoamMint,
    onPrimaryContainer = DeepTealDark,
    secondary = ChalkAmber,
    onSecondary = Color.White,
    secondaryContainer = ChalkAmberLight,
    onSecondaryContainer = ChalkAmberDark,
    tertiary = GlacialCyan,
    onTertiary = Color.White,
    tertiaryContainer = GlacialIceLight,
    onTertiaryContainer = DeepTealDark,
    background = WarmMist,
    onBackground = InkDark,
    surface = CardSurface,
    onSurface = InkDark,
    surfaceVariant = Color(0xFFE7F0F2),
    onSurfaceVariant = InkMuted,
    outline = SoftBorder,
    error = ErrorCoral,
    onError = Color.White,
    errorContainer = ErrorCoralBg,
    onErrorContainer = ErrorCoral,
)

private val SaboortyDarkColors = darkColorScheme(
    primary = SeafoamBright,
    onPrimary = DeepTealDark,
    primaryContainer = Color(0xFF164A5B),
    onPrimaryContainer = SeafoamMint,
    secondary = Color(0xFFF4A261),
    onSecondary = Color(0xFF2B1800),
    secondaryContainer = Color(0xFF4A2F09),
    onSecondaryContainer = ChalkAmberLight,
    tertiary = GlacialIceDeep,
    onTertiary = DeepTealDark,
    tertiaryContainer = Color(0xFF103F52),
    onTertiaryContainer = GlacialIce,
    background = NightBg,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = Color(0xFF294A57),
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF3E0A0A),
    errorContainer = Color(0xFF4C1C1C),
    onErrorContainer = Color(0xFFFFDAD6),
)

val SaboortyShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SaboortyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) SaboortyDarkColors else SaboortyLightColors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = SaboortyShapes,
            content = content,
        )
    }
}
