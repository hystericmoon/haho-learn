package com.example.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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

/** Whoever holds this may paint in the next frame. */
private val paintTurn = Mutex()

/**
 * The boy, put together from his pieces. No background of his own. [contentDesc] null means decorative.
 * [inTurn] is for pages with many of him: they are painted one per frame, so an old tablet stays quick.
 */
@Composable
fun HahoKid(
    look: HahoKidLook,
    modifier: Modifier = Modifier,
    crop: KidCrop = KidCrop.FULL,
    contentDesc: String? = null,
    inTurn: Boolean = false
) {
    val context = LocalContext.current
    // Until his turn comes he keeps his last look, so nothing blinks.
    var shown by remember { mutableStateOf(look.takeUnless { inTurn }) }
    if (inTurn) {
        LaunchedEffect(look) {
            if (shown != look) paintTurn.withLock { withFrameNanos { shown = look } }
        }
    } else {
        shown = look
    }
    val scene = remember(shown, crop) { shown?.let { kidScene(it, crop) } }
    Spacer(
        modifier = modifier
            .then(if (contentDesc != null) Modifier.semantics { contentDescription = contentDesc } else Modifier)
            .drawWithCache {
                val box = scene?.box ?: return@drawWithCache onDrawBehind { }
                val fit = minOf(size.width / box.width, size.height / box.height)
                if (!(fit > 0f)) return@drawWithCache onDrawBehind { }
                // Drawn once for this size; nothing is worked out again while he only moves.
                val picture = KidPieces.paint(context, scene.parts, box, fit).asImageBitmap()
                val corner = Offset((size.width - picture.width) / 2, (size.height - picture.height) / 2)
                onDrawBehind { drawImage(picture, corner) }
            }
    )
}

/** His pieces and the part of them to show. Units: feet at y = 0, up is negative, x centred. */
internal class KidScene(val parts: List<KidPart>, val box: Rect)

/** Every pose stands on the same spot. Only the sad pose needs a taller box, for its cloud. */
internal const val KID_FULL_WIDTH = 430f
internal fun kidFullBox(pose: KidPose) =
    Rect(-KID_FULL_WIDTH / 2, if (pose == KidPose.SAD) -536f else -442f, KID_FULL_WIDTH / 2, 14f)

internal fun kidScene(look: HahoKidLook, crop: KidCrop): KidScene = when (crop) {
    KidCrop.FULL -> KidScene(kidParts(look), kidFullBox(look.pose))
    // Close-ups stand still, so a tilted or covered head never spoils a picker tile.
    KidCrop.HEAD -> KidScene(kidParts(look.copy(pose = KidPose.REST)), Rect(-124f, -382f, 124f, -144f))
    KidCrop.SCARF -> KidScene(kidParts(look.copy(pose = KidPose.REST)), Rect(-100f, -262f, 100f, -62f))
    // Only the raised arm. The flag flies to the left, so its box sits further left.
    KidCrop.HAND -> {
        val left = if (look.item == KidItem.FLAG) -219f else -192f
        KidScene(kidRaisedArm(look), Rect(left, -322f, left + 110f, -164f))
    }
}
