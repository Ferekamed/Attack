package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SaseDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = SlateVoid,
    primaryContainer = CyanDeep.copy(alpha = 0.35f),
    onPrimaryContainer = CyanBright,
    secondary = AmberWorkshop,
    onSecondary = SlateVoid,
    secondaryContainer = AmberDeep.copy(alpha = 0.35f),
    onSecondaryContainer = AmberBright,
    tertiary = EmeraldSuccess,
    onTertiary = SlateVoid,
    background = SlateVoid,
    onBackground = TextPrimaryDark,
    surface = SlateSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = SlateCard,
    onSurfaceVariant = TextSecondaryDark,
    outline = SlateBorder,
    outlineVariant = SlateBorder.copy(alpha = 0.55f),
    error = RoseAlert,
    onError = Color.White
)

private val SaseLightColorScheme = lightColorScheme(
    primary = CyanDeep,
    onPrimary = Color.White,
    primaryContainer = CyanElectric.copy(alpha = 0.16f),
    onPrimaryContainer = CyanDeep,
    secondary = AmberDeep,
    onSecondary = Color.White,
    secondaryContainer = AmberWorkshop.copy(alpha = 0.18f),
    onSecondaryContainer = AmberDeep,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightCard,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.7f),
    error = RoseAlert,
    onError = Color.White
)

val SaseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SaseTrTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SaseDarkColorScheme else SaseLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SaseTypography,
        shapes = SaseShapes,
        content = content
    )
}
