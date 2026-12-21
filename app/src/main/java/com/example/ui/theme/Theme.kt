package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val VetLinkColorScheme = lightColorScheme(
    primary = VetTeal,
    onPrimary = VetSurface,
    primaryContainer = VetMintSoft,
    onPrimaryContainer = VetNavy,
    secondary = VetNavy,
    onSecondary = VetSurface,
    secondaryContainer = VetBlueTint,
    onSecondaryContainer = VetNavy,
    tertiary = VetPeachAccent,
    onTertiary = VetSurface,
    background = VetCanvas,
    onBackground = VetTextPrimary,
    surface = VetSurface,
    onSurface = VetTextPrimary,
    surfaceVariant = VetMintSoft,
    onSurfaceVariant = VetTextSecondary,
    outline = VetCardBorder,
    outlineVariant = VetDivider,
    error = VetError,
    onError = VetSurface,
    errorContainer = VetErrorBg,
)

private val VetLinkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun VetLinkTheme(
    layoutDirection: LayoutDirection = LayoutDirection.Rtl,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = VetLinkColorScheme,
            typography = VetLinkTypography,
            shapes = VetLinkShapes,
            content = content,
        )
    }
}
