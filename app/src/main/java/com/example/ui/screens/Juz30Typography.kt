package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayEmptyStar
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.MarigoldAmber

internal val AmiriFontFamily: FontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal)
)

internal fun amiriArabicStyle(
    fontSize: TextUnit = 26.sp,
    lineHeight: TextUnit = fontSize * 1.85f,
    color: Color = ClayCocoa,
    textAlign: TextAlign = TextAlign.Right
): TextStyle = TextStyle(
    fontFamily = AmiriFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = fontSize,
    lineHeight = lineHeight,
    color = color,
    textAlign = textAlign,
    textDirection = TextDirection.Rtl,
    localeList = LocaleList("ar")
)

private val ARABIC_INDIC_DIGITS = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')

internal fun toArabicIndicDigits(number: Int): String {
    val s = number.coerceAtLeast(0).toString()
    val sb = StringBuilder(s.length)
    for (ch in s) {
        if (ch in '0'..'9') sb.append(ARABIC_INDIC_DIGITS[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

internal fun ayahEndOrnament(ayahNumber: Int): String = "﴿${toArabicIndicDigits(ayahNumber)}﴾"

@Composable
internal fun Juz30StarRow(
    stars: Int,
    modifier: Modifier = Modifier,
    starSize: Dp = 20.dp,
    spacing: Dp = 2.dp,
    filledTint: Color = MarigoldAmber,
    emptyTint: Color = ClayEmptyStar
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..3) {
            val earned = i <= stars
            Icon(
                imageVector = if (earned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (earned) filledTint else emptyTint,
                modifier = Modifier.size(starSize)
            )
        }
    }
}

internal val Juz30GoldTint = ClaySunnyLip
