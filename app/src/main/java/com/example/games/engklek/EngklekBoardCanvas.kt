package com.example.games.engklek

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Single high-performance interactive [Canvas] for Engklek:
 * - Pre-baked chalk court + houses bitmap (rebuilt only when court/size/houses change)
 * - Slingshot drag on gaco with optional Santai landing shadow
 * - Instant finger-DOWN hopping with up to 2 simultaneous fingers (3rd ignored)
 * - Pooled chalk dust puffs (max 12), sandal drop squash, wrong-step wobble, Irama flowers
 * - TalkBack semantic boxes (>= 72dp) and keyboard arrow/Enter controls
 */
@Composable
internal fun EngklekBoardCanvas(
    gameState: EngklekGameState,
    housesOnCourt: Set<Int>,
    artCache: EngklekArtCache,
    controller: EngklekMotionController,
    isPortrait: Boolean,
    interactive: Boolean,
    reducedMotion: Boolean,
    keyboardFocusedBox: Int?,
    onTossPullRelease: (pullXDp: Float, pullYDp: Float, maxPullDp: Float, layout: EngklekCourtLayout) -> Unit,
    onBoxTapDown: (box: Int, layout: EngklekCourtLayout) -> Unit,
    onKeyboardMove: (Int) -> Unit,
    onKeyboardSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density

    LaunchedEffect(controller.needsFrameLoop) {
        if (!controller.needsFrameLoop) return@LaunchedEffect
        var lastNanos = 0L
        while (controller.needsFrameLoop) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dtMs = (nowNanos - lastNanos) / 1_000_000f
                    controller.advanceFrame(dtMs)
                }
                lastNanos = nowNanos
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("egk_board_container")
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)

        val layout = remember(gameState.court, isPortrait, widthPx, heightPx, density) {
            EngklekCourtLayout.compute(
                court = gameState.court,
                isPortrait = isPortrait,
                canvasWidth = widthPx,
                canvasHeight = heightPx,
                density = density
            )
        }

        val currentState by rememberUpdatedState(gameState)
        val currentOnToss by rememberUpdatedState(onTossPullRelease)
        val currentOnTap by rememberUpdatedState(onBoxTapDown)

        val touchModifier = if (interactive) {
            Modifier
                .pointerInput(layout) {
                    awaitPointerEventScope {
                        var tossPointerId: PointerId? = null
                        var tossStartPos = Offset.Zero
                        val activeHopPointers = mutableSetOf<PointerId>()
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val gs = currentState

                                if (controller.isTossFlying) {
                                    continue
                                }

                                // 1. Clean up released pointers
                                for (c in event.changes) {
                                    if (!c.pressed || c.changedToUpIgnoreConsumed()) {
                                        activeHopPointers.remove(c.id)
                                        if (c.id == tossPointerId) {
                                            val dx = c.position.x - tossStartPos.x
                                            val dy = c.position.y - tossStartPos.y
                                            val (pullX, pullY) = layout.screenDragToPullDp(dx, dy, density)
                                            val maxPullDp = layout.maxPullPx / density
                                            tossPointerId = null
                                            controller.clearDragToss()
                                            currentOnToss(pullX, pullY, maxPullDp, layout)
                                        }
                                    }
                                }

                                // 2. Handle active slingshot drag (2nd finger during toss does nothing!)
                                if (tossPointerId != null) {
                                    val dragged = event.changes.firstOrNull { it.id == tossPointerId }
                                    if (dragged != null && dragged.pressed) {
                                        val dx = dragged.position.x - tossStartPos.x
                                        val dy = dragged.position.y - tossStartPos.y
                                        val (pullX, pullY) = layout.screenDragToPullDp(dx, dy, density)
                                        val maxPullDp = layout.maxPullPx / density
                                        val preview = if (hypot(pullX, pullY) >= EngklekEngine.CANCEL_PULL_DP) {
                                            EngklekEngine.computeLandingFromPull(pullX, pullY, maxPullDp)
                                        } else {
                                            null
                                        }
                                        controller.updateDragToss(pullX, pullY, preview)
                                        dragged.consume()
                                    }
                                    continue
                                }

                                // 3. Handle new finger-DOWN events immediately!
                                for (c in event.changes) {
                                    if (!c.changedToDown()) continue

                                    if (gs.phase == EngklekPhase.TOSS) {
                                        val distToGaco = hypot(
                                            c.position.x - layout.gacoRestSpot.x,
                                            c.position.y - layout.gacoRestSpot.y
                                        )
                                        if (distToGaco <= 68f * density) {
                                            tossPointerId = c.id
                                            tossStartPos = c.position
                                            controller.startDragToss()
                                            c.consume()
                                            break
                                        }
                                    } else {
                                        // Up to 2 active fingers may land at once; ignore a 3rd finger!
                                        if (activeHopPointers.size >= 2) continue
                                        val hitBox = layout.hitTestBox(c.position) ?: continue
                                        activeHopPointers.add(c.id)
                                        c.consume()
                                        currentOnTap(hitBox, layout)
                                    }
                                }
                            }
                        } finally {
                            tossPointerId = null
                            activeHopPointers.clear()
                            controller.clearDragToss()
                        }
                    }
                }
                .onPreviewKeyEvent { ev ->
                    if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (ev.key) {
                        Key.DirectionUp -> { onKeyboardMove(1); true }
                        Key.DirectionDown -> { onKeyboardMove(-1); true }
                        Key.DirectionLeft -> { onKeyboardMove(if (isPortrait) -1 else -1); true }
                        Key.DirectionRight -> { onKeyboardMove(if (isPortrait) 1 else 1); true }
                        Key.Enter, Key.NumPadEnter, Key.Spacebar -> { onKeyboardSelect(); true }
                        else -> false
                    }
                }
                .focusable()
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(touchModifier)) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("egk_board_canvas")
            ) {
                @Suppress("UNUSED_VARIABLE")
                val tick = controller.frameTick

                // 1. Pre-baked chalk court + houses bitmap
                val courtBmp = artCache.getBakedCourt(layout, housesOnCourt, density)
                if (courtBmp != null) {
                    drawImage(
                        image = courtBmp,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    )
                }

                val isSantai = gameState.level == EngklekLevel.SANTAI
                val nextBoxes = EngklekEngine.nextRequiredBoxes(gameState)
                val pickupReady = EngklekEngine.isPickupReady(gameState)

                // 2. Highlight next box (thicker brighter border + soft glow in Santai; never colour alone!)
                if (interactive && !gameState.isFinished) {
                    for (b in nextBoxes) {
                        val geom = layout.boxes[b] ?: continue
                        if (isSantai || gameState.phase == EngklekPhase.TURN_TOP) {
                            drawRoundRect(
                                color = EngklekPalette.TargetGlow.copy(alpha = 0.24f),
                                topLeft = geom.rect.topLeft,
                                size = geom.rect.size,
                                cornerRadius = CornerRadius(8f * density, 8f * density)
                            )
                            drawRoundRect(
                                color = EngklekPalette.ChalkWhite,
                                topLeft = Offset(geom.rect.left - 1.5f * density, geom.rect.top - 1.5f * density),
                                size = Size(geom.rect.width + 3f * density, geom.rect.height + 3f * density),
                                cornerRadius = CornerRadius(10f * density, 10f * density),
                                style = Stroke(width = 7f * density)
                            )
                        }
                    }

                    // Target box highlight during TOSS
                    if (gameState.phase == EngklekPhase.TOSS && isSantai) {
                        val tg = layout.box(gameState.targetBox)
                        drawRoundRect(
                            color = EngklekPalette.ButtonYellow.copy(alpha = 0.90f),
                            topLeft = tg.rect.topLeft,
                            size = tg.rect.size,
                            cornerRadius = CornerRadius(10f * density, 10f * density),
                            style = Stroke(
                                width = 6f * density,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f * density, 7f * density))
                            )
                        )
                    }
                }

                // 3. Keyboard focus ring
                if (interactive && keyboardFocusedBox != null) {
                    layout.boxes[keyboardFocusedBox]?.let { fg ->
                        drawRoundRect(
                            color = EngklekPalette.Ink,
                            topLeft = fg.rect.topLeft,
                            size = fg.rect.size,
                            cornerRadius = CornerRadius(10f * density, 10f * density),
                            style = Stroke(width = 4f * density)
                        )
                    }
                }

                // 4. Irama bonus chalk flowers blooming along court edge when rhythm is steady
                if (gameState.iramaActive) {
                    artCache.getFlower()?.let { fl ->
                        val fSize = (28f * density).roundToInt()
                        val sideX = (layout.courtRect.right + 18f * density).coerceAtMost(size.width - fSize)
                        val positions = listOf(
                            Offset(sideX, layout.courtRect.top + layout.courtRect.height * 0.25f),
                            Offset(sideX, layout.courtRect.top + layout.courtRect.height * 0.50f),
                            Offset(sideX, layout.courtRect.top + layout.courtRect.height * 0.75f)
                        )
                        for (p in positions) {
                            drawBitmapCentered(fl, p, fSize, fSize)
                        }
                    }
                }

                // 5. Round flowers earned along edge of court
                val flowerCount = gameState.p1.roundFlowers.coerceAtMost(8)
                if (flowerCount > 0) {
                    artCache.getFlower()?.let { fl ->
                        val fSize = (20f * density).roundToInt()
                        val x = (layout.courtRect.left - 18f * density).coerceAtLeast(fSize * 0.6f)
                        for (i in 0 until flowerCount) {
                            val y = layout.courtRect.bottom - (i + 0.5f) * (layout.courtRect.height / 8f)
                            drawBitmapCentered(fl, Offset(x, y), fSize, fSize)
                        }
                    }
                }

                // 6. Placed gacos on the court
                val gacoSz = layout.gacoDrawPx.roundToInt()
                val p1GacoBmp = artCache.getGaco(gameState.gaco)
                gameState.p1.gacoBox?.let { gBox ->
                    val gp = layout.boxCenter(gBox)
                    if (pickupReady && gameState.currentPlayer == EngklekPlayer.PLAYER_1) {
                        drawCircle(
                            color = EngklekPalette.PickupGlow.copy(alpha = 0.55f),
                            radius = gacoSz * 0.78f,
                            center = gp
                        )
                        drawCircle(
                            color = EngklekPalette.ChalkWhite,
                            radius = gacoSz * 0.80f,
                            center = gp,
                            style = Stroke(width = 3.5f * density)
                        )
                    }
                    if (p1GacoBmp != null) {
                        drawBitmapCentered(p1GacoBmp, gp, gacoSz, gacoSz)
                    } else {
                        drawCircle(EngklekPalette.ButtonYellow, gacoSz * 0.4f, gp)
                    }
                }
                if (gameState.mode == EngklekMode.TWO_PLAYER) {
                    val p2Gaco = when (gameState.gaco) {
                        EngklekGaco.GENTENG -> EngklekGaco.BATU
                        EngklekGaco.BATU -> EngklekGaco.KERAMIK
                        EngklekGaco.KERAMIK -> EngklekGaco.GENTENG
                    }
                    val p2GacoBmp = artCache.getGaco(p2Gaco)
                    gameState.p2.gacoBox?.let { gBox ->
                        val gp = layout.boxCenter(gBox)
                        if (pickupReady && gameState.currentPlayer == EngklekPlayer.PLAYER_2) {
                            drawCircle(
                                color = EngklekPalette.PickupGlow.copy(alpha = 0.55f),
                                radius = gacoSz * 0.78f,
                                center = gp
                            )
                        }
                        if (p2GacoBmp != null) {
                            drawBitmapCentered(p2GacoBmp, gp, gacoSz, gacoSz)
                        }
                    }
                }

                // 7. Gaco waiting at Start + slingshot band + Santai landing preview shadow
                if (gameState.phase == EngklekPhase.TOSS && !controller.isTossFlying) {
                    val base = layout.gacoRestSpot
                    val offsetPx = if (controller.isDraggingToss) {
                        if (isPortrait) {
                            Offset(controller.dragPullXDp * density, -controller.dragPullYDp * density)
                        } else {
                            Offset(controller.dragPullYDp * density, -controller.dragPullXDp * density)
                        }
                    } else {
                        Offset.Zero
                    }
                    val clampedLen = hypot(offsetPx.x, offsetPx.y)
                    val gacoPos = if (clampedLen > layout.maxPullPx) {
                        val s = layout.maxPullPx / clampedLen
                        Offset(base.x + offsetPx.x * s, base.y + offsetPx.y * s)
                    } else {
                        Offset(base.x + offsetPx.x, base.y + offsetPx.y)
                    }

                    if (controller.isDraggingToss) {
                        drawLine(
                            color = EngklekPalette.ChalkWhite.copy(alpha = 0.85f),
                            start = base,
                            end = gacoPos,
                            strokeWidth = 4f * density,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * density, 6f * density))
                        )
                        // Santai landing preview shadow
                        if (isSantai && controller.dragLandingPreview != null) {
                            val prevScreen = layout.toScreen(controller.dragLandingPreview!!)
                            drawCircle(
                                color = EngklekPalette.Ink.copy(alpha = 0.30f),
                                radius = gacoSz * 0.48f,
                                center = prevScreen
                            )
                            drawCircle(
                                color = EngklekPalette.ChalkWhite,
                                radius = gacoSz * 0.50f,
                                center = prevScreen,
                                style = Stroke(width = 2.5f * density)
                            )
                        }
                    }

                    drawCircle(
                        color = EngklekPalette.ChalkWhite.copy(alpha = 0.50f),
                        radius = gacoSz * 0.72f,
                        center = base,
                        style = Stroke(width = 2.5f * density)
                    )
                    if (p1GacoBmp != null) {
                        drawBitmapCentered(p1GacoBmp, gacoPos, gacoSz, gacoSz)
                    } else {
                        drawCircle(EngklekPalette.ButtonYellow, gacoSz * 0.4f, gacoPos)
                    }
                }

                // 8. Flying gaco during 450ms toss arc
                if (controller.isTossFlying && p1GacoBmp != null) {
                    val t = (controller.tossElapsedMs / controller.tossDurationMs).coerceIn(0f, 1f)
                    val pos = EngklekMotionController.arcPoint(
                        controller.tossFromBoxPos,
                        controller.tossToPos,
                        if (reducedMotion) 0f else 64f * density,
                        t
                    )
                    drawBitmapCentered(p1GacoBmp, pos, gacoSz, gacoSz)
                }

                // 9. Pickup jump gaco animation (300ms)
                if (controller.pickupJumpTimerMs > 0f && p1GacoBmp != null) {
                    val t = 1f - (controller.pickupJumpTimerMs / 300f).coerceIn(0f, 1f)
                    val pos = EngklekMotionController.arcPoint(
                        controller.pickupJumpFrom,
                        controller.pickupJumpTo,
                        48f * density,
                        t
                    )
                    drawBitmapCentered(p1GacoBmp, pos, gacoSz, gacoSz)
                }

                // 10. Clay sandals at current standing position (left/right alternating, or pair on double/Gunung)
                val wobblePx = if (controller.wobbleTimerMs > 0f && !reducedMotion) {
                    val wt = 1f - (controller.wobbleTimerMs / 300f).coerceIn(0f, 1f)
                    sin(wt * PI.toFloat() * 4f) * 9f * density
                } else {
                    0f
                }
                val landScale = if (controller.sandalLandTimerMs > 0f && !reducedMotion) {
                    val lt = 1f - (controller.sandalLandTimerMs / 90f).coerceIn(0f, 1f)
                    1.14f - 0.14f * lt
                } else {
                    1f
                }
                val sandalAngle = when {
                    isPortrait && !gameState.goingBack -> 0f
                    isPortrait && gameState.goingBack -> 180f
                    !isPortrait && !gameState.goingBack -> 90f
                    else -> -90f
                }
                val sSz = layout.sandalDrawPx.roundToInt()
                val leftSandal = artCache.getSandalLeft()
                val rightSandal = artCache.getSandalRight()

                if (gameState.standingStepIndex == EngklekEngine.STEP_START && gameState.phase != EngklekPhase.TOSS) {
                    // Pair resting at start
                    val sp = Offset(layout.startSpot.x + wobblePx, layout.startSpot.y)
                    drawSandalPair(leftSandal, rightSandal, sp, sSz, sandalAngle, landScale, density)
                } else if (gameState.standingStepIndex == EngklekEngine.STEP_TOP) {
                    val tp = Offset(layout.boxCenter(EngklekCourt.BOX_TOP).x + wobblePx, layout.boxCenter(EngklekCourt.BOX_TOP).y)
                    drawSandalPair(leftSandal, rightSandal, tp, sSz, sandalAngle, landScale, density)
                } else if (gameState.landedBoxesInCurrentStep.isNotEmpty()) {
                    for (lb in gameState.landedBoxesInCurrentStep) {
                        val c = Offset(layout.boxCenter(lb).x + wobblePx, layout.boxCenter(lb).y)
                        val useLeft = if (gameState.landedBoxesInCurrentStep.size == 2) {
                            lb == gameState.landedBoxesInCurrentStep.min()
                        } else {
                            gameState.nextFootLeft
                        }
                        val bmp = if (useLeft) leftSandal else rightSandal
                        if (bmp != null) {
                            withTransform({
                                translate(c.x, c.y)
                                rotate(sandalAngle, Offset.Zero)
                                scale(landScale, 1f / landScale, Offset.Zero)
                            }) {
                                drawImage(
                                    image = bmp,
                                    dstOffset = IntOffset(-sSz / 2, -sSz / 2),
                                    dstSize = IntSize(sSz, sSz)
                                )
                            }
                        }
                    }
                }

                // 11. Pooled chalk dust puffs (max 12)
                for (p in controller.dustPool) {
                    if (!p.active) continue
                    val t = (p.ageMs / p.durationMs).coerceIn(0f, 1f)
                    val r = p.maxRadius * (0.35f + 0.65f * t)
                    drawCircle(
                        color = EngklekPalette.ChalkWhite.copy(alpha = 0.55f * (1f - t)),
                        radius = r,
                        center = Offset(p.x, p.y)
                    )
                }

                // 12. First-game soft white fingertip dot hint
                if (!reducedMotion && controller.hintVisible) {
                    val hintPos = if (controller.hintTargetBox == EngklekCourt.BOX_START) {
                        layout.gacoRestSpot
                    } else {
                        layout.boxCenter(controller.hintTargetBox)
                    }
                    val p = (controller.hintElapsedMs / 1100f).coerceIn(0f, 1f)
                    val alpha = if (p < 0.2f) p / 0.2f else if (p > 0.8f) (1f - p) / 0.2f else 1f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.88f * alpha),
                        radius = 14f * density,
                        center = hintPos
                    )
                    drawCircle(
                        color = EngklekPalette.ButtonYellow.copy(alpha = 0.80f * alpha),
                        radius = 14f * density,
                        center = hintPos,
                        style = Stroke(width = 2.5f * density)
                    )
                }
            }

            // Semantic accessibility layer: every box >= 72dp!
            if (interactive) {
                val nextBoxes = EngklekEngine.nextRequiredBoxes(gameState)
                val gacos = gameState.placedGacoBoxes()
                for ((num, geom) in layout.boxes) {
                    val rect = geom.touchRect
                    val boxW = with(LocalDensity.current) { rect.width.toDp() }
                    val boxH = with(LocalDensity.current) { rect.height.toDp() }
                    val label = EngklekStrings.boxAccessibilityLabel(
                        box = num,
                        isNext = num in nextBoxes,
                        hasGaco = num in gacos,
                        hasHouse = num in housesOnCourt
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                            .size(boxW, boxH)
                            .testTag("egk_box_$num")
                            .semantics {
                                contentDescription = label
                                role = Role.Button
                                onClick {
                                    onBoxTapDown(num, layout)
                                    true
                                }
                            }
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawBitmapCentered(
    bmp: ImageBitmap,
    center: Offset,
    widthPx: Int,
    heightPx: Int
) {
    drawImage(
        image = bmp,
        dstOffset = IntOffset((center.x - widthPx / 2f).roundToInt(), (center.y - heightPx / 2f).roundToInt()),
        dstSize = IntSize(widthPx, heightPx)
    )
}

private fun DrawScope.drawSandalPair(
    left: ImageBitmap?,
    right: ImageBitmap?,
    center: Offset,
    sizePx: Int,
    angleDeg: Float,
    scale: Float,
    density: Float
) {
    val gap = sizePx * 0.34f
    withTransform({
        translate(center.x, center.y)
        rotate(angleDeg, Offset.Zero)
        scale(scale, 1f / scale, Offset.Zero)
    }) {
        if (left != null) {
            drawImage(
                image = left,
                dstOffset = IntOffset((-gap - sizePx / 2f).roundToInt(), -sizePx / 2),
                dstSize = IntSize(sizePx, sizePx)
            )
        }
        if (right != null) {
            drawImage(
                image = right,
                dstOffset = IntOffset((gap - sizePx / 2f).roundToInt(), -sizePx / 2),
                dstSize = IntSize(sizePx, sizePx)
            )
        }
    }
}
