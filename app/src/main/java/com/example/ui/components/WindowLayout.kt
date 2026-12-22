package com.example.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Coarse window classes shared by screens that adapt to the target tablet (Galaxy Tab S2,
 * about 1024x696dp landscape and 768x952dp portrait usable).
 *
 * - [TABLET_LANDSCAPE]: width >= 840dp, width >= height, height >= 560dp. Two panes, big tiles.
 * - [TABLET_PORTRAIT]: width >= 600dp and taller than wide. One centred column, big tiles.
 * - [COMPACT]: everything else (phones, 7" landscape, short wide windows).
 *
 * COMPACT windows that are at least [SPLIT_MIN_WIDTH] wide (landscape phone, 7" landscape) keep the
 * older side-by-side split: see [hahoUseSplit].
 */
enum class HahoLayout { COMPACT, TABLET_PORTRAIT, TABLET_LANDSCAPE }

private val TABLET_LANDSCAPE_MIN_WIDTH = 840.dp
private val TABLET_LANDSCAPE_MIN_HEIGHT = 560.dp
private val TABLET_PORTRAIT_MIN_WIDTH = 600.dp

/** Thresholds for a phone held horizontally (wide like a tablet, but short height). */
val PHONE_LANDSCAPE_MIN_WIDTH = 560.dp
val PHONE_LANDSCAPE_MAX_HEIGHT = 480.dp

/** Minimum width at which COMPACT screens use a two-column split. */
val SPLIT_MIN_WIDTH = 680.dp

fun hahoLayout(maxWidth: Dp, maxHeight: Dp): HahoLayout = when {
    maxWidth >= TABLET_LANDSCAPE_MIN_WIDTH && maxWidth >= maxHeight &&
        maxHeight >= TABLET_LANDSCAPE_MIN_HEIGHT -> HahoLayout.TABLET_LANDSCAPE
    maxWidth >= TABLET_PORTRAIT_MIN_WIDTH && maxHeight > maxWidth -> HahoLayout.TABLET_PORTRAIT
    else -> HahoLayout.COMPACT
}

/** True when the window is a phone in landscape orientation (wide, but too short for tablet heights). */
fun isPhoneLandscape(maxWidth: Dp, maxHeight: Dp): Boolean =
    maxWidth >= PHONE_LANDSCAPE_MIN_WIDTH &&
        maxWidth > maxHeight &&
        maxHeight < PHONE_LANDSCAPE_MAX_HEIGHT

/** True when the screen should show two side-by-side panes (tablet landscape, or wide COMPACT). */
fun hahoUseSplit(layout: HahoLayout, maxWidth: Dp): Boolean =
    layout == HahoLayout.TABLET_LANDSCAPE ||
        (layout == HahoLayout.COMPACT && maxWidth >= SPLIT_MIN_WIDTH)
