package com.example.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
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

/** The active child's Haho, provided once at the top of the app. Default look where there is no child yet. */
val LocalHahoLook = compositionLocalOf { HahoKidLook() }

/**
 * Haho in the child's own clothes, doing what the moment asks for. Keep a word next to him: a pose
 * alone does not say how he feels.
 */
@Composable
fun HahoFriend(pose: KidPose, modifier: Modifier = Modifier, contentDesc: String? = null) {
    HahoKid(look = LocalHahoLook.current.copy(pose = pose), modifier = modifier, contentDesc = contentDesc)
}

/** The boy, drawn in code. No background of his own. [contentDesc] null means decorative. */
@Composable
fun HahoKid(
    look: HahoKidLook,
    modifier: Modifier = Modifier,
    crop: KidCrop = KidCrop.FULL,
    contentDesc: String? = null
) {
    val scene = remember(look, crop) { kidScene(look, crop) }
    Canvas(
        modifier = modifier.then(
            if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc } else Modifier
        )
    ) { drawKid(scene) }
}

/** A ready display list and the part of it to show. Units: feet at y = 0, up is negative, x centred. */
internal class KidScene(val ops: List<KidOp>, val box: Rect)

/** Every pose stands on the same spot. Only the sad pose needs a taller box, for its cloud. */
internal const val KID_FULL_WIDTH = 400f
internal fun kidFullBox(pose: KidPose) =
    Rect(-KID_FULL_WIDTH / 2, if (pose == KidPose.SAD) -536f else -442f, KID_FULL_WIDTH / 2, 12f)

internal fun kidScene(look: HahoKidLook, crop: KidCrop): KidScene = when (crop) {
    KidCrop.FULL -> KidScene(kidFigure(look), kidFullBox(look.pose))
    // Close-ups stand still, so a tilted or covered head never spoils a picker tile.
    KidCrop.HEAD -> KidScene(kidFigure(look.copy(pose = KidPose.REST)), Rect(-124f, -382f, 124f, -144f))
    KidCrop.SCARF -> KidScene(kidFigure(look.copy(pose = KidPose.REST)), Rect(-100f, -252f, 100f, -72f))
    // Only the raised arm. The flag flies to the right, so its box sits further right.
    KidCrop.HAND -> {
        val left = if (look.item == KidItem.FLAG) -167f else -192f
        KidScene(kidRaisedArm(look), Rect(left, -322f, left + 110f, -164f))
    }
}

internal fun DrawScope.drawKid(scene: KidScene) {
    val box = scene.box
    if (!(size.width > 0f && size.height > 0f)) return
    val fit = minOf(size.width / box.width, size.height / box.height)
    withTransform({
        translate(
            (size.width - box.width * fit) / 2 - box.left * fit,
            (size.height - box.height * fit) / 2 - box.top * fit
        )
        scale(fit, fit, Offset.Zero)
    }) {
        clipRect(box.left, box.top, box.right, box.bottom) { drawKidOps(scene.ops) }
    }
}

internal fun DrawScope.drawKidOps(ops: List<KidOp>) {
    for (i in ops.indices) {
        when (val op = ops[i]) {
            is KidOp.Fill -> drawPath(op.path, op.color)
            is KidOp.Line -> drawPath(op.path, op.color, style = op.stroke)
            is KidOp.Batik ->
                if (op.stroke == null) drawPath(op.path, KidBatikBrush)
                else drawPath(op.path, KidBatikBrush, style = op.stroke)
            is KidOp.Group -> withTransform({
                translate(op.dx, op.dy)
                rotate(op.degrees, op.pivot)
            }) { drawKidOps(op.ops) }
        }
    }
}
