package com.example.games.susunbatik

import com.example.ui.components.FitText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * 10-section stitched cloth strip showing the child's progress toward finishing the cloth.
 * Each cleared line prints one more section of the real batik cloth image.
 */
@Composable
internal fun BatikClothStrip(
    cloth: BatikClothSpec,
    linesCleared: Int,
    artCache: SusunBatikArtCache,
    onBoundsChanged: (Rect) -> Unit,
    onOpenCollection: () -> Unit,
    modifier: Modifier = Modifier,
    stripHeight: Dp = 46.dp
) {
    val clothBitmap by produceState<ImageBitmap?>(initialValue = artCache.peekCloth(cloth.id, artCache.clothEdgePx(SusunBatikArtCache.STRIP_CLOTH_DP)), cloth.id) {
        value = artCache.getOrLoadCloth(cloth, artCache.clothEdgePx(SusunBatikArtCache.STRIP_CLOTH_DP))
    }

    val clamped = linesCleared.coerceIn(0, SusunBatikEngine.LINES_TO_FINISH)
    val stripCd = "${cloth.displayName}, $clamped dari ${SusunBatikEngine.LINES_TO_FINISH} bagian kain selesai. Ketuk untuk membuka ${SusunBatikStrings.COLLECTION_TITLE}."

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .height(stripHeight.coerceAtLeast(48.dp))
            .testTag("susun_batik_cloth_strip")
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                onBoundsChanged(
                    Rect(
                        offset = pos,
                        size = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                    )
                )
            }
            .batikClayPill(
                fillColor = SusunBatikPalette.UnfinishedClothCream,
                lipColor = SusunBatikPalette.CardLip,
                cornerRadius = 16.dp,
                lipHeight = 4.dp
            )
            .batikFocusRing(16.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onOpenCollection
            )
            .semantics { contentDescription = stripCd }
            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 9.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sections = SusunBatikEngine.LINES_TO_FINISH
            val gap = 2.dp.toPx()
            val secW = ((size.width - gap * (sections - 1)) / sections).coerceAtLeast(4f)
            val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            val stitchEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
            val bmp = clothBitmap

            for (i in 0 until sections) {
                val left = i * (secW + gap)
                val printed = i < clamped

                if (printed) {
                    if (bmp != null) {
                        val srcLeft = ((i.toFloat() / sections) * bmp.width).roundToInt().coerceIn(0, bmp.width - 1)
                        val srcW = (bmp.width / sections).coerceAtLeast(1).coerceAtMost(bmp.width - srcLeft)
                        val targetAspect = (size.height / secW).coerceIn(0.4f, 2.2f)
                        val srcH = (srcW * targetAspect).roundToInt().coerceIn(1, bmp.height)
                        val srcTop = ((bmp.height - srcH) / 2).coerceAtLeast(0)
                        clipRect(left = left, top = 0f, right = left + secW, bottom = size.height) {
                            drawImage(
                                image = bmp,
                                srcOffset = IntOffset(srcLeft, srcTop),
                                srcSize = IntSize(srcW, srcH),
                                dstOffset = IntOffset(left.roundToInt(), 0),
                                dstSize = IntSize(secW.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                            )
                        }
                    } else {
                        drawRoundRect(
                            color = Color(cloth.motif.baseColorArgb),
                            topLeft = Offset(left, 0f),
                            size = Size(secW, size.height),
                            cornerRadius = corner
                        )
                    }
                    // Subtle warm border around printed section
                    drawRoundRect(
                        color = if (i == clamped - 1) SusunBatikPalette.GoldGlow else SusunBatikPalette.TeakLip.copy(alpha = 0.35f),
                        topLeft = Offset(left, 0f),
                        size = Size(secW, size.height),
                        cornerRadius = corner,
                        style = Stroke(width = if (i == clamped - 1) 1.8.dp.toPx() else 1.dp.toPx())
                    )
                } else {
                    // Unprinted cotton section
                    drawRoundRect(
                        color = SusunBatikPalette.EmptyWell,
                        topLeft = Offset(left, 0f),
                        size = Size(secW, size.height),
                        cornerRadius = corner
                    )
                    drawRoundRect(
                        color = SusunBatikPalette.StitchThread.copy(alpha = 0.55f),
                        topLeft = Offset(left + 0.5f, 0.5f),
                        size = Size((secW - 1f).coerceAtLeast(1f), (size.height - 1f).coerceAtLeast(1f)),
                        cornerRadius = corner,
                        style = Stroke(width = 1.dp.toPx(), pathEffect = stitchEffect)
                    )
                }

                // Vertical stitch seam between sections
                if (i < sections - 1) {
                    val seamX = left + secW + gap * 0.5f
                    drawLine(
                        color = SusunBatikPalette.StitchThread.copy(alpha = 0.65f),
                        start = Offset(seamX, 3.dp.toPx()),
                        end = Offset(seamX, size.height - 3.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = stitchEffect
                    )
                }
            }
        }
    }
}

/**
 * Cloth Finished celebration screen: the new batik cloth unrolls down a bamboo rack
 * over 900ms with one gentle settle (or a short fade under reducedMotion).
 * Never auto-starts another round.
 */
@Composable
internal fun ClothFinishedScreen(
    cloth: BatikClothSpec,
    artCache: SusunBatikArtCache,
    reducedMotion: Boolean,
    onViewCollection: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clothBitmap by produceState<ImageBitmap?>(initialValue = artCache.peekCloth(cloth.id, artCache.clothEdgePx(SusunBatikArtCache.FINISHED_CLOTH_DP)), cloth.id) {
        value = artCache.getOrLoadCloth(cloth, artCache.clothEdgePx(SusunBatikArtCache.FINISHED_CLOTH_DP))
    }

    val unroll = remember(cloth.id, reducedMotion) { Animatable(if (reducedMotion) 1f else 0.06f) }
    val fade = remember(cloth.id, reducedMotion) { Animatable(if (reducedMotion) 0f else 1f) }
    val settleOffset = remember(cloth.id, reducedMotion) { Animatable(0f) }

    LaunchedEffect(cloth.id, reducedMotion) {
        if (reducedMotion) {
            fade.animateTo(1f, tween(220))
        } else {
            unroll.animateTo(1f, tween(durationMillis = 900))
            settleOffset.snapTo(6f)
            settleOffset.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
            )
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("susun_batik_finished_screen")
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val wideLandscape = maxWidth > maxHeight && maxHeight < 500.dp

        if (wideLandscape) {
            // Compact phone landscape: unrolling cloth on left, title & buttons on right
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BambooHangingCloth(
                    cloth = cloth,
                    clothBitmap = clothBitmap,
                    unrollFraction = unroll.value,
                    settleDp = settleOffset.value,
                    alpha = fade.value,
                    finished = true,
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight(0.86f)
                )
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FinishedClothTextAndButtons(
                        cloth = cloth,
                        reducedMotion = reducedMotion,
                        onViewCollection = onViewCollection,
                        onDone = onDone
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                BambooHangingCloth(
                    cloth = cloth,
                    clothBitmap = clothBitmap,
                    unrollFraction = unroll.value,
                    settleDp = settleOffset.value,
                    alpha = fade.value,
                    finished = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp)
                        .aspectRatio(1.45f)
                )
                FinishedClothTextAndButtons(
                    cloth = cloth,
                    reducedMotion = reducedMotion,
                    onViewCollection = onViewCollection,
                    onDone = onDone
                )
            }
        }
    }
}

@Composable
private fun FinishedClothTextAndButtons(
    cloth: BatikClothSpec,
    reducedMotion: Boolean,
    onViewCollection: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .batikClayPill(
                fillColor = SusunBatikPalette.CardCream,
                lipColor = SusunBatikPalette.CardLip,
                cornerRadius = 24.dp,
                lipHeight = 5.dp
            )
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 21.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = SusunBatikStrings.CLOTH_FINISHED,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = SusunBatikPalette.Ink,
            textAlign = TextAlign.Center
        )
        Text(
            text = cloth.displayName,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color(cloth.motif.baseColorArgb),
            textAlign = TextAlign.Center
        )
        Text(
            text = cloth.region,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = SusunBatikPalette.MutedInk,
            textAlign = TextAlign.Center
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BatikPillButton(
            text = SusunBatikStrings.BTN_VIEW_COLLECTION,
            onClick = onViewCollection,
            primary = true,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .weight(1f)
                .testTag("susun_batik_view_collection_btn")
        )
        BatikPillButton(
            text = SusunBatikStrings.BTN_DONE,
            onClick = onDone,
            primary = false,
            reducedMotion = reducedMotion,
            modifier = Modifier
                .weight(1f)
                .testTag("susun_batik_done_btn")
        )
    }
}

/**
 * Collection screen ("Koleksi Kain"): all 30 cloths hanging on bamboo racks.
 * Finished cloths display their real patterned cloth; unfinished cloths show
 * plain cream cloth with a faint pencil outline and "Belum dibuat".
 * Tap any cloth to inspect it large and play/weave it.
 */
@Composable
internal fun BatikCollectionScreen(
    finishedClothIds: Set<String>,
    artCache: SusunBatikArtCache,
    reducedMotion: Boolean,
    onBack: () -> Unit,
    onPlayCloth: (BatikClothSpec) -> Unit,
    inspectedClothId: String?,
    onInspect: (String?) -> Unit,
    /** Why "Main" is not offered for this cloth, or null when it is. */
    playBlockedReason: (BatikClothSpec) -> String?,
    modifier: Modifier = Modifier
) {
    val inspectedCloth = BatikClothCatalog.byId(inspectedClothId)

    // System Back closes the large cloth first.
    BackHandler(enabled = inspectedCloth != null) { onInspect(null) }

    Box(modifier = modifier.fillMaxSize().testTag("susun_batik_collection_screen")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top bar: round back button + "Koleksi Kain"
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BatikRoundBackButton(
                    onClick = {
                        if (inspectedCloth != null) onInspect(null) else onBack()
                    },
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("susun_batik_collection_back")
                )
                BatikClothTitlePill(title = SusunBatikStrings.COLLECTION_TITLE)
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 820.dp -> 4
                    maxWidth >= 560.dp -> 3
                    else -> 2
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(BatikClothCatalog.allCloths, key = { it.id }) { cloth ->
                        val isFinished = cloth.id in finishedClothIds
                        CollectionClothCard(
                            cloth = cloth,
                            finished = isFinished,
                            artCache = artCache,
                            onClick = { onInspect(cloth.id) }
                        )
                    }
                }
            }
        }

        // Large cloth inspection overlay when child taps any cloth
        inspectedCloth?.let { selected ->
            val isFinished = selected.id in finishedClothIds
            CollectionInspectOverlay(
                cloth = selected,
                finished = isFinished,
                artCache = artCache,
                reducedMotion = reducedMotion,
                playBlockedReason = playBlockedReason(selected),
                onPlay = {
                    onInspect(null)
                    onPlayCloth(selected)
                },
                onClose = { onInspect(null) }
            )
        }
    }
}

@Composable
private fun CollectionClothCard(
    cloth: BatikClothSpec,
    finished: Boolean,
    artCache: SusunBatikArtCache,
    onClick: () -> Unit
) {
    val clothBitmap by produceState<ImageBitmap?>(
        initialValue = if (finished) artCache.peekCloth(cloth.id, artCache.clothEdgePx(SusunBatikArtCache.CARD_CLOTH_DP)) else null,
        cloth.id,
        finished
    ) {
        value = if (finished) artCache.getOrLoadCloth(cloth, artCache.clothEdgePx(SusunBatikArtCache.CARD_CLOTH_DP)) else null
    }

    val cardCd = if (finished) {
        "${cloth.displayName}, dari ${cloth.region}. Sudah kamu buat."
    } else {
        "${cloth.displayName}, ${SusunBatikStrings.UNFINISHED_CLOTH}."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("susun_batik_cloth_${cloth.id}")
            .batikClayPill(
                fillColor = SusunBatikPalette.CardCream,
                lipColor = SusunBatikPalette.CardLip,
                cornerRadius = 20.dp,
                lipHeight = 4.dp
            )
            .batikFocusRing(20.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = cardCd }
            .padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        BambooHangingCloth(
            cloth = cloth,
            clothBitmap = clothBitmap,
            unrollFraction = 1f,
            settleDp = 0f,
            alpha = 1f,
            finished = finished,
            compactRod = true,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.42f)
        )
        FitText(
            text = if (finished) cloth.displayName else SusunBatikStrings.UNFINISHED_CLOTH,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = if (finished) SusunBatikPalette.Ink else SusunBatikPalette.MutedInk,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CollectionInspectOverlay(
    cloth: BatikClothSpec,
    finished: Boolean,
    artCache: SusunBatikArtCache,
    reducedMotion: Boolean,
    playBlockedReason: String?,
    onPlay: () -> Unit,
    onClose: () -> Unit
) {
    val clothBitmap by produceState<ImageBitmap?>(
        initialValue = if (finished) artCache.peekCloth(cloth.id, artCache.clothEdgePx(SusunBatikArtCache.INSPECT_CLOTH_DP)) else null,
        cloth.id,
        finished
    ) {
        value = if (finished) artCache.getOrLoadCloth(cloth, artCache.clothEdgePx(SusunBatikArtCache.INSPECT_CLOTH_DP)) else null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SusunBatikPalette.Ink.copy(alpha = 0.56f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .batikClayPill(
                    fillColor = SusunBatikPalette.WarmCream,
                    lipColor = SusunBatikPalette.CardLip,
                    cornerRadius = 26.dp,
                    lipHeight = 6.dp
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BambooHangingCloth(
                cloth = cloth,
                clothBitmap = clothBitmap,
                unrollFraction = 1f,
                settleDp = 0f,
                alpha = 1f,
                finished = finished,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.48f)
            )
            Text(
                text = cloth.displayName,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = SusunBatikPalette.Ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (finished) cloth.region else SusunBatikStrings.UNFINISHED_CLOTH,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = SusunBatikPalette.MutedInk,
                textAlign = TextAlign.Center
            )
            if (playBlockedReason != null) {
                Text(
                    text = playBlockedReason,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = SusunBatikPalette.Ink,
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (playBlockedReason == null) {
                    BatikPillButton(
                        text = SusunBatikStrings.BTN_PLAY,
                        onClick = onPlay,
                        primary = true,
                        reducedMotion = reducedMotion,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("susun_batik_inspect_play_btn")
                    )
                }
                BatikPillButton(
                    text = SusunBatikStrings.BTN_DONE,
                    onClick = onClose,
                    primary = false,
                    reducedMotion = reducedMotion,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("susun_batik_inspect_close_btn")
                )
            }
        }
    }
}

/**
 * Renders a batik cloth hanging cleanly from a handcrafted bamboo rack with bamboo nodes,
 * top/bottom wooden hems, and unroll progress (for Cloth Finished animation).
 */
@Composable
internal fun BambooHangingCloth(
    cloth: BatikClothSpec,
    clothBitmap: ImageBitmap?,
    unrollFraction: Float,
    settleDp: Float,
    alpha: Float,
    finished: Boolean,
    modifier: Modifier = Modifier,
    compactRod: Boolean = false
) {
    Canvas(
        modifier = modifier
            .graphicsLayer {
                this.alpha = alpha
                translationY = settleDp * density
            }
            .clip(RoundedCornerShape(10.dp))
    ) {
        val rodH = (if (compactRod) 9.dp else 14.dp).toPx()
        val rodTop = (if (compactRod) 3.dp else 6.dp).toPx()
        val clothInset = (if (compactRod) 8.dp else 16.dp).toPx()
        val clothW = (size.width - clothInset * 2f).coerceAtLeast(16f)
        val clothTop = rodTop + rodH * 0.72f
        val maxClothH = (size.height - clothTop - 6.dp.toPx()).coerceAtLeast(16f)
        val currentClothH = (maxClothH * unrollFraction.coerceIn(0.05f, 1f)).coerceAtLeast(8f)

        // 1. Soft drop shadow behind hanging cloth
        drawRoundRect(
            color = SusunBatikPalette.SoftShadow,
            topLeft = Offset(clothInset + 2.dp.toPx(), clothTop + 4.dp.toPx()),
            size = Size(clothW, currentClothH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )

        // 2. Cloth body (real recoloured cloth bitmap if finished, cream cotton + pencil motif if unfinished)
        if (finished && clothBitmap != null) {
            val visibleSrcH = (clothBitmap.height * unrollFraction.coerceIn(0.05f, 1f))
                .roundToInt()
                .coerceIn(1, clothBitmap.height)
            clipRect(
                left = clothInset,
                top = clothTop,
                right = clothInset + clothW,
                bottom = clothTop + currentClothH
            ) {
                drawImage(
                    image = clothBitmap,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(clothBitmap.width, visibleSrcH),
                    dstOffset = IntOffset(clothInset.roundToInt(), clothTop.roundToInt()),
                    dstSize = IntSize(clothW.roundToInt(), currentClothH.roundToInt())
                )
            }
        } else {
            drawRoundRect(
                color = SusunBatikPalette.UnfinishedClothCream,
                topLeft = Offset(clothInset, clothTop),
                size = Size(clothW, currentClothH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
            )
            // Faint pencil outline of the motif on unfinished cream cloth
            clipRect(
                left = clothInset,
                top = clothTop,
                right = clothInset + clothW,
                bottom = clothTop + currentClothH
            ) {
                drawContext.canvas.save()
                drawContext.canvas.translate(clothInset, clothTop)
                drawUnfinishedClothMotifInset(
                    motif = cloth.motif,
                    width = clothW,
                    height = currentClothH
                )
                drawContext.canvas.restore()
            }
            drawRoundRect(
                color = SusunBatikPalette.UnfinishedClothEdge,
                topLeft = Offset(clothInset, clothTop),
                size = Size(clothW, currentClothH),
                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }

        // Subtle shadow directly under the bamboo rod where the cloth drapes over it
        drawRect(
            color = SusunBatikPalette.SoftShadow,
            topLeft = Offset(clothInset, clothTop),
            size = Size(clothW, (if (compactRod) 4.dp else 7.dp).toPx())
        )

        // Rolled bottom scroll cylinder while still unrolling
        if (unrollFraction < 0.98f) {
            val rollH = (12.dp.toPx() * (1f - unrollFraction * 0.45f)).coerceAtLeast(5.dp.toPx())
            drawRoundRect(
                color = SusunBatikPalette.CardLip,
                topLeft = Offset(clothInset - 2.dp.toPx(), clothTop + currentClothH - rollH * 0.5f),
                size = Size(clothW + 4.dp.toPx(), rollH),
                cornerRadius = CornerRadius(rollH / 2f, rollH / 2f)
            )
        }

        // 3. Handcrafted bamboo rack rod across the top
        val rodCorner = CornerRadius(rodH / 2f, rodH / 2f)
        drawRoundRect(
            color = SusunBatikPalette.SoftShadow,
            topLeft = Offset(0f, rodTop + 2.5.dp.toPx()),
            size = Size(size.width, rodH),
            cornerRadius = rodCorner
        )
        drawRoundRect(
            color = SusunBatikPalette.BambooLip,
            topLeft = Offset(0f, rodTop + 1.5.dp.toPx()),
            size = Size(size.width, rodH),
            cornerRadius = rodCorner
        )
        drawRoundRect(
            color = SusunBatikPalette.BambooBody,
            topLeft = Offset(0f, rodTop),
            size = Size(size.width, rodH * 0.86f),
            cornerRadius = rodCorner
        )
        // Gloss highlight along upper bamboo rod
        drawRoundRect(
            color = SusunBatikPalette.BambooHighlight.copy(alpha = 0.72f),
            topLeft = Offset(rodH * 0.6f, rodTop + rodH * 0.16f),
            size = Size((size.width - rodH * 1.2f).coerceAtLeast(4f), rodH * 0.24f),
            cornerRadius = CornerRadius(rodH * 0.12f, rodH * 0.12f)
        )
        // Authentic bamboo node rings
        for (frac in floatArrayOf(0.24f, 0.52f, 0.78f)) {
            val nx = size.width * frac
            drawLine(
                color = SusunBatikPalette.BambooNode,
                start = Offset(nx, rodTop),
                end = Offset(nx, rodTop + rodH),
                strokeWidth = (if (compactRod) 1.4.dp else 2.dp).toPx()
            )
        }
    }
}

private fun DrawScope.drawUnfinishedClothMotifInset(
    motif: BatikMotif,
    width: Float,
    height: Float
) {
    // Delegate to drawUnfinishedMotifPencil centered in (0..width, 0..height)
    val padX = width * 0.12f
    val padY = height * 0.10f
    val cx = width * 0.5f
    val cy = height * 0.5f
    val scaleX = ((width - padX * 2f) / size.width.coerceAtLeast(1f)).coerceAtMost(1f)
    val scaleY = ((height - padY * 2f) / size.height.coerceAtLeast(1f)).coerceAtMost(1f)
    val scale = minOf(scaleX, scaleY)
    withTransform({
        translate(left = cx - size.width * 0.5f * scale, top = cy - size.height * 0.5f * scale)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        drawUnfinishedMotifPencil(motif)
    }
}
