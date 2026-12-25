package com.example.games.congklak

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Deterministic pixel geometry for the carved Congklak boat board, every small hole,
 * both end stores, every count pill, and every deterministic seed slot.
 *
 * Orientation rule:
 * - Landscape: Player 1 (child) row is at the BOTTOM, Player 1 store is on the LEFT.
 *   Seeds move left along bottom (`0..N-1`), into left store (`N`), right along top (`N+1..2N`).
 * - Portrait: entire board rotates 90° counter-clockwise! Player 1 row is the RIGHT column
 *   (moving DOWN, `0..N-1`), Player 1 store is at the BOTTOM (`N`), Player 2 row is the
 *   LEFT column (moving UP, `N+1..2N`), Player 2 store is at the TOP (`2N+1`).
 */
internal data class CongklakPitGeometry(
    val pitIndex: Int,
    val isStore: Boolean,
    val owner: CongklakPlayer,
    /** 1-based hole number along this player's row (for TalkBack), or 0 for stores. */
    val holeNumberOneBased: Int,
    val center: Offset,
    val radiusX: Float,
    val radiusY: Float,
    val touchRect: Rect,
    val countPillCenter: Offset
)

internal data class CongklakBoardLayout(
    val boardSize: CongklakBoardSize,
    val isPortrait: Boolean,
    val canvasWidth: Float,
    val canvasHeight: Float,
    val boardRect: Rect,
    val boardLipPx: Float,
    val pits: List<CongklakPitGeometry>,
    val seedDrawPx: Float,
    val pillWidthPx: Float,
    val pillHeightPx: Float
) {
    fun pit(index: Int): CongklakPitGeometry = pits[index]

    /** Finds the small hole containing [point] using generous touch rects (>= 56dp). */
    fun hitTestHole(point: Offset): Int? {
        var bestIdx: Int? = null
        var bestDistSq = Float.MAX_VALUE
        for (p in pits) {
            if (p.isStore) continue
            if (p.touchRect.contains(point)) {
                val dx = point.x - p.center.x
                val dy = point.y - p.center.y
                val dSq = dx * dx + dy * dy
                if (dSq < bestDistSq) {
                    bestDistSq = dSq
                    bestIdx = p.pitIndex
                }
            }
        }
        return bestIdx
    }

    /**
     * Deterministic seed position inside [pitIndex] for visual seed slot [slotIndex].
     * Guarantees seeds never jump around when the board redraws!
     */
    fun seedCenterFor(pitIndex: Int, slotIndex: Int): Offset {
        val pit = pits[pitIndex]
        val hash = mixHash(pitIndex * 131 + slotIndex * 37 + 17)
        val jitterAngle = ((hash and 0xFF) / 255f) * (2f * PI.toFloat())
        val jitterMag = (((hash ushr 8) and 0xFF) / 255f) * 0.08f

        val maxRx = (pit.radiusX - seedDrawPx * 0.44f).coerceAtLeast(4f)
        val maxRy = (pit.radiusY - seedDrawPx * 0.44f).coerceAtLeast(4f)

        if (slotIndex == 0) {
            return Offset(
                pit.center.x + cos(jitterAngle) * maxRx * 0.14f,
                pit.center.y + sin(jitterAngle) * maxRy * 0.14f
            )
        }

        val cap = if (pit.isStore) MAX_DRAWN_STORE_SEEDS else MAX_DRAWN_HOLE_SEEDS
        val normIdx = slotIndex.coerceAtMost(cap - 1)
        val goldenAngle = 2.3999632f // ~137.5° golden spiral for natural organic packing
        val baseAngle = normIdx * goldenAngle + ((pitIndex * 0.91f) % (2f * PI.toFloat()))
        val normRadius = sqrt((normIdx + 0.35f) / cap.toFloat()).coerceIn(0.18f, 0.94f)

        val ox = cos(baseAngle) * maxRx * normRadius + cos(jitterAngle) * maxRx * jitterMag
        val oy = sin(baseAngle) * maxRy * normRadius + sin(jitterAngle) * maxRy * jitterMag

        return Offset(
            x = (pit.center.x + ox).coerceIn(pit.center.x - maxRx, pit.center.x + maxRx),
            y = (pit.center.y + oy).coerceIn(pit.center.y - maxRy, pit.center.y + maxRy)
        )
    }

    /** Deterministic rotation variant in `0..3` for (pitIndex, slotIndex). */
    fun seedRotationBucket(pitIndex: Int, slotIndex: Int): Int {
        val h = mixHash(pitIndex * 53 + slotIndex * 19 + 7)
        return (h and 3)
    }

    companion object {
        const val MAX_DRAWN_HOLE_SEEDS = 14
        const val MAX_DRAWN_STORE_SEEDS = 24

        private fun mixHash(x: Int): Int {
            var v = x
            v = (v xor (v ushr 16)) * 0x45d9f3b
            v = (v xor (v ushr 16)) * 0x45d9f3b
            return v xor (v ushr 16)
        }

        fun compute(
            boardSize: CongklakBoardSize,
            isPortrait: Boolean,
            canvasWidth: Float,
            canvasHeight: Float,
            density: Float
        ): CongklakBoardLayout {
            val n = boardSize.holesPerSide
            val lipPx = 10f * density
            val minTouchPx = 56f * density
            val pillW = (if (isPortrait) 34f else 36f) * density
            val pillH = 24f * density
            val pillGap = (if (isPortrait) 4f else 5f) * density

            return if (!isPortrait) {
                computeLandscape(
                    boardSize = boardSize,
                    n = n,
                    canvasW = canvasWidth,
                    canvasH = canvasHeight,
                    density = density,
                    lipPx = lipPx,
                    minTouchPx = minTouchPx,
                    pillW = pillW,
                    pillH = pillH,
                    pillGap = pillGap
                )
            } else {
                computePortrait(
                    boardSize = boardSize,
                    n = n,
                    canvasW = canvasWidth,
                    canvasH = canvasHeight,
                    density = density,
                    lipPx = lipPx,
                    minTouchPx = minTouchPx,
                    pillW = pillW,
                    pillH = pillH,
                    pillGap = pillGap
                )
            }
        }

        private fun computeLandscape(
            boardSize: CongklakBoardSize,
            n: Int,
            canvasW: Float,
            canvasH: Float,
            density: Float,
            lipPx: Float,
            minTouchPx: Float,
            pillW: Float,
            pillH: Float,
            pillGap: Float
        ): CongklakBoardLayout {
            // Reserve space above & below the board for hole count pills so they never clip.
            val topReserve = pillH + pillGap + 2f * density
            val bottomReserve = pillH + pillGap + lipPx + 6f * density
            val sidePad = 6f * density

            val maxBoardW = (canvasW - sidePad * 2f).coerceAtLeast(180f)
            val maxBoardH = (canvasH - topReserve - bottomReserve).coerceAtLeast(110f)

            // Target elegant Congklak boat aspect ratio (~2.75 for 5-hole, ~3.35 for 7-hole)
            val idealAspect = if (n == 5) 2.65f else 3.35f
            var boardW = maxBoardW
            var boardH = (boardW / idealAspect).coerceAtMost(maxBoardH)
            // Keep board generously tall on wide tablets while staying within maxBoardW
            val minComfortableH = (maxBoardH * 0.86f).coerceAtMost(290f * density)
            if (boardH < minComfortableH && maxBoardH > boardH) {
                boardH = minComfortableH.coerceAtMost(maxBoardH)
            }
            // Limit extreme stretch on ultra-wide screens
            val maxReasonableW = boardH * (if (n == 5) 3.35f else 4.10f)
            if (boardW > maxReasonableW) {
                boardW = maxReasonableW
            }

            val left = (canvasW - boardW) * 0.5f
            val totalVisualH = boardH + lipPx
            val top = (topReserve + (canvasH - topReserve - bottomReserve - boardH) * 0.5f)
                .coerceAtLeast(topReserve)
            val boardRect = Rect(left, top, left + boardW, top + boardH)

            // Horizontal proportions inside the boat:
            // [endTip] [LeftStore] [gap] [hole_0 .. hole_{n-1}] [gap] [RightStore] [endTip]
            val endTip = (boardW * 0.026f).coerceIn(8f * density, 22f * density)
            val storeW = (boardW * (if (n == 5) 0.135f else 0.115f)).coerceAtLeast(42f * density)
            val innerLeft = boardRect.left + endTip + storeW + 8f * density
            val innerRight = boardRect.right - endTip - storeW - 8f * density
            val holesSpanW = (innerRight - innerLeft).coerceAtLeast(n * 30f)
            val colStep = holesSpanW / n.toFloat()

            val vertMargin = (boardH * 0.11f).coerceIn(10f * density, 26f * density)
            val midGap = (boardH * 0.08f).coerceIn(6f * density, 18f * density)
            val rowH = ((boardH - vertMargin * 2f - midGap) * 0.5f).coerceAtLeast(24f)
            val holeRadius = (min(colStep * 0.43f, rowH * 0.47f)).coerceAtLeast(14f * density)

            val topRowY = boardRect.top + vertMargin + rowH * 0.5f
            val bottomRowY = boardRect.bottom - vertMargin - rowH * 0.5f

            val storeRx = (storeW * 0.43f).coerceAtLeast(holeRadius * 0.95f)
            val storeRy = (boardH * 0.36f).coerceAtLeast(holeRadius * 1.15f)
            val leftStoreCenter = Offset(boardRect.left + endTip + storeW * 0.5f, boardRect.center.y)
            val rightStoreCenter = Offset(boardRect.right - endTip - storeW * 0.5f, boardRect.center.y)

            val touchW = maxOf(colStep, minTouchPx)
            val touchH = maxOf(rowH + vertMargin, minTouchPx)

            val pits = ArrayList<CongklakPitGeometry>(boardSize.totalPits)
            for (idx in 0 until boardSize.totalPits) {
                when {
                    idx in 0 until n -> {
                        // Player 1 bottom row, moving RIGHT -> LEFT (0 is rightmost, n-1 is leftmost)
                        val colFromLeft = (n - 1) - idx
                        val cx = innerLeft + (colFromLeft + 0.5f) * colStep
                        val center = Offset(cx, bottomRowY)
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = false,
                                owner = CongklakPlayer.PLAYER_1,
                                holeNumberOneBased = idx + 1,
                                center = center,
                                radiusX = holeRadius,
                                radiusY = holeRadius,
                                touchRect = Rect(
                                    center.x - touchW * 0.5f,
                                    center.y - touchH * 0.5f,
                                    center.x + touchW * 0.5f,
                                    center.y + touchH * 0.5f
                                ),
                                countPillCenter = Offset(
                                    cx,
                                    (boardRect.bottom + lipPx + pillGap + pillH * 0.5f)
                                        .coerceAtMost(canvasH - pillH * 0.5f - 2f)
                                )
                            )
                        )
                    }
                    idx == boardSize.player1StoreIndex -> {
                        // Player 1 left store
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = true,
                                owner = CongklakPlayer.PLAYER_1,
                                holeNumberOneBased = 0,
                                center = leftStoreCenter,
                                radiusX = storeRx,
                                radiusY = storeRy,
                                touchRect = Rect(
                                    leftStoreCenter.x - storeRx,
                                    leftStoreCenter.y - storeRy,
                                    leftStoreCenter.x + storeRx,
                                    leftStoreCenter.y + storeRy
                                ),
                                countPillCenter = Offset(
                                    leftStoreCenter.x,
                                    (boardRect.bottom + lipPx + pillGap + pillH * 0.5f)
                                        .coerceAtMost(canvasH - pillH * 0.5f - 2f)
                                )
                            )
                        )
                    }
                    idx in (n + 1)..(2 * n) -> {
                        // Player 2 top row, moving LEFT -> RIGHT (n+1 is leftmost, 2n is rightmost)
                        val colFromLeft = idx - (n + 1)
                        val cx = innerLeft + (colFromLeft + 0.5f) * colStep
                        val center = Offset(cx, topRowY)
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = false,
                                owner = CongklakPlayer.PLAYER_2,
                                holeNumberOneBased = colFromLeft + 1,
                                center = center,
                                radiusX = holeRadius,
                                radiusY = holeRadius,
                                touchRect = Rect(
                                    center.x - touchW * 0.5f,
                                    center.y - touchH * 0.5f,
                                    center.x + touchW * 0.5f,
                                    center.y + touchH * 0.5f
                                ),
                                countPillCenter = Offset(
                                    cx,
                                    (boardRect.top - pillGap - pillH * 0.5f)
                                        .coerceAtLeast(pillH * 0.5f + 2f)
                                )
                            )
                        )
                    }
                    else -> {
                        // Player 2 right store
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = true,
                                owner = CongklakPlayer.PLAYER_2,
                                holeNumberOneBased = 0,
                                center = rightStoreCenter,
                                radiusX = storeRx,
                                radiusY = storeRy,
                                touchRect = Rect(
                                    rightStoreCenter.x - storeRx,
                                    rightStoreCenter.y - storeRy,
                                    rightStoreCenter.x + storeRx,
                                    rightStoreCenter.y + storeRy
                                ),
                                countPillCenter = Offset(
                                    rightStoreCenter.x,
                                    (boardRect.top - pillGap - pillH * 0.5f)
                                        .coerceAtLeast(pillH * 0.5f + 2f)
                                )
                            )
                        )
                    }
                }
            }

            val seedDrawPx = (holeRadius * 0.56f).coerceIn(13f * density, 26f * density)
            return CongklakBoardLayout(
                boardSize = boardSize,
                isPortrait = false,
                canvasWidth = canvasW,
                canvasHeight = canvasH,
                boardRect = boardRect,
                boardLipPx = lipPx,
                pits = pits,
                seedDrawPx = seedDrawPx,
                pillWidthPx = pillW,
                pillHeightPx = pillH
            )
        }

        private fun computePortrait(
            boardSize: CongklakBoardSize,
            n: Int,
            canvasW: Float,
            canvasH: Float,
            density: Float,
            lipPx: Float,
            minTouchPx: Float,
            pillW: Float,
            pillH: Float,
            pillGap: Float
        ): CongklakBoardLayout {
            // In portrait, fill the height generously so even 7 holes per side reach >= 56dp each!
            val sideReserve = pillW + pillGap + 4f * density
            val topPad = 4f * density
            val bottomPad = lipPx + 6f * density

            val maxBoardW = (canvasW - sideReserve * 2f).coerceAtLeast(130f)
            val maxBoardH = (canvasH - topPad - bottomPad).coerceAtLeast(280f)

            // Let the vertical boat fill height up to a generous ratio so holes are big & easy to tap
            val boardH = maxBoardH
            val maxReasonableW = (boardH / (if (n == 5) 2.05f else 2.55f))
                .coerceAtLeast(minTouchPx * 2.4f)
            val boardW = min(maxBoardW, maxReasonableW).coerceAtLeast(min(maxBoardW, 180f * density))

            val left = (canvasW - boardW) * 0.5f
            val top = topPad + (maxBoardH - boardH) * 0.5f
            val boardRect = Rect(left, top, left + boardW, top + boardH)

            // Vertical proportions inside the rotated boat:
            // [endTip] [TopStore = P2] [gap] [row_0 .. row_{n-1}] [gap] [BottomStore = P1] [endTip]
            val endTip = (boardH * 0.022f).coerceIn(7f * density, 18f * density)
            val storeH = (boardH * (if (n == 5) 0.135f else 0.115f)).coerceAtLeast(48f * density)
            val innerTop = boardRect.top + endTip + storeH + 6f * density
            val innerBottom = boardRect.bottom - endTip - storeH - 6f * density
            val holesSpanH = (innerBottom - innerTop).coerceAtLeast(n * 40f)
            val rowStep = holesSpanH / n.toFloat()

            val horizMargin = (boardW * 0.10f).coerceIn(9f * density, 22f * density)
            val midGap = (boardW * 0.07f).coerceIn(6f * density, 16f * density)
            val colW = ((boardW - horizMargin * 2f - midGap) * 0.5f).coerceAtLeast(30f)
            val holeRadius = (min(rowStep * 0.44f, colW * 0.47f)).coerceAtLeast(15f * density)

            val leftColX = boardRect.left + horizMargin + colW * 0.5f
            val rightColX = boardRect.right - horizMargin - colW * 0.5f

            val storeRx = (boardW * 0.36f).coerceAtLeast(holeRadius * 1.15f)
            val storeRy = (storeH * 0.43f).coerceAtLeast(holeRadius * 0.90f)
            val topStoreCenter = Offset(boardRect.center.x, boardRect.top + endTip + storeH * 0.5f)
            val bottomStoreCenter = Offset(boardRect.center.x, boardRect.bottom - endTip - storeH * 0.5f)

            val touchW = maxOf(colW + horizMargin, minTouchPx)
            val touchH = maxOf(rowStep, minTouchPx)

            val leftPillX = (boardRect.left - pillGap - pillW * 0.5f).coerceAtLeast(pillW * 0.5f + 2f)
            val rightPillX = (boardRect.right + pillGap + pillW * 0.5f).coerceAtMost(canvasW - pillW * 0.5f - 2f)

            val pits = ArrayList<CongklakPitGeometry>(boardSize.totalPits)
            for (idx in 0 until boardSize.totalPits) {
                when {
                    idx in 0 until n -> {
                        // Player 1 right column, moving TOP -> BOTTOM (0 is top, n-1 is bottom)
                        val rowFromTop = idx
                        val cy = innerTop + (rowFromTop + 0.5f) * rowStep
                        val center = Offset(rightColX, cy)
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = false,
                                owner = CongklakPlayer.PLAYER_1,
                                holeNumberOneBased = idx + 1,
                                center = center,
                                radiusX = holeRadius,
                                radiusY = holeRadius,
                                touchRect = Rect(
                                    center.x - touchW * 0.5f,
                                    center.y - touchH * 0.5f,
                                    center.x + touchW * 0.5f,
                                    center.y + touchH * 0.5f
                                ),
                                countPillCenter = Offset(rightPillX, cy)
                            )
                        )
                    }
                    idx == boardSize.player1StoreIndex -> {
                        // Player 1 bottom store
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = true,
                                owner = CongklakPlayer.PLAYER_1,
                                holeNumberOneBased = 0,
                                center = bottomStoreCenter,
                                radiusX = storeRx,
                                radiusY = storeRy,
                                touchRect = Rect(
                                    bottomStoreCenter.x - storeRx,
                                    bottomStoreCenter.y - storeRy,
                                    bottomStoreCenter.x + storeRx,
                                    bottomStoreCenter.y + storeRy
                                ),
                                countPillCenter = Offset(rightPillX, bottomStoreCenter.y)
                            )
                        )
                    }
                    idx in (n + 1)..(2 * n) -> {
                        // Player 2 left column, moving BOTTOM -> TOP (n+1 is bottom, 2n is top)
                        val rowFromBottom = idx - (n + 1)
                        val rowFromTop = (n - 1) - rowFromBottom
                        val cy = innerTop + (rowFromTop + 0.5f) * rowStep
                        val center = Offset(leftColX, cy)
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = false,
                                owner = CongklakPlayer.PLAYER_2,
                                holeNumberOneBased = rowFromBottom + 1,
                                center = center,
                                radiusX = holeRadius,
                                radiusY = holeRadius,
                                touchRect = Rect(
                                    center.x - touchW * 0.5f,
                                    center.y - touchH * 0.5f,
                                    center.x + touchW * 0.5f,
                                    center.y + touchH * 0.5f
                                ),
                                countPillCenter = Offset(leftPillX, cy)
                            )
                        )
                    }
                    else -> {
                        // Player 2 top store
                        pits.add(
                            CongklakPitGeometry(
                                pitIndex = idx,
                                isStore = true,
                                owner = CongklakPlayer.PLAYER_2,
                                holeNumberOneBased = 0,
                                center = topStoreCenter,
                                radiusX = storeRx,
                                radiusY = storeRy,
                                touchRect = Rect(
                                    topStoreCenter.x - storeRx,
                                    topStoreCenter.y - storeRy,
                                    topStoreCenter.x + storeRx,
                                    topStoreCenter.y + storeRy
                                ),
                                countPillCenter = Offset(leftPillX, topStoreCenter.y)
                            )
                        )
                    }
                }
            }

            val seedDrawPx = (holeRadius * 0.56f).coerceIn(13f * density, 26f * density)
            return CongklakBoardLayout(
                boardSize = boardSize,
                isPortrait = true,
                canvasWidth = canvasW,
                canvasHeight = canvasH,
                boardRect = boardRect,
                boardLipPx = lipPx,
                pits = pits,
                seedDrawPx = seedDrawPx,
                pillWidthPx = pillW,
                pillHeightPx = pillH
            )
        }
    }
}
