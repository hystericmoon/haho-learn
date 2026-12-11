package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** Arabic script detection and run splitting (pure Kotlin, unit-testable). */
object ArabicScript {
    /** Arabic text is drawn this much larger than the surrounding body text so harakat stay clear. */
    const val SIZE_SCALE = 1.4f

    /** Line height as a multiple of the (scaled) Arabic font size, so harakat are never clipped. */
    const val LINE_HEIGHT_FACTOR = 1.7f

    data class Run(val text: String, val arabic: Boolean)

    fun isArabicCodePoint(cp: Int): Boolean =
        cp in 0x0600..0x06FF || cp in 0x0750..0x077F || cp in 0x08A0..0x08FF ||
            cp in 0xFB50..0xFDFF || cp in 0xFE70..0xFEFF

    fun containsArabic(text: String): Boolean {
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            if (isArabicCodePoint(cp)) return true
            i += Character.charCount(cp)
        }
        return false
    }

    /** True when the Arabic letters outnumber the Latin letters (the string reads right-to-left). */
    fun isMostlyArabic(text: String): Boolean {
        var arabic = 0
        var latin = 0
        var i = 0
        while (i < text.length) {
            val cp = text.codePointAt(i)
            when {
                isArabicCodePoint(cp) -> arabic++
                Character.isLetter(cp) -> latin++
            }
            i += Character.charCount(cp)
        }
        return arabic > 0 && arabic >= latin
    }

    private fun isNeutral(c: Char) = c.isWhitespace() || (!c.isLetterOrDigit() && !isArabicCodePoint(c.code))

    /**
     * Splits [text] into Arabic and non-Arabic runs. Spaces/punctuation between two Arabic words
     * stay inside the Arabic run; other neutrals follow the run before them.
     */
    fun splitRuns(text: String): List<Run> {
        if (text.isEmpty()) return emptyList()
        val n = text.length
        val arabic = BooleanArray(n) { isArabicCodePoint(text[it].code) }
        var i = 0
        while (i < n) {
            if (!arabic[i] && isNeutral(text[i])) {
                var j = i
                while (j < n && !arabic[j] && isNeutral(text[j])) j++
                val prevArabic = i > 0 && arabic[i - 1]
                val nextArabic = j < n && arabic[j]
                if (prevArabic && nextArabic) for (k in i until j) arabic[k] = true
                i = j
            } else {
                i++
            }
        }
        val runs = mutableListOf<Run>()
        var start = 0
        for (k in 1..n) {
            if (k == n || arabic[k] != arabic[start]) {
                runs += Run(text.substring(start, k), arabic[start])
                start = k
            }
        }
        return runs
    }
}

/**
 * Text that handles Indonesian, Arabic and mixed strings: paragraph direction follows the first
 * strong character (RTL for Arabic), Arabic runs are drawn at 1.4x size with generous line height.
 * Strings without Arabic render exactly like a plain [Text].
 */
@Composable
fun ScriptText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    if (!ArabicScript.containsArabic(text)) {
        Text(
            text = text, modifier = modifier, style = style, color = color,
            textAlign = textAlign ?: TextAlign.Unspecified, maxLines = maxLines, overflow = overflow
        )
        return
    }
    val base: TextUnit = if (style.fontSize == TextUnit.Unspecified) 16.sp else style.fontSize
    val arabicSize = base * ArabicScript.SIZE_SCALE
    val annotated = remember(text, arabicSize) {
        buildAnnotatedString {
            for (run in ArabicScript.splitRuns(text)) {
                if (run.arabic) withStyle(SpanStyle(fontSize = arabicSize)) { append(run.text) } else append(run.text)
            }
        }
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style.copy(
            textDirection = TextDirection.Content,
            lineHeight = arabicSize * ArabicScript.LINE_HEIGHT_FACTOR
        ),
        color = color,
        textAlign = textAlign ?: TextAlign.Start,
        maxLines = maxLines,
        overflow = overflow
    )
}

/** True when no Arabic voice is available: screens then show the Latin text under the Arabic. */
val LocalArabicVoiceMissing = androidx.compose.runtime.compositionLocalOf { false }

/** Latin transliteration line, shown only when no Arabic voice exists on this tablet. */
@Composable
fun LatinFallbackLine(latin: String?, modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    if (latin.isNullOrBlank() || !LocalArabicVoiceMissing.current) return
    Text(
        text = latin,
        modifier = modifier,
        style = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(
            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
        ),
        color = color
    )
}
