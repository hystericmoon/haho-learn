package com.example.games.congklak

import android.graphics.Paint
import android.graphics.Typeface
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive carved Congklak wooden board rendered onto a single high-performance [Canvas]:
 * - Cached resting board + resting seeds bitmap (dirty-pit patched during animation)
 * - Soft thick cream rim on playable holes (never colour alone); flat calm opponent holes
 * - Crisp seed count pill beside every hole & store in both landscape and portrait
 * - Floating hand pile with remaining count badge while seeds move
 * - Multi-finger guard (only first finger chooses a hole), press-and-hold 3x speed-up
 * - Full TalkBack semantic boxes (>= 56dp per hole) and arrow-key + Enter keyboard support
 */
@Composable
internal fun CongklakBoardCanvas(
    gameState: CongklakGameState,
    seedSet: CongklakSeedSet,
    artCache: CongklakArtCache,
    controller: CongklakMotionController,
    isPortrait: Boolean,
    interactive: Boolean,
    reducedMotion: Boolean,
    keyboardFocusedHole: Int?,
    onHoleTap: (Int) -> Unit,
    onKeyboardMove: (Int) -> Unit,
    onKeyboardSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density

    // Run frame loop ONLY while something is moving; stop completely while waiting.
    LaunchedEffect(controller.needsFrameLoop) {
        if (!controller.needsFrameLoop) return@LaunchedEffect
        var lastNanos = 0L
        while (controller.needsFrameLoop) {
            withFrameNanos { nowNanos ->
                if (lastNanos != 0L) {
                    val dtMs = (nowNanos - lastNanos) / 1_000_000f
                    controller.advanceFrame(dtMs, nowNanos / 1_000_000L)
                }
                lastNanos = nowNanos
            }
        }
    }

    val pillTextPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CongklakPalette.Ink.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = 13.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val handBadgePaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = CongklakPalette.Ink.toArgb()
            textAlign = Paint.Align.CENTER
            textSize = 14.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("cgk_board_container")
    ) {
        val widthPx = with(LocalDensity.current) { maxWidth.toPx() }.coerceAtLeast(1f)
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }.coerceAtLeast(1f)

        val layout = remember(gameState.boardSize, isPortrait, widthPx, heightPx, density) {
            CongklakBoardLayout.compute(
                boardSize = gameState.boardSize,
                isPortrait = isPortrait,
                canvasWidth = widthPx,
                canvasHeight = heightPx,
                density = density
            )
        }

        val currentOnHoleTap by rememberUpdatedState(onHoleTap)
        val isHumanTurn = interactive && !gameState.isFinished &&
            (gameState.mode == CongklakMode.TWO_PLAYER || gameState.currentPlayer == CongklakPlayer.PLAYER_1)

        val touchModifier = if (interactive) {
            Modifier
                .pointerInput(layout, isHumanTurn) {
                    awaitPointerEventScope {
                        var activePointerId: PointerId? = null
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val downChanges = event.changes.filter { it.changedToDown() }
                                val anyPressed = event.changes.any { it.pressed }

                                if (controller.isAnimatingMove) {
                                    // Touch and hold anywhere while seeds move -> 3x faster; never choose a hole!
                                    controller.fastForwardActive = anyPressed
                                    if (!anyPressed) activePointerId = null
                                    continue
                                } else {
                                    controller.fastForwardActive = false
                                }

                                if (activePointerId == null && downChanges.isNotEmpty()) {
                                    // Multi-finger safety: lock onto ONLY the very first finger!
                                    val firstDown = downChanges.first()
                                    activePointerId = firstDown.id
                                    val hitHole = layout.hitTestHole(firstDown.position)
                                    if (hitHole != null) {
                                        firstDown.consume()
                                        currentOnHoleTap(hitHole)
                                    }
                                }

                                if (!anyPressed) {
                                    activePointerId = null
                                }
                            }
                        } finally {
                            controller.fastForwardActive = false
                        }
                    }
                }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown || !isHumanTurn || controller.isAnimatingMove) {
                        return@onPreviewKeyEvent false
                    }
                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            onKeyboardMove(if (isPortrait) 0 else 1)
                            true
                        }
                        Key.DirectionRight -> {
                            onKeyboardMove(if (isPortrait) 0 else -1)
                            true
                        }
                        Key.DirectionDown -> {
                            onKeyboardMove(if (isPortrait) 1 else 0)
                            true
                        }
                        Key.DirectionUp -> {
                            onKeyboardMove(if (isPortrait) -1 else 0)
                            true
                        }
                        Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                            onKeyboardSelect()
                            true
                        }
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
                    .testTag("cgk_board_canvas")
            ) {
                // Read frameTick strictly inside DrawScope so animations cause ZERO recomposition!
                @Suppress("UNUSED_VARIABLE")
                val tick = controller.frameTick

                val activePits = if (controller.isAnimatingMove && controller.displayedPits != null) {
                    controller.displayedPits!!
                } else {
                    gameState.pits
                }

                // 1. Single cached resting board + resting seeds bitmap (dirty-pit patched)
                val snapshot = artCache.getRestingBoardSnapshot(
                    layout = layout,
                    seedSet = seedSet,
                    pitCounts = activePits,
                    density = density
                )
                if (snapshot != null) {
                    drawImage(
                        image = snapshot,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                    )
                }

                val seedBitmaps = artCache.getBakedSeedsCompose(
                    seedSet = seedSet,
                    seedPx = layout.seedDrawPx.roundToInt().coerceAtLeast(12),
                    density = density
                )

                // 2. Active playable hole rims (thicker soft cream rim + inner ring — never colour alone!)
                if (isHumanTurn && !controller.isAnimatingMove) {
                    val playableRange = gameState.boardSize.holeRangeOf(gameState.currentPlayer)
                    for (idx in playableRange) {
                        if (gameState.pits[idx] > 0) {
                            val pit = layout.pit(idx)
                            val rimR = pit.radiusX + 2.5f * density
                            // Thick soft cream outer rim (clearly thicker than calm flat opponent holes)
                            drawCircle(
                                color = CongklakPalette.ActiveRimCream,
                                radius = rimR,
                                center = pit.center,
                                style = Stroke(width = 4.2f * density)
                            )
                            // Warm golden inner accent
                            drawCircle(
                                color = CongklakPalette.ActiveRimWarm.copy(alpha = 0.85f),
                                radius = pit.radiusX + 0.4f * density,
                                center = pit.center,
                                style = Stroke(width = 1.6f * density)
                            )
                        }
                    }
                }

                // 3. Keyboard focus ring on focused hole
                if (keyboardFocusedHole != null && keyboardFocusedHole in layout.pits.indices &&
                    isHumanTurn && !controller.isAnimatingMove
                ) {
                    val pit = layout.pit(keyboardFocusedHole)
                    drawCircle(
                        color = CongklakPalette.Ink,
                        radius = pit.radiusX + 5.5f * density,
                        center = pit.center,
                        style = Stroke(width = 3.5f * density)
                    )
                    drawCircle(
                        color = CongklakPalette.CaptureGlow,
                        radius = pit.radiusX + 3.2f * density,
                        center = pit.center,
                        style = Stroke(width = 1.6f * density)
                    )
                }

                // 4. Haho pre-move chosen hole indicator (shown during 600ms pause so child sees which hole Haho picked)
                if (controller.previewChosenPit in layout.pits.indices) {
                    val pit = layout.pit(controller.previewChosenPit)
                    drawCircle(
                        color = CongklakPalette.ActiveRimCream,
                        radius = pit.radiusX + 3.5f * density,
                        center = pit.center,
                        style = Stroke(width = 4.5f * density)
                    )
                }

                // 5. Relay pause hole bounce (250ms pulse so child sees why sowing continues)
                if (controller.relayBouncePit in layout.pits.indices) {
                    val pit = layout.pit(controller.relayBouncePit)
                    val p = controller.relayBounceProgress
                    val bounce = sin(p * PI.toFloat())
                    drawCircle(
                        color = CongklakPalette.CaptureGlow.copy(alpha = 0.30f * bounce),
                        radius = pit.radiusX * (1f + 0.14f * bounce),
                        center = pit.center
                    )
                    drawCircle(
                        color = CongklakPalette.ActiveRimCream,
                        radius = pit.radiusX + (2.5f + 4f * bounce) * density,
                        center = pit.center,
                        style = Stroke(width = (3.5f + 2f * bounce) * density)
                    )
                }

                // 6. Tembak dual-hole highlight (400ms bright warm highlight on both holes before flight)
                if (controller.captureHighlightAlpha > 0.01f) {
                    for (pitIdx in intArrayOf(controller.captureHighlightA, controller.captureHighlightB)) {
                        if (pitIdx in layout.pits.indices) {
                            val pit = layout.pit(pitIdx)
                            val a = controller.captureHighlightAlpha
                            drawCircle(
                                color = CongklakPalette.CaptureGlow.copy(alpha = 0.36f * a),
                                radius = pit.radiusX * 1.08f,
                                center = pit.center
                            )
                            drawCircle(
                                color = CongklakPalette.ActiveRimCream.copy(alpha = a),
                                radius = pit.radiusX + 3.5f * density,
                                center = pit.center,
                                style = Stroke(width = 4.5f * density)
                            )
                        }
                    }
                }

                // 7. Extra-turn store soft glow
                if (controller.storeGlowPit in layout.pits.indices && controller.storeGlowTimerMs > 0f) {
                    val pit = layout.pit(controller.storeGlowPit)
                    val alpha = (controller.storeGlowTimerMs / 620f).coerceIn(0f, 1f)
                    val pad = 4f * density
                    drawOval(
                        color = CongklakPalette.CaptureGlow.copy(alpha = 0.34f * alpha),
                        topLeft = Offset(pit.center.x - pit.radiusX - pad, pit.center.y - pit.radiusY - pad),
                        size = Size((pit.radiusX + pad) * 2f, (pit.radiusY + pad) * 2f)
                    )
                    drawOval(
                        color = CongklakPalette.ActiveRimCream.copy(alpha = 0.90f * alpha),
                        topLeft = Offset(pit.center.x - pit.radiusX - pad, pit.center.y - pit.radiusY - pad),
                        size = Size((pit.radiusX + pad) * 2f, (pit.radiusY + pad) * 2f),
                        style = Stroke(width = 4f * density)
                    )
                }

                // 8. Landing squash feedback (tiny soft ripple & squash on the hole that just caught a seed)
                if (!reducedMotion && controller.landingSquashPit in layout.pits.indices && controller.landingSquashTimerMs > 0f) {
                    val pit = layout.pit(controller.landingSquashPit)
                    val p = (controller.landingSquashTimerMs / 110f).coerceIn(0f, 1f)
                    val squashR = pit.radiusX * (0.94f + 0.12f * (1f - p))
                    if (pit.isStore) {
                        drawOval(
                            color = CongklakPalette.ActiveRimCream.copy(alpha = 0.45f * p),
                            topLeft = Offset(pit.center.x - pit.radiusX, pit.center.y - pit.radiusY),
                            size = Size(pit.radiusX * 2f, pit.radiusY * 2f),
                            style = Stroke(width = 2.5f * density)
                        )
                    } else {
                        drawCircle(
                            color = CongklakPalette.ActiveRimCream.copy(alpha = 0.55f * p),
                            radius = squashR,
                            center = pit.center,
                            style = Stroke(width = 2.6f * density)
                        )
                    }
                }

                // 9. Seed count pills beside EVERY hole & store (always visible in both orientations!)
                for (pit in layout.pits) {
                    val count = activePits.getOrElse(pit.pitIndex) { 0 }
                    val highlightPill = pit.isStore ||
                        (isHumanTurn && !controller.isAnimatingMove && pit.owner == gameState.currentPlayer && count > 0)
                    drawCountPill(
                        center = pit.countPillCenter,
                        width = if (pit.isStore) layout.pillWidthPx * 1.18f else layout.pillWidthPx,
                        height = if (pit.isStore) layout.pillHeightPx * 1.12f else layout.pillHeightPx,
                        count = count,
                        emphasized = highlightPill,
                        isStore = pit.isStore,
                        textPaint = pillTextPaint,
                        density = density
                    )
                }

                // 10. Single dropping seed flying in a short parabolic arc (or gentle fade in reducedMotion)
                if (controller.droppingFromPit in layout.pits.indices &&
                    controller.droppingToPit in layout.pits.indices &&
                    seedBitmaps.isNotEmpty()
                ) {
                    val fromCenter = layout.pit(controller.droppingFromPit).center
                    val toCenter = layout.pit(controller.droppingToPit).center
                    val t = controller.dropArcProgress.coerceIn(0f, 1f)
                    val seedBmp = seedBitmaps[controller.droppingToPit and 3]
                    if (reducedMotion) {
                        // Gentle fade-in directly inside target hole
                        drawSeedCentered(seedBmp, toCenter, alpha = t, scaleX = 1f, scaleY = 1f)
                    } else {
                        val lift = (26f * density).coerceAtLeast(18f)
                        val pos = CongklakMotionController.arcPoint(fromCenter, toCenter, lift, t)
                        // Ground contact shadow beneath the arcing bead (shrinks & softens with height!)
                        val heightFrac = sin(t * PI.toFloat()).coerceIn(0f, 1f)
                        val groundPos = Offset(
                            fromCenter.x + (toCenter.x - fromCenter.x) * t,
                            fromCenter.y + (toCenter.y - fromCenter.y) * t + 3f * density
                        )
                        drawCircle(
                            color = CongklakPalette.Ink.copy(alpha = 0.28f - 0.14f * heightFrac),
                            radius = layout.seedDrawPx * (0.44f - 0.16f * heightFrac),
                            center = groundPos
                        )
                        // Subtle landing squash near the very end of the drop
                        val squash = if (t > 0.85f) (t - 0.85f) / 0.15f else 0f
                        val sx = 1f + 0.14f * squash
                        val sy = 1f - 0.14f * squash
                        drawSeedCentered(seedBmp, pos, alpha = 1f, scaleX = sx, scaleY = sy)
                    }
                }

                // 11. Tembak / EndSweep flying seeds arcing to store (capped at 24)
                if (!reducedMotion && controller.flyingSeeds.isNotEmpty() && seedBitmaps.isNotEmpty()) {
                    val elapsed = controller.flyingElapsedMs
                    for (fs in controller.flyingSeeds) {
                        val localT = ((elapsed - fs.delayMs) / fs.durationMs.coerceAtLeast(1f))
                        if (localT in 0f..1f) {
                            val from = layout.pit(fs.fromPit).center
                            val to = layout.pit(fs.toPit).center
                            val pos = CongklakMotionController.arcPoint(from, to, 46f * density, localT)
                            val bmp = seedBitmaps[fs.seedSlot and 3]
                            drawSeedCentered(bmp, pos, alpha = 1f, scaleX = 1.05f, scaleY = 1.05f)
                        }
                    }
                }

                // 12. Floating scooped seeds pile above the board with the number remaining!
                if (controller.isAnimatingMove && controller.seedsInHand > 0 &&
                    controller.handAnchorPit in layout.pits.indices &&
                    seedBitmaps.isNotEmpty()
                ) {
                    val a = layout.pit(controller.handAnchorPit).center
                    val b = if (controller.handTargetPit in layout.pits.indices) {
                        layout.pit(controller.handTargetPit).center
                    } else {
                        a
                    }
                    val p = controller.handProgress.coerceIn(0f, 1f)
                    val basePos = Offset(a.x + (b.x - a.x) * p, a.y + (b.y - a.y) * p)

                    // Spring lift during scoop phase (160ms)
                    val liftFactor = if (controller.scoopPit >= 0 && !reducedMotion) {
                        val sp = controller.scoopLiftProgress.coerceIn(0f, 1f)
                        sin(sp * PI.toFloat() * 0.5f) * 1.08f
                    } else {
                        1f
                    }
                    val floatOffsetY = (if (reducedMotion) 24f else 36f) * density * liftFactor
                    val pileCenter = Offset(
                        x = basePos.x.coerceIn(36f * density, size.width - 36f * density),
                        y = (basePos.y - floatOffsetY).coerceIn(28f * density, size.height - 28f * density)
                    )

                    drawFloatingHandPile(
                        center = pileCenter,
                        count = controller.seedsInHand,
                        seedBitmaps = seedBitmaps,
                        seedPx = layout.seedDrawPx,
                        textPaint = handBadgePaint,
                        density = density
                    )
                }

                // 13. First-game soft white fingertip dot tapping the best starting hole
                if (!reducedMotion && controller.hintVisible &&
                    controller.hintHoleIndex in layout.pits.indices &&
                    !controller.isAnimatingMove
                ) {
                    val pit = layout.pit(controller.hintHoleIndex)
                    val p = controller.hintTapProgress.coerceIn(0f, 1f)
                    // Soft fade in -> gentle tap dip -> ripple ring -> fade out
                    val alpha = when {
                        p < 0.20f -> p / 0.20f
                        p > 0.78f -> (1f - p) / 0.22f
                        else -> 1f
                    }.coerceIn(0f, 1f)
                    val dip = if (p in 0.30f..0.60f) {
                        sin(((p - 0.30f) / 0.30f) * PI.toFloat())
                    } else {
                        0f
                    }
                    val dotRadius = (13f - 2.5f * dip) * density
                    if (dip > 0.05f) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.45f * (1f - dip) * alpha),
                            radius = (16f + 14f * dip) * density,
                            center = pit.center,
                            style = Stroke(width = 2.5f * density)
                        )
                    }
                    drawCircle(
                        color = CongklakPalette.SoftShadow.copy(alpha = 0.24f * alpha),
                        radius = dotRadius,
                        center = Offset(pit.center.x, pit.center.y + 2f * density)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f * alpha),
                        radius = dotRadius,
                        center = pit.center
                    )
                    drawCircle(
                        color = CongklakPalette.ActiveRimWarm.copy(alpha = 0.75f * alpha),
                        radius = dotRadius,
                        center = pit.center,
                        style = Stroke(width = 2f * density)
                    )
                }
            }

            // Semantic accessibility layer: every hole & store is its own TalkBack item (>= 56dp per hole!)
            if (interactive) {
                val activePits = gameState.pits
                for (pit in layout.pits) {
                    val rect = pit.touchRect
                    val boxW = with(LocalDensity.current) { rect.width.toDp() }
                    val boxH = with(LocalDensity.current) { rect.height.toDp() }
                    val offX = rect.left.roundToInt()
                    val offY = rect.top.roundToInt()
                    val count = activePits.getOrElse(pit.pitIndex) { 0 }
                    val canTap = !pit.isStore &&
                        isHumanTurn &&
                        !controller.isAnimatingMove &&
                        pit.owner == gameState.currentPlayer &&
                        count > 0
                    val label = if (pit.isStore) {
                        CongklakStrings.storeAccessibilityLabel(gameState.mode, pit.owner, count)
                    } else {
                        CongklakStrings.holeAccessibilityLabel(
                            mode = gameState.mode,
                            owner = pit.owner,
                            numberOneBased = pit.holeNumberOneBased,
                            seeds = count
                        )
                    }
                    val tag = if (pit.isStore) {
                        "cgk_store_${pit.owner.id}"
                    } else {
                        "cgk_hole_${pit.pitIndex}"
                    }

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(offX, offY) }
                            .size(boxW, boxH)
                            .testTag(tag)
                            .semantics {
                                contentDescription = label
                                if (!pit.isStore) {
                                    role = Role.Button
                                    if (!canTap) {
                                        disabled()
                                    } else {
                                        onClick {
                                            onHoleTap(pit.pitIndex)
                                            true
                                        }
                                    }
                                }
                            }
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSeedCentered(
    bmp: ImageBitmap,
    center: Offset,
    alpha: Float,
    scaleX: Float,
    scaleY: Float
) {
    if (alpha <= 0.01f) return
    val halfW = bmp.width * 0.5f
    val halfH = bmp.height * 0.5f
    withTransform({
        translate(left = center.x, top = center.y)
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
    }) {
        drawImage(
            image = bmp,
            dstOffset = IntOffset((-halfW).roundToInt(), (-halfH).roundToInt()),
            dstSize = IntSize(bmp.width, bmp.height),
            alpha = alpha
        )
    }
}

private fun DrawScope.drawCountPill(
    center: Offset,
    width: Float,
    height: Float,
    count: Int,
    emphasized: Boolean,
    isStore: Boolean,
    textPaint: Paint,
    density: Float
) {
    val left = center.x - width * 0.5f
    val top = center.y - height * 0.5f
    val corner = CornerRadius(height * 0.5f, height * 0.5f)

    // Subtle contact shadow
    drawRoundRect(
        color = CongklakPalette.SoftShadow,
        topLeft = Offset(left, top + 1.5f * density),
        size = Size(width, height),
        cornerRadius = corner
    )
    // Cream or warm golden pill fill (high contrast >= 12:1 with #2D2A4A ink!)
    drawRoundRect(
        color = if (isStore) CongklakPalette.SelectedTint else CongklakPalette.CreamSurface,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner
    )
    // Border (thicker when emphasized)
    drawRoundRect(
        color = if (emphasized) CongklakPalette.Ink.copy(alpha = 0.55f) else CongklakPalette.CardLip,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = (if (emphasized) 1.6f else 1.1f) * density)
    )

    val text = count.toString()
    val fm = textPaint.fontMetrics
    val baseline = center.y - (fm.ascent + fm.descent) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(text, center.x, baseline, textPaint)
}

private fun DrawScope.drawFloatingHandPile(
    center: Offset,
    count: Int,
    seedBitmaps: List<ImageBitmap>,
    seedPx: Float,
    textPaint: Paint,
    density: Float
) {
    // Soft elevated shadow ring behind floating cluster
    val clusterR = (seedPx * 0.92f).coerceIn(18f * density, 30f * density)
    drawCircle(
        color = CongklakPalette.SoftShadow.copy(alpha = 0.22f),
        radius = clusterR,
        center = Offset(center.x, center.y + 4f * density)
    )
    drawCircle(
        color = CongklakPalette.CreamSurface.copy(alpha = 0.88f),
        radius = clusterR,
        center = center
    )
    drawCircle(
        color = CongklakPalette.ActiveRimWarm,
        radius = clusterR,
        center = center,
        style = Stroke(width = 2.2f * density)
    )

    // Small cluster of up to 5 overlapping seeds floating together
    val shown = min(count, 5)
    val offsets = arrayOf(
        Offset(0f, 0f),
        Offset(-seedPx * 0.28f, -seedPx * 0.14f),
        Offset(seedPx * 0.28f, -seedPx * 0.12f),
        Offset(-seedPx * 0.20f, seedPx * 0.22f),
        Offset(seedPx * 0.22f, seedPx * 0.20f)
    )
    for (i in 0 until shown) {
        val bmp = seedBitmaps[i % seedBitmaps.size]
        val pos = Offset(center.x + offsets[i].x, center.y + offsets[i].y)
        drawSeedCentered(bmp, pos, alpha = 1f, scaleX = 0.82f, scaleY = 0.82f)
    }

    // Crisp remaining-count badge tucked at bottom-right of floating pile
    val badgeW = 28f * density
    val badgeH = 22f * density
    val bx = center.x + clusterR * 0.72f
    val by = center.y + clusterR * 0.58f
    val corner = CornerRadius(badgeH * 0.5f, badgeH * 0.5f)
    drawRoundRect(
        color = CongklakPalette.ButtonYellow,
        topLeft = Offset(bx - badgeW * 0.5f, by - badgeH * 0.5f),
        size = Size(badgeW, badgeH),
        cornerRadius = corner
    )
    drawRoundRect(
        color = CongklakPalette.Ink,
        topLeft = Offset(bx - badgeW * 0.5f, by - badgeH * 0.5f),
        size = Size(badgeW, badgeH),
        cornerRadius = corner,
        style = Stroke(width = 1.5f * density)
    )
    val fm = textPaint.fontMetrics
    val baseline = by - (fm.ascent + fm.descent) * 0.5f
    drawContext.canvas.nativeCanvas.drawText(count.toString(), bx, baseline, textPaint)
}
