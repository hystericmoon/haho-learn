package com.example.ui.screens

import com.example.ui.components.isScreenTooShortForText
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.height
import com.example.ui.components.isScreenTooTightForText
import com.example.ui.components.FitText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.PaperStamp
import com.example.data.ScrapbookCatalog
import com.example.data.ScrapbookPlacement
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.HahoIconButton
import com.example.ui.components.NusantaraStickerArtwork
import com.example.ui.components.rememberPicture
import com.example.ui.components.scrapbookSceneDrawableRes
import com.example.ui.components.stickerDrawableRes
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCocoaLip
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassRim
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import kotlin.math.roundToInt

/**
 * Interactive Nusantara Sticker Board ("Papan Stiker").
 * Kids pick an illustrated Indonesian landscape and place their earned die-cut stickers on it.
 */
@Composable
fun ScrapbookScreen(
    totalStars: Int,
    selectedSceneId: String,
    placements: List<ScrapbookPlacement>,
    onSelectScene: (String) -> Unit,
    onUpdatePlacements: (List<ScrapbookPlacement>) -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onExit)

    val unlocked = remember(totalStars) { ScrapbookCatalog.unlockedStamps(totalStars) }
    var selectedStampId by remember(unlocked) {
        mutableStateOf(unlocked.firstOrNull()?.id ?: "perahu_origami")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("scrapbook_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 940.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Crisp single-row Clay + Glass Top Bar
            val tools: @Composable () -> Unit = {
                ClayGlassPill(
                    text = "$totalStars",
                    fillColor = ClaySunnyYellow,
                    lipColor = ClaySunnyLip,
                    textColor = ClayCocoa,
                    icon = Icons.Rounded.Star,
                    iconTint = ClayCocoa
                )
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Hapus stiker terakhir",
                    onClick = {
                        if (placements.isNotEmpty()) onUpdatePlacements(placements.dropLast(1))
                    },
                    fillColor = ClayMintTint,
                    iconTint = ClayCocoa,
                    enabled = placements.isNotEmpty()
                )
                HahoIconButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = "Bersihkan semua stiker",
                    onClick = { onUpdatePlacements(emptyList()) },
                    fillColor = ClayCoralTint,
                    iconTint = ClayCocoa,
                    enabled = placements.isNotEmpty()
                )
            }
            // With large text the star count and the two tools get a line of their own.
            val toolsBelow = isScreenTooTightForText(360.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HahoIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali ke Karyaku",
                    onClick = onExit,
                    fillColor = ClayCocoa,
                    iconTint = SurfaceWhite,
                    modifier = Modifier.testTag("scrapbook_back")
                )
                val titleModifier = Modifier.weight(1f)
                FitText(
                    text = "Papan Stiker",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    modifier = titleModifier
                )
                if (!toolsBelow) tools()
            }
            if (toolsBelow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) { tools() }
            }

            // Large text on a short screen: everything under the title scrolls, and the board keeps
            // a size a child can still tap.
            val scrolls = isScreenTooShortForText(500.dp)
            val page: @Composable ColumnScope.(Modifier) -> Unit = { canvasModifier ->
                // Clear 1-line helper instruction
                FitText(
                    text = "${unlocked.size}/${ScrapbookCatalog.stamps.size} stiker terbuka · Pilih latar & stiker, lalu ketuk gambar!",
                    style = MaterialTheme.typography.labelMedium,
                    color = ClayCocoa.copy(alpha = 0.72f),
                    maxLines = 2,
                    overflow = TextOverflow.Clip
                )

                // Scene backdrop switcher pills (bouncy clay-glass capsules!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScrapbookCatalog.scenes.forEach { scene ->
                        val active = scene.id == selectedSceneId
                        ClayGlassButton(
                            text = scene.title,
                            onClick = { onSelectScene(scene.id) },
                            fillColor = if (active) ClayCocoa else ClayGlassWhite,
                            lipColor = if (active) ClayCocoaLip else ClayCardLip,
                            textColor = if (active) SurfaceWhite else ClayCocoa,
                            height = 48.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            modifier = Modifier
                                .widthIn(min = 68.dp)
                                .testTag("scrapbook_scene_${scene.id}")
                        )
                    }
                }

                // Illustrated Interactive Nusantara Scene Canvas framed in soft frosted glass
                BoxWithConstraints(
                    modifier = canvasModifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .border(2.5.dp, ClayGlassRim, RoundedCornerShape(26.dp))
                        .pointerInput(selectedStampId, placements) {
                            detectTapGestures { tap ->
                                val fx = (tap.x / size.width.coerceAtLeast(1)).coerceIn(0.10f, 0.90f)
                                val fy = (tap.y / size.height.coerceAtLeast(1)).coerceIn(0.12f, 0.88f)
                                val updated = (placements + ScrapbookPlacement(selectedStampId, fx, fy)).takeLast(24)
                                onUpdatePlacements(updated)
                            }
                        }
                        .semantics {
                            contentDescription = "Papan stiker Nusantara. Ketuk gambar untuk menempel stiker."
                        }
                        .testTag("scrapbook_canvas")
                ) {
                    val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                    val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                    val stickerSize = if (maxWidth >= 560.dp) 82.dp else 66.dp
                    val stickerSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { stickerSize.toPx() }

                    Image(
                        painter = rememberPicture(id = scrapbookSceneDrawableRes(selectedSceneId)),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Placed die-cut illustrated stickers
                    placements.forEach { p ->
                        val leftPx = (p.xFraction * canvasW - stickerSizePx / 2f).roundToInt()
                        val topPx = (p.yFraction * canvasH - stickerSizePx / 2f).roundToInt()
                        Image(
                            painter = rememberPicture(id = stickerDrawableRes(p.stampId)),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .offset { IntOffset(leftPx, topPx) }
                                .size(stickerSize)
                        )
                    }

                    // Helpful floating guide when canvas is empty
                    if (placements.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(14.dp)
                                .clayGlassSurface(
                                    fillColor = ClayGlassWhite,
                                    lipColor = ClayCardLip,
                                    cornerRadius = 999.dp,
                                    lipHeight = 2.dp
                                )
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = ClayCocoa,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Ketuk gambar untuk menempel stiker!",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa
                            )
                        }
                    }
                }

                // Frosted-glass die-cut illustrated sticker tray
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clayGlassSurface(
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            cornerRadius = 24.dp,
                            lipHeight = 4.dp
                        )
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ScrapbookCatalog.stamps.forEach { stamp ->
                        val isUnlocked = totalStars >= stamp.requiredStars
                        val isSelected = isUnlocked && stamp.id == selectedStampId
                        StampTrayItem(
                            stamp = stamp,
                            unlocked = isUnlocked,
                            selected = isSelected,
                            onClick = { if (isUnlocked) selectedStampId = stamp.id }
                        )
                    }
                }
            }
            if (scrolls) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) { page(Modifier.height(300.dp)) }
            } else {
                page(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StampTrayItem(
    stamp: PaperStamp,
    unlocked: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg = when {
        !unlocked -> PaperWarm
        selected -> ClaySunnyTint
        else -> SurfaceWhite
    }
    val lip = when {
        !unlocked -> ClayCardLip.copy(alpha = 0.7f)
        selected -> ClaySunnyLip
        else -> ClayCardLip
    }
    ClayGlassCard(
        fillColor = bg,
        lipColor = lip,
        cornerRadius = 18.dp,
        lipHeight = if (selected) 4.dp else 2.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        onClick = if (unlocked) onClick else null,
        modifier = Modifier
            .widthIn(min = 84.dp)
            .heightIn(min = 84.dp)
            .testTag("stamp_${stamp.id}")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NusantaraStickerArtwork(
                stickerId = stamp.id,
                unlocked = unlocked,
                contentDescription = if (unlocked) stamp.label else "Terkunci, butuh ${stamp.requiredStars} bintang",
                size = 46.dp
            )
            FitText(
                text = if (unlocked) stamp.label else "${stamp.requiredStars} ★",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) ClayCocoa else InkPurpleMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
