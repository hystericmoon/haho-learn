package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

object HahoTokens {
    val OutlineHairline = 1.dp
    val OutlineThin = 1.5.dp
    val OutlineStandard = 2.dp
    val OutlineThick = 2.5.dp

    val ShadowSmall = 2.dp
    val ShadowMedium = 3.dp
    val ShadowLarge = 4.dp

    val RadiusSmall = 14.dp
    val RadiusMedium = 20.dp
    val RadiusLarge = 26.dp
    val RadiusSheet = 30.dp
    val RadiusPill = 999.dp

    val StripeHeight = 4.dp
    val GridUnit = 8.dp
    val TouchTargetMin = 48.dp
}

private val HahoLightColorScheme = lightColorScheme(
    primary = BunkyTangerine,
    onPrimary = SurfaceWhite,
    primaryContainer = SunnyYellow,
    onPrimaryContainer = InkNavy,
    secondary = PeriwinkleBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = LavenderMist,
    onSecondaryContainer = InkNavy,
    tertiary = AquaPrimary,
    onTertiary = InkNavy,
    tertiaryContainer = AquaSeafoam,
    onTertiaryContainer = InkNavy,
    background = CanvasCream,
    onBackground = InkNavy,
    surface = SurfaceWhite,
    onSurface = InkNavy,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkMuted,
    outline = BorderWarm,
    outlineVariant = BorderCool,
    error = TerracottaCoral,
    onError = SurfaceWhite,
    errorContainer = BlushPeach,
    onErrorContainer = InkNavy
)

private val HahoShapes = Shapes(
    small = RoundedCornerShape(HahoTokens.RadiusSmall),
    medium = RoundedCornerShape(HahoTokens.RadiusMedium),
    large = RoundedCornerShape(HahoTokens.RadiusLarge),
    extraLarge = RoundedCornerShape(HahoTokens.RadiusSheet)
)

private val HahoSelectionColors = TextSelectionColors(
    handleColor = PeriwinkleBlue,
    backgroundColor = AquaSeafoam.copy(alpha = 0.45f)
)

@Composable
fun HahoLearnTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTextSelectionColors provides HahoSelectionColors) {
        MaterialTheme(
            colorScheme = HahoLightColorScheme,
            typography = HahoTypography,
            shapes = HahoShapes,
            content = content
        )
    }
}
