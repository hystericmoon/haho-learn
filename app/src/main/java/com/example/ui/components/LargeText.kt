package com.example.ui.components

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.isSpecified

/*
 * What the app does when the device's text is set larger than normal. At the normal size every
 * helper here draws exactly what a plain Text or Row would.
 */

/** How far a label may grow in a narrow fixed slot, such as a tab in a bar. */
const val LABEL_SCALE_CAP = 1.3f

@Composable
fun isLargeText(): Boolean = LocalDensity.current.fontScale > 1f

/** True when large text no longer fits side by side; [needed] is the width needed at normal size. */
@Composable
fun isTooTightForText(width: Dp, needed: Dp): Boolean =
    isLargeText() && width < needed * LocalDensity.current.fontScale

/**
 * [isTooTightForText] judged by the screen's width, for places that may be measured by their parent
 * before they are laid out, where BoxWithConstraints cannot be used.
 */
@Composable
fun isScreenTooTightForText(needed: Dp): Boolean =
    isTooTightForText(LocalConfiguration.current.screenWidthDp.dp, needed)

/**
 * True when large text leaves a screen too short to keep its drawing area fixed between the rows
 * around it: such a screen scrolls instead. [needed] is the height needed at normal size.
 */
@Composable
fun isScreenTooShortForText(needed: Dp): Boolean =
    isTooTightForText(LocalConfiguration.current.screenHeightDp.dp, needed)

@Composable
fun CappedFontScale(max: Float = LABEL_SCALE_CAP, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= max) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, max), content = content)
    }
}

/**
 * A label that never cuts a word in half: when it does not fit (a long word in a narrow slot, or
 * more than [maxLines]), the type shrinks a step at a time until it does.
 */
@Composable
fun WholeWordText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = TextAlign.Center
) {
    var factor by remember(text, style, maxLines, LocalDensity.current.fontScale) { mutableFloatStateOf(1f) }
    val fitted = if (factor == 1f) {
        style
    } else {
        style.copy(
            fontSize = style.fontSize * factor,
            lineHeight = if (style.lineHeight.isSpecified) style.lineHeight * factor else style.lineHeight
        )
    }
    Text(
        text = text,
        style = fitted,
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        modifier = modifier,
        onTextLayout = { if (factor > MIN_SHRINK && it.cutsAWord()) factor *= SHRINK_STEP }
    )
}

private const val SHRINK_STEP = 0.93f
private const val MIN_SHRINK = 0.5f

private fun TextLayoutResult.cutsAWord(): Boolean {
    val text = layoutInput.text.text
    if (lineCount == 0) return false
    if (getLineEnd(lineCount - 1) < text.length) return true
    return (0 until lineCount - 1).any { line ->
        val end = getLineEnd(line)
        end in 1 until text.length &&
            !text[end - 1].isWhitespace() && !text[end].isWhitespace() && text[end - 1] !in "-/"
    }
}

/**
 * A text with a line limit at normal size. With large text the limit is lifted, so it wraps and its
 * container grows instead of showing "..." or half a word.
 */
@Composable
fun FitText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    textAlign: TextAlign? = null,
    overflow: TextOverflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis
) {
    if (isLargeText()) {
        WholeWordText(text = text, style = style, color = color, modifier = modifier, textAlign = textAlign)
    } else {
        Text(
            text = text,
            style = style,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = overflow,
            modifier = modifier
        )
    }
}

/**
 * Two items side by side, or stacked when large text no longer fits in a row. Each slot must apply
 * the [Modifier] it is given: an equal share of the row, or the full width when stacked.
 */
@Composable
fun RowOrStack(
    needed: Dp,
    spacing: Dp,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    verticalAlignment: Alignment.Vertical = Alignment.Top
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        if (isTooTightForText(maxWidth, needed)) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = verticalAlignment
            ) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        }
    }
}

/**
 * A screen's title with its small count at the far end. With large text the count goes under the
 * title when the two no longer fit on one line, instead of being squeezed letter by letter.
 */
@Composable
fun TitleWithCount(title: @Composable () -> Unit, count: @Composable () -> Unit) {
    val row: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            title()
            count()
        }
    }
    if (!isLargeText()) {
        row()
    } else {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (isTooTightForText(maxWidth, TITLE_AND_COUNT_WIDTH)) {
                Column {
                    title()
                    count()
                }
            } else {
                row()
            }
        }
    }
}

private val TITLE_AND_COUNT_WIDTH = 340.dp

/** An icon beside its label; with large text the icon goes on top so the word gets the width. */
@Composable
fun IconAndLabel(
    spacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (isLargeText()) {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) { content() }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally)
        ) { content() }
    }
}
