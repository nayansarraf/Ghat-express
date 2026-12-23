package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GhatDarkColorScheme = darkColorScheme(
    primary = GoldenMarigold,
    onPrimary = SandstoneDusk,
    primaryContainer = GoldenMarigoldDim,
    onPrimaryContainer = ParchmentCream,
    secondary = TerracottaSandstone,
    onSecondary = ParchmentCream,
    secondaryContainer = TerracottaDark,
    onSecondaryContainer = ParchmentCream,
    tertiary = MonsoonTeal,
    onTertiary = ParchmentCream,
    tertiaryContainer = MonsoonTealDeep,
    onTertiaryContainer = ParchmentCream,
    background = MonsoonSlateDeep,
    onBackground = ParchmentCream,
    surface = SmokedTeak,
    onSurface = ParchmentCream,
    surfaceVariant = SmokedTeakHigh,
    onSurfaceVariant = SandstoneMist,
    outline = TarnishedBrass,
    outlineVariant = TarnishedBrassDim,
    error = HazardRed,
    onError = ParchmentCream
)

val GhatShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun GhatExpressTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GhatDarkColorScheme,
        typography = GhatTypography,
        shapes = GhatShapes,
        content = content
    )
}
