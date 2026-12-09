package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

object HahoTokens {
    val OutlineThin = 2.dp
    val OutlineStandard = 3.dp
    val OutlineThick = 3.5.dp

    val ShadowSmall = 3.dp
    val ShadowMedium = 5.dp
    val ShadowLarge = 6.dp

    val RadiusSmall = 12.dp
    val RadiusMedium = 18.dp
    val RadiusLarge = 24.dp
    val RadiusSheet = 28.dp
    val RadiusPill = 999.dp

    val GridUnit = 8.dp
    val TouchTargetMin = 48.dp
}

private val HahoLightColorScheme = lightColorScheme(
    primary = KomoGreen,
    onPrimary = SurfaceWhite,
    primaryContainer = PastelMint,
    onPrimaryContainer = InkPurple,
    secondary = KomoOrange,
    onSecondary = SurfaceWhite,
    secondaryContainer = PastelPeach,
    onSecondaryContainer = InkPurple,
    tertiary = SunYellow,
    onTertiary = InkPurple,
    tertiaryContainer = PastelButter,
    onTertiaryContainer = InkPurple,
    background = CanvasCream,
    onBackground = InkPurple,
    surface = SurfaceWhite,
    onSurface = InkPurple,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = InkPurpleMuted,
    outline = InkPurple,
    outlineVariant = PaperDot,
    error = KomoOrange,
    onError = SurfaceWhite,
    errorContainer = FeedbackRetryBg,
    onErrorContainer = InkPurple
)

private val HahoShapes = Shapes(
    small = RoundedCornerShape(HahoTokens.RadiusSmall),
    medium = RoundedCornerShape(HahoTokens.RadiusMedium),
    large = RoundedCornerShape(HahoTokens.RadiusLarge),
    extraLarge = RoundedCornerShape(HahoTokens.RadiusSheet)
)

@Composable
fun HahoLearnTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HahoLightColorScheme,
        typography = HahoTypography,
        shapes = HahoShapes,
        content = content
    )
}
