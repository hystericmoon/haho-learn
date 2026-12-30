package com.example.games.damdaman

import android.view.KeyEvent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

internal class DustPuff(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 0.35f,
    var radius: Float = 16f
)

internal class ConfettiPiece(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var age: Float = 0f,
    var maxAge: Float = 1.6f,
    var colorIndex: Int = 0,
    var size: Float = 10f
)

/**
 * Non-Snapshot motion state read strictly inside Canvas draw phase to prevent
 * per-frame recomposition on 1–2 GB RAM Android 7 tablets.
 */
internal class DamdamanMotionController {
    var reducedMotion: Boolean = false

    // Piece slide/hop animation
    var animActive: Boolean = false
    var animFromNode: Int = -1
    var animToNode: Int = -1
    var animOwner: DamdamanPlayer = DamdamanPlayer.PEMAIN_1
    var animIsCapture: Boolean = false
    var animCapturedNode: Int = -1
    var animElapsed: Float = 0f
    var animDuration: Float = 0.24f

    // Drag state (single pointer only)
    var draggingNode: Int = -1
    var dragPointerId: PointerId? = null
    var dragX: Float = 0f
    var dragY: Float = 0f

    // Idle fingertip hint pulse
    var showHintPulse: Boolean = false
    var hintFromNode: Int = -1
    var hintToNode: Int = -1
    var hintElapsed: Float = 0f

    // Fixed object pools (zero per-frame allocations)
    val dustPool = Array(10) { DustPuff() }
    val confettiPool = Array(24) { ConfettiPiece() }
    private var nextDust = 0

    // Frame clock trigger read ONLY inside Canvas draw block.
    val frameTick = mutableLongStateOf(0L)

    // Bumped ONCE when a new visual effect starts, so LaunchedEffect never restarts per frame.
    val animEpoch = mutableIntStateOf(0)

    fun wakeLoop() {
        frameTick.longValue++
        animEpoch.intValue++
    }

    fun requestHint(from: Int, to: Int) {
        if (reducedMotion) {
            showHintPulse = false
            return
        }
        hintFromNode = from
        hintToNode = to
        hintElapsed = 0f
        showHintPulse = true
        wakeLoop()
    }

    fun clearHint() {
        if (showHintPulse) {
            showHintPulse = false
            frameTick.longValue++
        }
    }

    fun hasActiveVisuals(): Boolean {
        if (animActive || draggingNode >= 0) return true
        if (showHintPulse && !reducedMotion) return true
        for (p in dustPool) if (p.active) return true
        for (c in confettiPool) if (c.active) return true
        return false
    }

    fun startMoveAnim(from: Int, to: Int, owner: DamdamanPlayer, captured: Int) {
        animActive = true
        animFromNode = from
        animToNode = to
        animOwner = owner
        animIsCapture = captured >= 0
        animCapturedNode = captured
        animElapsed = 0f
        animDuration = if (reducedMotion) 0.08f else if (captured >= 0) 0.30f else 0.20f
        wakeLoop()
    }

    fun spawnDust(x: Float, y: Float, radius: Float) {
        if (reducedMotion) return
        val puff = dustPool[nextDust]
        nextDust = (nextDust + 1) % dustPool.size
        puff.active = true
        puff.x = x
        puff.y = y
        puff.age = 0f
        puff.maxAge = 0.36f
        puff.radius = radius
        wakeLoop()
    }

    fun spawnConfetti(width: Float, height: Float) {
        if (reducedMotion) return
        for (i in confettiPool.indices) {
            val c = confettiPool[i]
            c.active = true
            c.x = width * (0.2f + (i % 8) * 0.085f)
            c.y = height * 0.16f + (i / 8) * 18f
            val angle = -1.2f + (i % 7) * 0.4f
            c.vx = cos(angle) * (60f + (i % 5) * 28f)
            c.vy = -120f - (i % 4) * 35f
            c.age = 0f
            c.maxAge = 1.6f + (i % 3) * 0.25f
            c.colorIndex = i % DamdamanPalette.ConfettiColors.size
            c.size = 8f + (i % 3) * 3f
        }
        wakeLoop()
    }

    fun step(dt: Float) {
        val safeDt = dt.coerceIn(0f, 0.05f)
        if (animActive) {
            animElapsed += safeDt
            if (animElapsed >= animDuration) {
                animActive = false
            }
        }
        if (showHintPulse && !reducedMotion) {
            hintElapsed = (hintElapsed + safeDt) % 6.0f
        }
        for (p in dustPool) {
            if (p.active) {
                p.age += safeDt
                if (p.age >= p.maxAge) p.active = false
            }
        }
        for (c in confettiPool) {
            if (c.active) {
                c.age += safeDt
                c.vy += 290f * safeDt
                c.x += c.vx * safeDt
                c.y += c.vy * safeDt
                if (c.age >= c.maxAge) c.active = false
            }
        }
    }
}

@Composable
internal fun DamdamanBoardCanvas(
    state: DamdamanState,
    pieceSet: DamdamanPieceSet,
    artCache: DamdamanArtCache,
    controller: DamdamanMotionController,
    selectedNode: Int,
    interactive: Boolean,
    isLandscape: Boolean,
    showAccessibilityNodes: Boolean,
    onNodeTap: (Int) -> Unit,
    onDragMove: (from: Int, to: Int) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var keyboardFocusedNode by remember(state.boardSize) { mutableStateOf(-1) }

    val legalTargets = remember(state, selectedNode, interactive) {
        if (!interactive || selectedNode < 0) emptyMap()
        else DamdamanEngine.legalMovesFrom(state, selectedNode).associateBy { it.to }
    }
    val capturingPieces = remember(state, interactive) {
        if (!interactive) emptySet() else DamdamanEngine.capturingPieceNodes(state)
    }

    // Drive frame loop strictly when visuals are active; NEVER key on frameTick (zero recomposition!).
    LaunchedEffect(controller.animEpoch.intValue, controller.reducedMotion) {
        if (!controller.hasActiveVisuals()) return@LaunchedEffect
        var lastNanos = 0L
        while (controller.hasActiveVisuals()) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else (now - lastNanos) / 1_000_000_000f
                lastNanos = now
                controller.step(dt)
                controller.frameTick.longValue = now
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val geom = remember(state.boardSize, isLandscape, wPx.roundToInt(), hPx.roundToInt()) {
            DamdamanBoardGeometry(state.boardSize, isLandscape, wPx, hPx)
        }
        val boardBmp = remember(geom) { artCache.bakedBoardBitmap(geom) }
        // A lifted piece is a tenth larger than one at rest.
        val piecePx = (geom.pieceRadius * 1.1f * 2.15f).roundToInt()
        val p1Bmp = remember(pieceSet, piecePx) { artCache.pieceBitmapFor(pieceSet, DamdamanPlayer.PEMAIN_1, piecePx) }
        val p2Bmp = remember(pieceSet, piecePx) { artCache.pieceBitmapFor(pieceSet, DamdamanPlayer.PEMAIN_2, piecePx) }

        val pointerModifier = if (interactive) {
            Modifier.pointerInput(geom, state, selectedNode) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val hit = geom.hitTestNode(down.position)
                    if (hit < 0) return@awaitEachGesture

                    val isOwnPiece = state.board[hit] == state.currentTurn.code &&
                        (!state.inChainJump || hit == state.chainPieceNode)

                    if (isOwnPiece) {
                        val pointerId = down.id
                        var dragStarted = false
                        val startPos = down.position
                        controller.dragPointerId = pointerId
                        val touchSlop = 12f
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                if (dragStarted) {
                                    val dropNode = geom.hitTestNode(change.position)
                                    val legal = if (dropNode >= 0) {
                                        DamdamanEngine.legalMovesFrom(state, hit).any { it.to == dropNode }
                                    } else {
                                        false
                                    }
                                    controller.draggingNode = -1
                                    controller.dragPointerId = null
                                    controller.frameTick.longValue++
                                    if (legal) onDragMove(hit, dropNode) else onDragCancel()
                                } else {
                                    controller.dragPointerId = null
                                    onNodeTap(hit)
                                }
                                change.consume()
                                break
                            } else {
                                val dist = (change.position - startPos).getDistance()
                                if (!dragStarted && dist > touchSlop) {
                                    dragStarted = true
                                    controller.draggingNode = hit
                                    onNodeTap(hit)
                                }
                                if (dragStarted) {
                                    controller.dragX = change.position.x
                                    controller.dragY = change.position.y
                                    controller.frameTick.longValue++
                                    change.consume()
                                }
                            }
                        }
                    } else {
                        // Simple tap on an empty target or opponent piece
                        onNodeTap(hit)
                    }
                }
            }
        } else {
            Modifier
        }

        val keyModifier = if (interactive) {
            Modifier
                .focusable()
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    val graph = geom.graph
                    val current = if (keyboardFocusedNode in graph.nodes.indices) keyboardFocusedNode else {
                        state.board.indexOfFirst { it == state.currentTurn.code }.coerceAtLeast(0)
                    }
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            keyboardFocusedNode = nearestInDir(geom, current, 1f, 0f)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            keyboardFocusedNode = nearestInDir(geom, current, -1f, 0f)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            keyboardFocusedNode = nearestInDir(geom, current, 0f, 1f)
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            keyboardFocusedNode = nearestInDir(geom, current, 0f, -1f)
                            true
                        }
                        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_SPACE -> {
                            if (current >= 0) {
                                keyboardFocusedNode = current
                                onNodeTap(current)
                                true
                            } else {
                                false
                            }
                        }
                        else -> false
                    }
                }
        } else {
            Modifier
        }

        Box(modifier = Modifier.fillMaxSize().then(keyModifier).then(pointerModifier)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Read clock strictly inside draw block.
                @Suppress("UNUSED_EXPRESSION")
                controller.frameTick.longValue

                drawImage(
                    image = boardBmp,
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                )

                // Soft highlight of last move endpoints
                if (state.lastFrom in geom.graph.nodes.indices) {
                    val c = geom.centerOf(state.lastFrom)
                    drawCircle(
                        color = Color(0x45FFF3CE),
                        radius = geom.pieceRadius * 0.62f,
                        center = c
                    )
                }
                if (state.lastTo in geom.graph.nodes.indices) {
                    val c = geom.centerOf(state.lastTo)
                    drawCircle(
                        color = Color(0x55FFF3CE),
                        radius = geom.pieceRadius * 0.96f,
                        center = c
                    )
                }

                // Highlight legal move / capture destinations for the selected piece
                for ((targetId, move) in legalTargets) {
                    val c = geom.centerOf(targetId)
                    if (move.isCapture) {
                        drawCircle(
                            color = DamdamanPalette.CaptureRing.copy(alpha = 0.34f),
                            radius = geom.pieceRadius * 1.05f,
                            center = c
                        )
                        drawCircle(
                            color = DamdamanPalette.CaptureRing,
                            radius = geom.pieceRadius * 0.78f,
                            center = c,
                            style = Stroke(width = 4.5f)
                        )
                        drawCircle(
                            color = DamdamanPalette.CaptureRingOuter,
                            radius = geom.pieceRadius * 0.98f,
                            center = c,
                            style = Stroke(width = 2.5f)
                        )
                    } else {
                        drawCircle(
                            color = DamdamanPalette.MoveDot.copy(alpha = 0.90f),
                            radius = geom.pieceRadius * 0.34f,
                            center = c
                        )
                        drawCircle(
                            color = DamdamanPalette.Ink.copy(alpha = 0.45f),
                            radius = geom.pieceRadius * 0.34f,
                            center = c,
                            style = Stroke(width = 2f)
                        )
                    }
                }

                // Highlight own pieces with a gentle ring if they can jump (capture hint)
                for (capNode in capturingPieces) {
                    if (capNode == selectedNode) continue
                    val c = geom.centerOf(capNode)
                    drawCircle(
                        color = DamdamanPalette.CaptureRing.copy(alpha = 0.85f),
                        radius = geom.pieceRadius * 1.06f,
                        center = c,
                        style = Stroke(width = 3.5f)
                    )
                }

                // Selected piece ring
                if (selectedNode in geom.graph.nodes.indices) {
                    val c = geom.centerOf(selectedNode)
                    drawCircle(
                        color = DamdamanPalette.PieceRing,
                        radius = geom.pieceRadius * 1.12f,
                        center = c,
                        style = Stroke(width = 4.5f)
                    )
                }

                // Keyboard focus ring
                if (keyboardFocusedNode in geom.graph.nodes.indices) {
                    val c = geom.centerOf(keyboardFocusedNode)
                    drawCircle(
                        color = DamdamanPalette.FocusBlue,
                        radius = geom.pieceRadius * 1.22f,
                        center = c,
                        style = Stroke(width = 3.5f)
                    )
                }

                // Stationary pieces
                val skipAnimDest = if (controller.animActive) controller.animToNode else -1
                val skipDrag = controller.draggingNode
                for (i in state.board.indices) {
                    val code = state.board[i]
                    if (code == 0 || i == skipAnimDest || i == skipDrag) continue
                    val owner = DamdamanPlayer.fromCode(code)
                    val c = geom.centerOf(i)
                    val bmp = if (owner == DamdamanPlayer.PEMAIN_1) p1Bmp else p2Bmp
                    val lifted = (i == selectedNode)
                    drawPiece(c, geom.pieceRadius * (if (lifted) 1.08f else 1.0f), bmp, pieceSet, owner, lifted)
                }

                // Fading captured piece during jump arc
                if (controller.animActive && controller.animIsCapture && controller.animCapturedNode in geom.graph.nodes.indices) {
                    val t = (controller.animElapsed / controller.animDuration).coerceIn(0f, 1f)
                    if (t < 0.7f) {
                        val c = geom.centerOf(controller.animCapturedNode)
                        val opp = controller.animOwner.opponent()
                        val bmp = if (opp == DamdamanPlayer.PEMAIN_1) p1Bmp else p2Bmp
                        val shrink = 1f - (t / 0.7f) * 0.65f
                        drawPiece(c, geom.pieceRadius * shrink, bmp, pieceSet, opp, lifted = false, alpha = 1f - t / 0.7f)
                    }
                }

                // Moving piece along slide / hop arc
                if (controller.animActive &&
                    controller.animFromNode in geom.graph.nodes.indices &&
                    controller.animToNode in geom.graph.nodes.indices
                ) {
                    val rawT = (controller.animElapsed / controller.animDuration).coerceIn(0f, 1f)
                    val t = easeOutCubic(rawT)
                    val start = geom.centerOf(controller.animFromNode)
                    val end = geom.centerOf(controller.animToNode)
                    val arcLift = if (controller.animIsCapture && !controller.reducedMotion) {
                        sin(t * Math.PI).toFloat() * geom.cellSpacing * 0.55f
                    } else 0f
                    val pos = Offset(
                        x = start.x + (end.x - start.x) * t,
                        y = start.y + (end.y - start.y) * t - arcLift
                    )
                    val bmp = if (controller.animOwner == DamdamanPlayer.PEMAIN_1) p1Bmp else p2Bmp
                    drawPiece(pos, geom.pieceRadius * 1.10f, bmp, pieceSet, controller.animOwner, lifted = true)
                }

                // Dragged piece follows finger
                if (controller.draggingNode in geom.graph.nodes.indices) {
                    val ownerCode = state.board[controller.draggingNode]
                    if (ownerCode != 0) {
                        val owner = DamdamanPlayer.fromCode(ownerCode)
                        val bmp = if (owner == DamdamanPlayer.PEMAIN_1) p1Bmp else p2Bmp
                        drawPiece(
                            center = Offset(controller.dragX, controller.dragY - geom.pieceRadius * 0.15f),
                            radius = geom.pieceRadius * 1.16f,
                            bitmap = bmp,
                            set = pieceSet,
                            player = owner,
                            lifted = true
                        )
                    }
                }

                // Pooled dust puffs
                for (p in controller.dustPool) {
                    if (!p.active) continue
                    val t = (p.age / p.maxAge).coerceIn(0f, 1f)
                    drawCircle(
                        color = DamdamanPalette.CreamSurface.copy(alpha = (1f - t) * 0.55f),
                        radius = p.radius * (0.6f + t * 1.1f),
                        center = Offset(p.x, p.y)
                    )
                }

                // Gentle idle fingertip hint dot on first game
                if (controller.showHintPulse && !controller.reducedMotion && controller.hintFromNode in geom.graph.nodes.indices) {
                    val phase = controller.hintElapsed
                    if (phase < 1.8f) {
                        val p = (phase / 1.8f)
                        val from = geom.centerOf(controller.hintFromNode)
                        val to = if (controller.hintToNode in geom.graph.nodes.indices) {
                            geom.centerOf(controller.hintToNode)
                        } else from
                        val dotPos = Offset(from.x + (to.x - from.x) * p, from.y + (to.y - from.y) * p)
                        val alpha = sin(p * Math.PI).toFloat().coerceIn(0f, 1f)
                        drawCircle(
                            color = Color.White.copy(alpha = 0.85f * alpha),
                            radius = geom.pieceRadius * 0.34f,
                            center = dotPos
                        )
                        drawCircle(
                            color = DamdamanPalette.Ink.copy(alpha = 0.45f * alpha),
                            radius = geom.pieceRadius * 0.34f,
                            center = dotPos,
                            style = Stroke(width = 2.5f)
                        )
                    }
                }

                // Pooled paper confetti on finish
                for (c in controller.confettiPool) {
                    if (!c.active) continue
                    val alpha = (1f - c.age / c.maxAge).coerceIn(0f, 1f)
                    drawRoundRect(
                        color = DamdamanPalette.ConfettiColors[c.colorIndex].copy(alpha = alpha),
                        topLeft = Offset(c.x - c.size / 2f, c.y - c.size * 0.35f),
                        size = Size(c.size, c.size * 0.7f),
                        cornerRadius = CornerRadius(2f, 2f)
                    )
                }
            }

            // Lightweight invisible TalkBack node anchors (>= 48dp target feel)
            if (showAccessibilityNodes && interactive) {
                val nodeTouchDp = with(density) { (geom.cellSpacing * 0.82f).toDp() }.coerceAtLeast(36.dp)
                val halfTouchPx = with(density) { nodeTouchDp.toPx() / 2f }
                for (node in geom.graph.nodes) {
                    val c = geom.centerOf(node.id)
                    val code = state.board[node.id]
                    val target = legalTargets[node.id]
                    val isOwn = code == state.currentTurn.code
                    val enabled = isOwn || target != null
                    val desc = buildNodeDescription(node, code, state.currentTurn, target, state.mode)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (c.x - halfTouchPx).roundToInt(),
                                    (c.y - halfTouchPx).roundToInt()
                                )
                            }
                            .size(nodeTouchDp)
                            .semantics {
                                contentDescription = desc
                                role = Role.Button
                                if (!enabled) disabled()
                                onClick {
                                    onNodeTap(node.id)
                                    true
                                }
                            }
                    )
                }
            }
        }
    }
}

private fun buildNodeDescription(
    node: DamdamanNode,
    occupantCode: Int,
    currentTurn: DamdamanPlayer,
    legalTarget: DamdamanMove?,
    mode: DamdamanMode
): String {
    val pos = "Titik baris ${node.row + 3} kolom ${node.col + 1}"
    return when {
        legalTarget != null && legalTarget.isCapture -> "$pos, kosong, bisa makan"
        legalTarget != null -> "$pos, kosong, bisa pindah"
        occupantCode == 0 -> "$pos, kosong"
        occupantCode == currentTurn.code -> "$pos, bidakmu"
        mode == DamdamanMode.LAWAN_HAHO -> "$pos, bidak Haho"
        else -> "$pos, bidak lawan"
    }
}

private fun nearestInDir(geom: DamdamanBoardGeometry, current: Int, dx: Float, dy: Float): Int {
    val origin = geom.centerOf(current)
    var best = current
    var bestScore = Float.MAX_VALUE
    for (node in geom.graph.nodes) {
        if (node.id == current) continue
        val p = geom.centerOf(node.id)
        val vx = p.x - origin.x
        val vy = p.y - origin.y
        val proj = vx * dx + vy * dy
        if (proj <= 10f) continue
        val perp = abs(vx * (-dy) + vy * dx)
        val score = proj + perp * 2.2f
        if (score < bestScore) {
            bestScore = score
            best = node.id
        }
    }
    return best
}

private fun DrawScope.drawPiece(
    center: Offset,
    radius: Float,
    bitmap: ImageBitmap?,
    set: DamdamanPieceSet,
    player: DamdamanPlayer,
    lifted: Boolean,
    alpha: Float = 1f
) {
    val shadowOffY = if (lifted) radius * 0.22f else radius * 0.12f
    val shadowScale = if (lifted) 0.88f else 0.78f
    drawCircle(
        color = DamdamanPalette.SoftShadow.copy(alpha = (if (lifted) 0.30f else 0.20f) * alpha),
        radius = radius * shadowScale,
        center = Offset(center.x, center.y + shadowOffY)
    )
    if (bitmap != null) {
        val diameter = (radius * 2.15f).roundToInt().coerceAtLeast(16)
        drawImage(
            image = bitmap,
            dstOffset = IntOffset((center.x - diameter / 2f).roundToInt(), (center.y - diameter / 2f).roundToInt()),
            dstSize = IntSize(diameter, diameter),
            alpha = alpha
        )
    } else {
        // Fallback crisp geometric clay token if bitmap decode failed
        val fill = Color(if (player == DamdamanPlayer.PEMAIN_1) set.p1ColorHex else set.p2ColorHex).copy(alpha = alpha)
        val lip = Color(if (player == DamdamanPlayer.PEMAIN_1) set.p1LipHex else set.p2LipHex).copy(alpha = alpha)
        val shape = if (player == DamdamanPlayer.PEMAIN_1) set.p1Shape else set.p2Shape
        when (shape) {
            PieceShape.ROUNDED_SQUARE -> {
                val side = radius * 1.65f
                val cr = CornerRadius(radius * 0.42f, radius * 0.42f)
                drawRoundRect(lip, Offset(center.x - side / 2f, center.y - side / 2f + 4f), Size(side, side), cr)
                drawRoundRect(fill, Offset(center.x - side / 2f, center.y - side / 2f), Size(side, side), cr)
            }
            PieceShape.OCTAGON -> {
                val path = Path().apply {
                    for (k in 0 until 8) {
                        val a = Math.toRadians((k * 45.0) + 22.5)
                        val x = center.x + cos(a).toFloat() * radius
                        val y = center.y + sin(a).toFloat() * radius
                        if (k == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(path, lip)
                drawPath(path, fill)
            }
            else -> {
                drawCircle(lip, radius, Offset(center.x, center.y + 4f))
                drawCircle(fill, radius, center)
                drawCircle(Color.White.copy(alpha = 0.25f * alpha), radius * 0.56f, center, style = Stroke(2.5f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t
    return 1f - inv * inv * inv
}
