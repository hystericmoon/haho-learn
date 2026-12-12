package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Static Android 7.0+ safe Google Fonts (Sour Gummy for display/logo, Quicksand for UI/body)
val SourGummyFontFamily = FontFamily(
    Font(R.font.sour_gummy_semibold, FontWeight.Normal),
    Font(R.font.sour_gummy_semibold, FontWeight.Medium),
    Font(R.font.sour_gummy_semibold, FontWeight.SemiBold),
    Font(R.font.sour_gummy_bold, FontWeight.Bold),
    Font(R.font.sour_gummy_extrabold, FontWeight.ExtraBold),
    Font(R.font.sour_gummy_black, FontWeight.Black)
)

val QuicksandFontFamily = FontFamily(
    Font(R.font.quicksand_regular, FontWeight.Normal),
    Font(R.font.quicksand_medium, FontWeight.Medium),
    Font(R.font.quicksand_semibold, FontWeight.SemiBold),
    Font(R.font.quicksand_bold, FontWeight.Bold)
)

// Backward-compatible aliases so existing references seamlessly adopt the new fonts
val FredokaFontFamily = SourGummyFontFamily
val NunitoFontFamily = QuicksandFontFamily

// Optical size-specific tracking & leading (tight headings, airy body, tabular numbers for labels)
val HahoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = SourGummyFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.8).sp,
        color = InkNavy
    ),
    displayMedium = TextStyle(
        fontFamily = SourGummyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.5).sp,
        color = InkNavy
    ),
    headlineLarge = TextStyle(
        fontFamily = SourGummyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.4).sp,
        color = InkNavy
    ),
    headlineMedium = TextStyle(
        fontFamily = SourGummyFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.25).sp,
        color = InkNavy
    ),
    headlineSmall = TextStyle(
        fontFamily = SourGummyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.15).sp,
        color = InkNavy
    ),
    titleLarge = TextStyle(
        fontFamily = SourGummyFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        color = InkNavy
    ),
    titleMedium = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = InkNavy
    ),
    titleSmall = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        color = InkNavy
    ),
    bodyLarge = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 27.sp,
        color = InkNavy
    ),
    bodyMedium = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 23.sp,
        color = InkNavy
    ),
    bodySmall = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
        color = InkMuted
    ),
    labelLarge = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = "tnum",
        color = InkNavy
    ),
    labelMedium = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
        color = InkNavy
    ),
    labelSmall = TextStyle(
        fontFamily = QuicksandFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum",
        color = InkMuted
    )
)
