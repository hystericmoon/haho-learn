package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.StoryCatalog
import com.example.data.StoryItem
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.clayGlassSurface
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.InkMuted

private fun accentPair(key: String): Pair<Color, Color> = when (key) {
    "mint" -> ClayMintTint to ClayMintTintLip
    "sky" -> ClaySkyTint to ClaySkyTintLip
    "peach" -> ClayCoralTint to ClayCoralTintLip
    "lavender" -> ClayLavenderTint to ClayLavenderTintLip
    else -> ClaySunnyTint to ClaySunnyTintLip
}

/**
 * Pojok Cerita: Interactive, animated, child-filtered storybook corner for Sirah, Sahabat,
 * and Salaf/Ulama stories. 100% inanimate Clay+Glass illustrations with tap-to-interact props.
 */
@Composable
fun StoryCornerScreen(
    readStoryIds: Set<String>,
    onExit: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeech: () -> Unit,
    onStoryCompleted: (String) -> Unit,
    modifier: Modifier = Modifier,
    storiesOverride: List<StoryItem>? = null
) {
    val context = LocalContext.current
    val stories = remember(storiesOverride, context) {
        storiesOverride ?: StoryCatalog.loadStories(context)
    }

    var selectedCategory by rememberSaveable { mutableStateOf("all") }
    var activeStoryId by rememberSaveable { mutableStateOf<String?>(null) }
    var pageIndex by rememberSaveable { mutableIntStateOf(0) }
    var showingHikmah by rememberSaveable { mutableStateOf(false) }

    val activeStory = stories.firstOrNull { it.id == activeStoryId }

    BackHandler {
        onStopSpeech()
        if (activeStory != null) {
            activeStoryId = null
            pageIndex = 0
            showingHikmah = false
        } else {
            onExit()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (activeStory == null) {
            StoryLibraryView(
                stories = stories,
                readStoryIds = readStoryIds,
                selectedCategory = selectedCategory,
                onSelectCategory = { selectedCategory = it },
                onOpenStory = { story ->
                    onStopSpeech()
                    activeStoryId = story.id
                    pageIndex = 0
                    showingHikmah = false
                },
                onExit = {
                    onStopSpeech()
                    onExit()
                }
            )
        } else {
            StoryReaderView(
                story = activeStory,
                pageIndex = pageIndex,
                showingHikmah = showingHikmah,
                onBackToLibrary = {
                    onStopSpeech()
                    activeStoryId = null
                    pageIndex = 0
                    showingHikmah = false
                },
                onSpeakText = onSpeakText,
                onPrev = {
                    onStopSpeech()
                    if (showingHikmah) {
                        showingHikmah = false
                    } else if (pageIndex > 0) {
                        pageIndex--
                    }
                },
                onNext = {
                    onStopSpeech()
                    if (pageIndex < activeStory.pages.lastIndex) {
                        pageIndex++
                    } else {
                        showingHikmah = true
                        onStoryCompleted(activeStory.id)
                    }
                },
                onFinish = {
                    onStopSpeech()
                    activeStoryId = null
                    pageIndex = 0
                    showingHikmah = false
                }
            )
        }
    }
}

@Composable
private fun StoryLibraryView(
    stories: List<StoryItem>,
    readStoryIds: Set<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    onOpenStory: (StoryItem) -> Unit,
    onExit: () -> Unit
) {
    val categories = listOf(
        "all" to "Semua",
        "sirah" to "Sirah",
        "sahabat" to "Sahabat",
        "ulama" to "Ulama"
    )
    val filtered = remember(stories, selectedCategory) {
        if (selectedCategory == "all") stories else stories.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("story_corner_library"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali",
                onClick = onExit
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pojok Cerita",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = "Kisah teladan pilihan untuk anak",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            ClayGlassPill(
                text = "${readStoryIds.size}/${stories.size}",
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                textColor = ClayCocoa,
                icon = Icons.Rounded.Star
            )
        }

        // Category filter pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.forEach { (id, label) ->
                val active = id == selectedCategory
                ClayGlassButton(
                    text = label,
                    onClick = { onSelectCategory(id) },
                    fillColor = if (active) ClaySunnyYellow else ClayGlassWhite,
                    lipColor = if (active) ClaySunnyLip else ClayCardLip,
                    textColor = ClayCocoa,
                    height = 48.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("story_filter_$id")
                )
            }
        }

        // Story list
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            filtered.forEach { story ->
                val (fill, lip) = accentPair(story.accentKey)
                val isRead = story.id in readStoryIds
                ClayGlassCard(
                    fillColor = fill,
                    lipColor = lip,
                    cornerRadius = 24.dp,
                    lipHeight = 4.dp,
                    contentPadding = PaddingValues(16.dp),
                    onClick = { onOpenStory(story) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("story_card_${story.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clayGlassSurface(
                                    fillColor = ClayGlassWhite,
                                    lipColor = lip,
                                    cornerRadius = 16.dp,
                                    lipHeight = 3.dp
                                )
                        ) {
                            Icon(
                                imageVector = if (isRead) Icons.Rounded.CheckCircle else Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = if (isRead) ForestTeal else ClayCocoa,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = story.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${story.categoryLabel} · ${story.readingMinutes}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkMuted
                                )
                                if (isRead) {
                                    Text(
                                        text = "Sudah Dibaca",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ForestTeal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun StoryReaderView(
    story: StoryItem,
    pageIndex: Int,
    showingHikmah: Boolean,
    onBackToLibrary: () -> Unit,
    onSpeakText: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit
) {
    val (accentFill, accentLip) = accentPair(story.accentKey)
    val page = story.pages.getOrNull(pageIndex) ?: story.pages.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("story_corner_reader"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali ke daftar cerita",
                onClick = onBackToLibrary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = story.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() }
                )
                Text(
                    text = if (showingHikmah) "Hikmah Hari Ini" else "Halaman ${pageIndex + 1} dari ${story.pages.size}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            }
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Bacakan halaman ini",
                onClick = {
                    val spoken = if (showingHikmah) "Hikmah hari ini. ${story.hikmah}" else page.text
                    onSpeakText(spoken)
                },
                modifier = Modifier.testTag("story_speak_btn")
            )
        }

        if (showingHikmah) {
            ClayGlassCard(
                fillColor = accentFill,
                lipColor = accentLip,
                cornerRadius = 28.dp,
                lipHeight = 6.dp,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .testTag("story_hikmah_card")
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = ClayCocoa,
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = "Hikmah Hari Ini",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = story.hikmah,
                        style = MaterialTheme.typography.titleMedium,
                        color = ClayCocoa,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ClayGlassWhite.copy(alpha = 0.8f))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Sumber: ${story.source}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    ClayGlassButton(
                        text = "Selesai & Kembali (+1 Bintang)",
                        onClick = onFinish,
                        fillColor = ClaySunnyYellow,
                        lipColor = ClaySunnyLip,
                        textColor = ClayCocoa,
                        height = 54.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            androidx.compose.foundation.layout.BoxWithConstraints(
                modifier = Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxWidth()
            ) {
                val useSideBySide = maxWidth >= 600.dp
                if (useSideBySide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        StorySceneCard(
                            theme = page.sceneTheme,
                            caption = page.caption,
                            props = page.props,
                            modifier = Modifier.weight(1f)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ClayGlassCard(
                                fillColor = ClayGlassWhite,
                                lipColor = ClayCardLip,
                                cornerRadius = 24.dp,
                                lipHeight = 4.dp,
                                contentPadding = PaddingValues(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = page.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = ClayCocoa
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                story.pages.indices.forEach { idx ->
                                    val current = idx == pageIndex
                                    Box(
                                        modifier = Modifier
                                            .size(if (current) 12.dp else 8.dp)
                                            .clip(CircleShape)
                                            .background(if (current) ClayCocoa else ClayCardLip)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClayGlassButton(
                                    text = "Sebelumnya",
                                    onClick = onPrev,
                                    enabled = pageIndex > 0,
                                    fillColor = ClayGlassWhite,
                                    lipColor = ClayCardLip,
                                    textColor = ClayCocoa,
                                    height = 50.dp,
                                    modifier = Modifier.weight(1f)
                                )
                                ClayGlassButton(
                                    text = if (pageIndex == story.pages.lastIndex) "Lihat Hikmah" else "Lanjut",
                                    onClick = onNext,
                                    fillColor = ClaySunnyYellow,
                                    lipColor = ClaySunnyLip,
                                    textColor = ClayCocoa,
                                    height = 50.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("story_next_btn")
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StorySceneCard(
                            theme = page.sceneTheme,
                            caption = page.caption,
                            props = page.props,
                            modifier = Modifier.widthIn(max = 680.dp)
                        )
                        ClayGlassCard(
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            cornerRadius = 24.dp,
                            lipHeight = 4.dp,
                            contentPadding = PaddingValues(20.dp),
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth()
                        ) {
                            Text(
                                text = page.text,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ClayCocoa
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            story.pages.indices.forEach { idx ->
                                val current = idx == pageIndex
                                Box(
                                    modifier = Modifier
                                        .size(if (current) 12.dp else 8.dp)
                                        .clip(CircleShape)
                                        .background(if (current) ClayCocoa else ClayCardLip)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClayGlassButton(
                                text = "Sebelumnya",
                                onClick = onPrev,
                                enabled = pageIndex > 0,
                                fillColor = ClayGlassWhite,
                                lipColor = ClayCardLip,
                                textColor = ClayCocoa,
                                height = 52.dp,
                                modifier = Modifier.weight(1f)
                            )
                            ClayGlassButton(
                                text = if (pageIndex == story.pages.lastIndex) "Lihat Hikmah" else "Lanjut",
                                onClick = onNext,
                                fillColor = ClaySunnyYellow,
                                lipColor = ClaySunnyLip,
                                textColor = ClayCocoa,
                                height = 52.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("story_next_btn")
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}
