package com.example.games.engklek

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.min

/**
 * Deterministic pixel geometry for an Engklek chalk court:
 * - Portrait: Start at BOTTOM, Gunung half-circle at TOP.
 * - Landscape: Start at LEFT, Gunung half-circle at RIGHT.
 */
internal data class EngklekBoxGeometry(
    val boxNumber: Int, // 0 = Start, 1..8 = numbered box, 9 = Gunung top
    val stepIndex: Int,
    val rect: Rect,
    val touchRect: Rect
) {
    val center: Offset get() = rect.center
}

internal data class EngklekCourtLayout(
    val court: EngklekCourt,
    val isPortrait: Boolean,
    val canvasWidth: Float,
    val canvasHeight: Float,
    val courtRect: Rect,
    val boxes: Map<Int, EngklekBoxGeometry>,
    val startSpot: Offset,
    val gacoRestSpot: Offset,
    val gacoDrawPx: Float,
    val sandalDrawPx: Float,
    val houseDrawPx: Float,
    val maxPullPx: Float
) {
    fun box(num: Int): EngklekBoxGeometry = boxes.getValue(num)

    fun boxCenter(num: Int): Offset = boxes[num]?.center ?: startSpot

    /** Maps a normalized court point `(x in 0..1, y in 0..1)` to screen pixels. */
    fun toScreen(point: CourtPoint): Offset = if (isPortrait) {
        Offset(
            x = courtRect.left + point.x * courtRect.width,
            y = courtRect.bottom - point.y * courtRect.height
        )
    } else {
        Offset(
            x = courtRect.left + point.y * courtRect.width,
            y = courtRect.bottom - point.x * courtRect.height
        )
    }

    /** Converts a screen drag vector `(dxPx, dyPx)` into engine pull `(pullXDp, pullYDp)` in court space. */
    fun screenDragToPullDp(dxPx: Float, dyPx: Float, density: Float): Pair<Float, Float> {
        val dxDp = dxPx / density
        val dyDp = dyPx / density
        return if (isPortrait) {
            // Pulling DOWN on screen = negative forward pull in court space.
            dxDp to -dyDp
        } else {
            // Pulling LEFT on screen = negative forward pull in court space.
            -dyDp to dxDp
        }
    }

    /** Hit-tests which box/Gunung/Start contains [point], or null if outside the court. */
    fun hitTestBox(point: Offset): Int? {
        var bestBox: Int? = null
        var bestDistSq = Float.MAX_VALUE
        for ((num, geom) in boxes) {
            if (geom.touchRect.contains(point)) {
                val dx = point.x - geom.center.x
                val dy = point.y - geom.center.y
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestBox = num
                }
            }
        }
        return bestBox
    }

    companion object {
        fun compute(
            court: EngklekCourt,
            isPortrait: Boolean,
            canvasWidth: Float,
            canvasHeight: Float,
            density: Float
        ): EngklekCourtLayout {
            val minTouchPx = 72f * density
            val pad = 12f * density
            val startAreaPx = (if (isPortrait) 82f else 90f) * density

            val courtRect: Rect
            val startSpot: Offset
            val gacoRestSpot: Offset
            val maxPullPx: Float

            if (isPortrait) {
                val availW = (canvasWidth - pad * 2f).coerceAtLeast(180f)
                val availH = (canvasHeight - pad * 2f - startAreaPx).coerceAtLeast(280f)
                val courtW = min(availW, availH * 0.54f).coerceAtLeast(min(availW, 200f * density))
                val courtH = availH
                val left = (canvasWidth - courtW) * 0.5f
                val top = pad
                courtRect = Rect(left, top, left + courtW, top + courtH)
                startSpot = Offset(courtRect.center.x, courtRect.bottom + startAreaPx * 0.48f)
                gacoRestSpot = startSpot
                maxPullPx = (EngklekEngine.MAX_PULL_DP * density).coerceAtMost(
                    (canvasHeight * 0.34f).coerceAtLeast(60f * density)
                )
            } else {
                val availW = (canvasWidth - pad * 2f - startAreaPx).coerceAtLeast(320f)
                val availH = (canvasHeight - pad * 2f).coerceAtLeast(170f)
                val courtH = min(availH, availW * 0.48f).coerceAtLeast(min(availH, 190f * density))
                val courtW = availW
                val left = pad + startAreaPx
                val top = (canvasHeight - courtH) * 0.5f
                courtRect = Rect(left, top, left + courtW, top + courtH)
                startSpot = Offset(left - startAreaPx * 0.52f, courtRect.center.y)
                gacoRestSpot = startSpot
                maxPullPx = (EngklekEngine.MAX_PULL_DP * density).coerceAtMost(
                    (canvasWidth * 0.30f).coerceAtLeast(60f * density)
                )
            }

            val map = mutableMapOf<Int, EngklekBoxGeometry>()
            val gap = 3.5f * density

            // 1..8 numbered court boxes
            for (b in 1..8) {
                val nb = EngklekEngine.normalizedBoxBounds(court, b)
                val r = if (isPortrait) {
                    Rect(
                        left = courtRect.left + nb[0] * courtRect.width + gap,
                        top = courtRect.bottom - nb[3] * courtRect.height + gap,
                        right = courtRect.left + nb[2] * courtRect.width - gap,
                        bottom = courtRect.bottom - nb[1] * courtRect.height - gap
                    )
                } else {
                    Rect(
                        left = courtRect.left + nb[1] * courtRect.width + gap,
                        top = courtRect.bottom - nb[2] * courtRect.height + gap,
                        right = courtRect.left + nb[3] * courtRect.width - gap,
                        bottom = courtRect.bottom - nb[0] * courtRect.height - gap
                    )
                }
                val touchW = maxOf(r.width, minTouchPx)
                val touchH = maxOf(r.height, minTouchPx)
                val touch = Rect(
                    r.center.x - touchW * 0.5f,
                    r.center.y - touchH * 0.5f,
                    r.center.x + touchW * 0.5f,
                    r.center.y + touchH * 0.5f
                )
                map[b] = EngklekBoxGeometry(
                    boxNumber = b,
                    stepIndex = court.stepIndexOf(b),
                    rect = r,
                    touchRect = touch
                )
            }

            // 9 = Gunung half-circle at the top (portrait) / right (landscape)
            val topRect = if (isPortrait) {
                Rect(
                    left = courtRect.left + courtRect.width * 0.08f,
                    top = courtRect.top + gap,
                    right = courtRect.right - courtRect.width * 0.08f,
                    bottom = courtRect.bottom - 0.84f * courtRect.height - gap
                )
            } else {
                Rect(
                    left = courtRect.left + 0.84f * courtRect.width + gap,
                    top = courtRect.top + courtRect.height * 0.08f,
                    right = courtRect.right - gap,
                    bottom = courtRect.bottom - courtRect.height * 0.08f
                )
            }
            map[EngklekCourt.BOX_TOP] = EngklekBoxGeometry(
                boxNumber = EngklekCourt.BOX_TOP,
                stepIndex = EngklekEngine.STEP_TOP,
                rect = topRect,
                touchRect = topRect.inflate(8f * density)
            )

            // 0 = Start return area off-court
            val startSize = maxOf(minTouchPx, 80f * density)
            val startRect = Rect(
                startSpot.x - startSize * 0.5f,
                startSpot.y - startSize * 0.5f,
                startSpot.x + startSize * 0.5f,
                startSpot.y + startSize * 0.5f
            )
            map[EngklekCourt.BOX_START] = EngklekBoxGeometry(
                boxNumber = EngklekCourt.BOX_START,
                stepIndex = EngklekEngine.STEP_START,
                rect = startRect,
                touchRect = startRect.inflate(10f * density)
            )

            val sampleBox = map.getValue(1).rect
            val minBoxDim = min(sampleBox.width, sampleBox.height)
            val gacoDrawPx = (minBoxDim * 0.44f).coerceIn(22f * density, 44f * density)
            val sandalDrawPx = (minBoxDim * 0.56f).coerceIn(28f * density, 54f * density)
            val houseDrawPx = (minBoxDim * 0.46f).coerceIn(24f * density, 46f * density)

            return EngklekCourtLayout(
                court = court,
                isPortrait = isPortrait,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                courtRect = courtRect,
                boxes = map,
                startSpot = startSpot,
                gacoRestSpot = gacoRestSpot,
                gacoDrawPx = gacoDrawPx,
                sandalDrawPx = sandalDrawPx,
                houseDrawPx = houseDrawPx,
                maxPullPx = maxPullPx
            )
        }
    }
}
