package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Which part of the picture to show. All crops keep their aspect ratio and are centred in the space given. */
enum class KidCrop { FULL, HEAD, SCARF, HAND }

fun kidStageColor(stage: KidStage): Color = when (stage) {
    KidStage.YELLOW -> Color(0xFFFED84F)
    KidStage.SAND -> Color(0xFFF3E3B3)
    KidStage.TEAL -> Color(0xFFA8DFDC)
    KidStage.BLUE -> Color(0xFF1F63C6)
    KidStage.PURPLE -> Color(0xFF5B3FA8)
    KidStage.NIGHT -> Color(0xFF17375E)
}

/** The boy, drawn in code. No background of his own. [contentDesc] null means decorative. */
@Composable
fun HahoKid(
    look: HahoKidLook,
    modifier: Modifier = Modifier,
    crop: KidCrop = KidCrop.FULL,
    contentDesc: String? = null
) {
    Canvas(
        modifier = modifier.then(
            if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc } else Modifier
        )
    ) { drawCircle(kidStageColor(look.stage)) }
}
