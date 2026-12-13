package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class KomoPose {
    IDLE,
    WAVING,
    CHEERING,
    THINKING,
    TRY_AGAIN
}

/**
 * 100% INANIMATE brand emblem ("Perahu Kertas Komo" or selected paper-craft buddy).
 * Strictly ZERO animals, ZERO humans, ZERO eyes, ZERO faces — compliant with Salafus Saleh guidelines.
 */
@Composable
fun KomoMascot(
    pose: KomoPose = KomoPose.IDLE,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    animate: Boolean = false,
    buddy: PaperBuddy = PaperBuddy.ORIGAMI_BOAT,
    contentDesc: String = buddy.label
) {
    PaperCraftBuddy(
        buddy = buddy,
        pose = pose,
        modifier = modifier,
        size = size,
        animate = animate,
        contentDesc = contentDesc
    )
}
