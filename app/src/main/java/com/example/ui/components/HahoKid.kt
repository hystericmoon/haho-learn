package com.example.ui.components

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

/** One box size for every pose, so he never changes size. Tall enough for the sad pose's cloud. */
internal const val KID_FULL_WIDTH = 400f
internal const val KID_FULL_HEIGHT = 540f

/** Top and bottom of each pose with its signs: the full box is centred on this. */
private fun poseSpan(pose: KidPose): Pair<Float, Float> = when (pose) {
    KidPose.RAISE, KidPose.REST -> -368f to 0f
    KidPose.PROUD -> -388f to 0f
    KidPose.MARCH -> -370f to 0f
    KidPose.HAPPY -> -412f to 1f
    KidPose.WOW -> -434f to 0f
    KidPose.THINK -> -423f to 0f
    KidPose.SAD -> -528f to 2f
    KidPose.ANGRY -> -355f to 0f
}

internal fun kidScene(look: HahoKidLook, crop: KidCrop): KidScene = when (crop) {
    KidCrop.FULL -> {
        val (top, bottom) = poseSpan(look.pose)
        val y = (top + bottom - KID_FULL_HEIGHT) / 2
        KidScene(kidFigure(look), Rect(-KID_FULL_WIDTH / 2, y, KID_FULL_WIDTH / 2, y + KID_FULL_HEIGHT))
    }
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

private fun DrawScope.drawKidOps(ops: List<KidOp>) {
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
