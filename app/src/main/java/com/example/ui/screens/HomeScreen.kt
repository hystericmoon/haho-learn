package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdventureStop
import com.example.data.PhonicsMode
import com.example.data.SubjectKey
import com.example.data.local.PortfolioEntryEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumElement
import com.example.data.model.CurriculumTopic
import com.example.data.update.UpdateCheckResult
import com.example.ui.HomeUiState
import com.example.ui.UpcomingTopicItem
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import com.example.ui.components.ChildProfileDialog
import com.example.ui.components.FiveColorStripe
import com.example.ui.components.HahoBrandMark
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoTabletTypography
import com.example.ui.components.HahoLayout
import com.example.ui.components.PaperBuddy
import com.example.ui.components.PaperCraftBuddy
import com.example.ui.components.crayonTextureOverlay
import com.example.ui.components.hahoLayout
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BlushPeach
import com.example.ui.theme.BorderWarm
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.CanvasCream
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.DeepBerry
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SunnyYellow
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral
import androidx.compose.material.icons.rounded.Map
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role

private data class TopicCardEntry(
    val topic: CurriculumTopic,
    val elementId: String,
    val elementName: String,
    val accentColor: Color
)

@Composable
fun HomeScreen(
    state: HomeUiState,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onChangeGrade: () -> Unit,
    onOpenParentArea: () -> Unit,
    onSelectSubject: (SubjectKey) -> Unit,
    onSelectElement: (String?) -> Unit,
    onToggleShowAllFase: (Boolean) -> Unit,
    onStartTopic: (CurriculumTopic, String, String) -> Unit,
    onStartAdventureStop: (AdventureStop) -> Unit,
    onSpeakAdventureStory: (List<String>) -> Unit,
    onStartSpacedReview: () -> Unit,
    onStartDailyMission: () -> Unit = {},
    onStartMistakeReview: () -> Unit = {},
    onOpenFlashcards: () -> Unit = {},
    onOpenTracing: () -> Unit = {},
    onOpenSpeaking: () -> Unit = {},
    onOpenScrapbook: () -> Unit = {},
    onOpenCoPlay: () -> Unit = {},
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit = {},
    onOpenPhonicsStudio: (PhonicsMode) -> Unit,
    onSwitchChild: (Long) -> Unit,
    onCreateChild: (String, Int, String, String, PaperBuddy) -> Unit,
    onDeleteChild: (Long) -> Unit,
    onSelectPaperBuddy: (PaperBuddy) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val curriculum = state.curriculum
    val elements = curriculum?.elements.orEmpty()

    val faseTopicEntries = elements.flatMap { element ->
        val accent = elementAccentColor(element.id)
        element.topics.map { topic ->
            TopicCardEntry(
                topic = topic,
                elementId = element.id,
                elementName = element.name,
                accentColor = accent
            )
        }
    }

    val isAllAgesSubject = state.activeSubject == SubjectKey.BAINA_YADAIK
    val hasExactGradeTopics = faseTopicEntries.any { it.topic.kelas == state.selectedKelas }
    val hasOtherGradeInFase = !isAllAgesSubject && faseTopicEntries.any { it.topic.kelas != state.selectedKelas }

    val allTopicEntries = if (isAllAgesSubject || state.showAllFaseTopics || !hasExactGradeTopics) {
        faseTopicEntries
    } else {
        faseTopicEntries.filter { it.topic.kelas == state.selectedKelas }
    }

    val visibleElements = remember(elements, allTopicEntries) {
        val visibleIds = allTopicEntries.map { it.elementId }.toSet()
        elements.filter { it.id in visibleIds }
    }

    val visibleEntries = if (state.selectedElementId == null) {
        allTopicEntries
    } else {
        allTopicEntries.filter { it.elementId == state.selectedElementId }
    }

    val completedInSubject = allTopicEntries.count { entry ->
        (state.progressByTopic[entry.topic.id]?.starsEarned ?: 0) >= 1
    }
    val subjectProgress = if (allTopicEntries.isNotEmpty()) {
        completedInSubject.toFloat() / allTopicEntries.size
    } else 0f

    val recommendedResumeEntry = remember(allTopicEntries, state.progressByTopic, state.selectedKelas) {
        allTopicEntries.firstOrNull { entry ->
            entry.topic.kelas == state.selectedKelas &&
                (state.progressByTopic[entry.topic.id]?.starsEarned ?: 0) == 0
        } ?: allTopicEntries.firstOrNull { entry ->
            (state.progressByTopic[entry.topic.id]?.starsEarned ?: 0) == 0
        } ?: allTopicEntries.firstOrNull()
    }

    val unlockedStickers = state.progressByTopic.values
        .mapNotNull { it.stickerTitle }
        .distinct()

    val availableSubjects = remember(
        state.activeFase, state.paiParentApproved, state.arabicEnabled, state.schoolType, state.bainaYadaikEnabled
    ) {
        SubjectKey.availableFor(
            state.activeFase, state.paiParentApproved, state.arabicEnabled, state.schoolType, state.bainaYadaikEnabled
        )
    }

    val hasAppUpdate = state.updateStatus is UpdateCheckResult.AppUpdateAvailable
    var mobileTab by rememberSaveable { mutableIntStateOf(0) }
    var useAdventureMode by rememberSaveable { mutableStateOf(true) }
    var showProfileDialog by remember { mutableStateOf(false) }

    if (showProfileDialog) {
        ChildProfileDialog(
            profiles = state.childProfiles,
            activeChildId = state.activeChildId,
            activePaperBuddy = state.activePaperBuddy,
            onDismiss = { showProfileDialog = false },
            onSwitchChild = onSwitchChild,
            onCreateChild = onCreateChild,
            onDeleteChild = onDeleteChild,
            onSelectPaperBuddy = onSelectPaperBuddy
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .notebookDotBackground()
    ) {
        val windowLayout = hahoLayout(maxWidth, maxHeight)
        // Sidebar only on wide windows that are not portrait tablets: portrait tablets get the
        // same bottom-nav hub as phones and 7" tablets, so the mission column uses the full width.
        val isTabletLandscape = maxWidth >= 720.dp && windowLayout != HahoLayout.TABLET_PORTRAIT
        // Short screens (phone landscape): the mission hero collapses into one "Lanjut misi" bar.
        val shortScreen = maxHeight < 480.dp

        HahoTabletTypography(windowLayout) {
        if (isTabletLandscape) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .notebookDotBackground(ruledLines = false)
            ) {
                // Crisp MY STELLA / Chicago Montessori white top navbar + 5-color stripe
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        HahoBrandMark(
                            iconSize = 28.dp,
                            titleStyle = MaterialTheme.typography.headlineSmall
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Periwinkle active child switcher pill
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(PeriwinkleBlue, CircleShape)
                                    .clickable { showProfileDialog = true }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("tablet_profile_switcher"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.People,
                                    contentDescription = null,
                                    tint = SurfaceWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${state.activeChildName} · Kelas ${state.selectedKelas}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SurfaceWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Marigold stars badge
                            HahoStickerBadge(
                                text = "${state.totalStars} Bintang",
                                fillColor = MarigoldAmber,
                                icon = Icons.Rounded.Star,
                                iconTint = InkNavy,
                                textColor = InkNavy
                            )

                            // Tappable grade switcher pill
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(CanvasCream, CircleShape)
                                    .border(HahoTokens.OutlineThin, BorderWarm, CircleShape)
                                    .clickable(onClick = onChangeGrade)
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("change_grade_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = stringResource(R.string.home_change_grade),
                                    tint = InkNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Kelas",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkNavy
                                )
                            }
                        }

                        // Sharp solid Jet Black Parent Area pill (Chicago Montessori / Limbus style)
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(InkBlack, CircleShape)
                                .clickable(onClick = onOpenParentArea)
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .testTag("open_parent_area_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (hasAppUpdate) "Area Orang Tua · Baru" else "Area Orang Tua",
                                style = MaterialTheme.typography.labelLarge,
                                color = SurfaceWhite,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = if (hasAppUpdate) SunnyYellow else SurfaceWhite,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    FiveColorStripe()
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    RanselSidebar(
                        state = state,
                        availableSubjects = availableSubjects,
                        subjectProgress = subjectProgress,
                        completedCount = completedInSubject,
                        totalTopics = allTopicEntries.size,
                        unlockedStickers = unlockedStickers,
                        hasAppUpdate = hasAppUpdate,
                        onOpenProfileSwitcher = { showProfileDialog = true },
                        onChangeGrade = onChangeGrade,
                        onOpenParentArea = onOpenParentArea,
                        onOpenPhonicsStudio = onOpenPhonicsStudio,
                        onSelectSubject = { subj ->
                            onSelectSubject(subj)
                            useAdventureMode = false
                        },
                        modifier = Modifier
                            .width(268.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudyModeToggleRow(
                            useAdventureMode = useAdventureMode,
                            onSelectAdventure = { useAdventureMode = it }
                        )
                        if (useAdventureMode && state.adventureChapters.isNotEmpty()) {
                            AdventureMapView(
                                childName = state.activeChildName,
                                selectedKelas = state.selectedKelas,
                                activeFase = state.activeFase,
                                activeBuddy = state.activePaperBuddy,
                                chapters = state.adventureChapters,
                                dueReviewCount = state.dueReviewSkills.size,
                                onStartStop = onStartAdventureStop,
                                onSpeakStory = onSpeakAdventureStory,
                                onStartSpacedReview = onStartSpacedReview,
                                compactHero = shortScreen,
                                quickActionStrip = {
                                    DailyStudioQuickStrip(
                                        dailyMissionDone = state.dailyMissionCompletedToday,
                                        dailyStreakDays = state.dailyStreakDays,
                                        mistakeCount = state.mistakeCount,
                                        pinnedTopics = state.pinnedTopics,
                                        onStartDailyMission = onStartDailyMission,
                                        onStartMistakeReview = onStartMistakeReview,
                                        onOpenFlashcards = onOpenFlashcards,
                                        onOpenTracing = onOpenTracing,
                                        onOpenSpeaking = onOpenSpeaking,
                                        onOpenScrapbook = onOpenScrapbook,
                                        onOpenCoPlay = onOpenCoPlay,
                                        onLaunchPinnedTopic = onLaunchPinnedTopic
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            SubjectBoard(
                                state = state,
                                elements = visibleElements,
                                visibleEntries = visibleEntries,
                                hasGradeScopeToggle = hasExactGradeTopics && hasOtherGradeInFase,
                                decodeStrokes = decodeStrokes,
                                showHeader = true,
                                quickActionStrip = {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        DailyStudioQuickStrip(
                                            dailyMissionDone = state.dailyMissionCompletedToday,
                                            dailyStreakDays = state.dailyStreakDays,
                                            mistakeCount = state.mistakeCount,
                                            pinnedTopics = state.pinnedTopics,
                                            onStartDailyMission = onStartDailyMission,
                                            onStartMistakeReview = onStartMistakeReview,
                                            onOpenFlashcards = onOpenFlashcards,
                                            onOpenTracing = onOpenTracing,
                                            onOpenSpeaking = onOpenSpeaking,
                                            onOpenScrapbook = onOpenScrapbook,
                                            onOpenCoPlay = onOpenCoPlay,
                                            onLaunchPinnedTopic = onLaunchPinnedTopic
                                        )
                                        UlangPintarBanner(
                                            dueCount = state.dueReviewSkills.size,
                                            onStartSpacedReview = onStartSpacedReview
                                        )
                                        ContextualPhonicsBanner(
                                            subject = state.activeSubject,
                                            onOpenPhonics = onOpenPhonicsStudio
                                        )
                                    }
                                },
                                onSelectElement = onSelectElement,
                                onToggleShowAllFase = onToggleShowAllFase,
                                onStartTopic = onStartTopic,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else {
            // Return smoothly to Belajar tab on Android Back when viewing Mapel or Stiker
            BackHandler(enabled = mobileTab != 0) {
                mobileTab = 0
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                ) {
                    when (mobileTab) {
                        0 -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MobileStudyHeader(
                                    state = state,
                                    onOpenProfileSwitcher = { showProfileDialog = true },
                                    onChangeGrade = onChangeGrade,
                                    onOpenSubjectsTab = { mobileTab = 1 }
                                )

                                StudyModeToggleRow(
                                    useAdventureMode = useAdventureMode,
                                    onSelectAdventure = { useAdventureMode = it },
                                    modifier = Modifier.padding(horizontal = 14.dp)
                                )

                                if (useAdventureMode && state.adventureChapters.isNotEmpty()) {
                                    AdventureMapView(
                                        childName = state.activeChildName,
                                        selectedKelas = state.selectedKelas,
                                        activeFase = state.activeFase,
                                        activeBuddy = state.activePaperBuddy,
                                        chapters = state.adventureChapters,
                                        dueReviewCount = state.dueReviewSkills.size,
                                        onStartStop = onStartAdventureStop,
                                        onSpeakStory = onSpeakAdventureStory,
                                        onStartSpacedReview = onStartSpacedReview,
                                        compactHero = shortScreen,
                                        quickActionStrip = {
                                            DailyStudioQuickStrip(
                                                dailyMissionDone = state.dailyMissionCompletedToday,
                                                dailyStreakDays = state.dailyStreakDays,
                                                mistakeCount = state.mistakeCount,
                                                onStartDailyMission = onStartDailyMission,
                                                onStartMistakeReview = onStartMistakeReview,
                                                onOpenFlashcards = onOpenFlashcards
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 14.dp)
                                    )
                                } else {
                                    SubjectBoard(
                                        state = state,
                                        elements = visibleElements,
                                        visibleEntries = visibleEntries,
                                        hasGradeScopeToggle = hasExactGradeTopics && hasOtherGradeInFase,
                                        decodeStrokes = decodeStrokes,
                                        showHeader = false,
                                        quickActionStrip = {
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                DailyStudioQuickStrip(
                                                    dailyMissionDone = state.dailyMissionCompletedToday,
                                                    dailyStreakDays = state.dailyStreakDays,
                                                    mistakeCount = state.mistakeCount,
                                                    pinnedTopics = state.pinnedTopics,
                                                    onStartDailyMission = onStartDailyMission,
                                                    onStartMistakeReview = onStartMistakeReview,
                                                    onOpenFlashcards = onOpenFlashcards,
                                                    onOpenTracing = onOpenTracing,
                                                    onOpenSpeaking = onOpenSpeaking,
                                                    onOpenScrapbook = onOpenScrapbook,
                                                    onOpenCoPlay = onOpenCoPlay,
                                                    onLaunchPinnedTopic = onLaunchPinnedTopic
                                                )
                                                UlangPintarBanner(
                                                    dueCount = state.dueReviewSkills.size,
                                                    onStartSpacedReview = onStartSpacedReview
                                                )
                                                ContextualPhonicsBanner(
                                                    subject = state.activeSubject,
                                                    onOpenPhonics = onOpenPhonicsStudio
                                                )
                                            }
                                        },
                                        resumeHero = recommendedResumeEntry?.let { entry ->
                                            {
                                                ResumeLearningHeroCard(
                                                    subject = state.activeSubject,
                                                    topic = entry.topic,
                                                    elementName = entry.elementName,
                                                    isCompleted = (state.progressByTopic[entry.topic.id]?.starsEarned ?: 0) > 0,
                                                    subjectProgress = subjectProgress,
                                                    completedCount = completedInSubject,
                                                    totalTopics = allTopicEntries.size,
                                                    onResumeClick = {
                                                        onStartTopic(entry.topic, entry.elementId, entry.elementName)
                                                    }
                                                )
                                            }
                                        },
                                        onSelectElement = onSelectElement,
                                        onToggleShowAllFase = onToggleShowAllFase,
                                        onStartTopic = onStartTopic,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 14.dp)
                                    )
                                }
                            }
                        }

                        1 -> {
                            MobileSubjectGridHub(
                                state = state,
                                availableSubjects = availableSubjects,
                                onSelectSubjectAndOpen = { subject ->
                                    onSelectSubject(subject)
                                    useAdventureMode = false
                                    mobileTab = 0
                                },
                                onOpenPhonicsStudio = onOpenPhonicsStudio,
                                onChangeGrade = onChangeGrade
                            )
                        }

                        else -> {
                            MobileStickerAndPortfolioHub(
                                state = state,
                                unlockedStickerTitles = unlockedStickers.toSet(),
                                decodeStrokes = decodeStrokes,
                                onGoToSeniRupa = {
                                    onSelectSubject(SubjectKey.SENI)
                                    useAdventureMode = false
                                    mobileTab = 0
                                }
                            )
                        }
                    }
                }

                MobileBottomNavBar(
                    selectedTab = mobileTab,
                    hasUpdateBadge = hasAppUpdate,
                    onSelectTab = { mobileTab = it },
                    onOpenParentArea = onOpenParentArea
                )
            }
        }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .background(PastelButter, RoundedCornerShape(16.dp))
                    .border(2.dp, InkPurple, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("home_notice_banner")
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    color = InkPurple,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RanselSidebar(
    state: HomeUiState,
    availableSubjects: List<SubjectKey>,
    subjectProgress: Float,
    completedCount: Int,
    totalTopics: Int,
    unlockedStickers: List<String>,
    @Suppress("UNUSED_PARAMETER") hasAppUpdate: Boolean,
    @Suppress("UNUSED_PARAMETER") onOpenProfileSwitcher: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onChangeGrade: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onOpenParentArea: () -> Unit,
    onOpenPhonicsStudio: (PhonicsMode) -> Unit,
    onSelectSubject: (SubjectKey) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Bold Chicago Montessori color-blocked subject navigation list
        availableSubjects.forEach { subject ->
            val active = state.activeSubject == subject
            val accent = subjectAccentColor(subject)
            val onAccent = subjectOnAccentColor(subject)
            val fill = if (active) accent else SurfaceWhite
            val textColor = if (active) onAccent else InkNavy
            val subTextColor = if (active) onAccent.copy(alpha = 0.85f) else InkMuted

            HahoTile(
                fillColor = fill,
                borderColor = if (active) InkNavy else BorderWarm,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = if (active) HahoTokens.ShadowSmall else 1.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                onClick = { onSelectSubject(subject) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subject_tab_${subject.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(
                                if (active) SurfaceWhite else accent,
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = subjectIcon(subject),
                            contentDescription = null,
                            tint = if (active) InkNavy else onAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = subject.displayLabelFor(state.activeFase),
                            style = MaterialTheme.typography.titleMedium,
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subjectSubtitle(subject, state.activeFase),
                            style = MaterialTheme.typography.labelSmall,
                            color = subTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Extra Phonics Practice tile
        HahoTile(
            fillColor = ChartreuseLime,
            borderColor = InkNavy,
            cornerRadius = HahoTokens.RadiusMedium,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            onClick = { onOpenPhonicsStudio(PhonicsMode.INDONESIAN_SYLLABLES) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("tablet_phonics_studio_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(SurfaceWhite, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Hearing,
                        contentDescription = "Latihan Eja & Lafal",
                        tint = InkNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Latihan Eja & Lafal",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkNavy
                    )
                    Text(
                        text = "Eja kata & lafal Inggris",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkNavy.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // Clean Progress & Stickers card
        HahoTile(
            fillColor = SurfaceWhite,
            borderColor = BorderWarm,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = 1.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Capaian ${state.activeSubject.displayLabelFor(state.activeFase)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkNavy
                )
                HahoProgressBar(
                    progress = subjectProgress,
                    fillColor = PeriwinkleBlue,
                    label = "$completedCount/$totalTopics"
                )
                if (unlockedStickers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        unlockedStickers.take(6).forEachIndexed { idx, sticker ->
                            val chipColor = when (idx % 4) {
                                0 -> AquaPrimary
                                1 -> SunnyYellow
                                2 -> ChartreuseLime
                                else -> BlushPeach
                            }
                            HahoStickerBadge(
                                text = sticker,
                                fillColor = chipColor,
                                icon = Icons.Rounded.AutoAwesome,
                                textColor = InkNavy
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectBoard(
    state: HomeUiState,
    elements: List<CurriculumElement>,
    visibleEntries: List<TopicCardEntry>,
    hasGradeScopeToggle: Boolean,
    decodeStrokes: (String) -> List<CanvasStroke>,
    showHeader: Boolean,
    quickActionStrip: (@Composable () -> Unit)? = null,
    resumeHero: (@Composable () -> Unit)? = null,
    onSelectElement: (String?) -> Unit,
    onToggleShowAllFase: (Boolean) -> Unit,
    onStartTopic: (CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val showPortfolioGallery = state.activeSubject == SubjectKey.SENI

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            Column {
                Text(
                    text = when {
                        state.activeSubject == SubjectKey.BAINA_YADAIK -> "Al-Arabiyyah Baina Yadaik — Jilid 1 (Semua Usia)"
                        state.showAllFaseTopics -> "${state.activeSubject.displayLabelFor(state.activeFase)} — Semua Fase ${state.activeFase}"
                        else -> "${state.activeSubject.displayLabelFor(state.activeFase)} — Kelas ${state.selectedKelas}"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = InkPurple
                )
                state.curriculum?.source?.let { src ->
                    Text(
                        text = src.book,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurpleMuted
                    )
                }
            }
        }

        // Grade scope toggle + CP Element Filter Chips
        if (hasGradeScopeToggle || elements.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (hasGradeScopeToggle) {
                    ElementFilterChip(
                        label = if (state.showAllFaseTopics) {
                            "Semua Fase ${state.activeFase}"
                        } else {
                            "Khusus Kelas ${state.selectedKelas}"
                        },
                        selected = true,
                        selectedColor = if (state.showAllFaseTopics) PastelLilac else PastelMint,
                        onClick = { onToggleShowAllFase(!state.showAllFaseTopics) },
                        testTag = "grade_scope_toggle"
                    )
                }
                if (elements.size > 1) {
                    ElementFilterChip(
                        label = "Semua (${visibleEntries.size})",
                        selected = state.selectedElementId == null,
                        selectedColor = SunYellow,
                        onClick = { onSelectElement(null) },
                        testTag = "filter_all"
                    )
                    elements.forEach { elem ->
                        ElementFilterChip(
                            label = elem.name,
                            selected = state.selectedElementId == elem.id,
                            selectedColor = elementAccentColor(elem.id),
                            onClick = { onSelectElement(elem.id) },
                            testTag = "filter_${elem.id}"
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 250.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (quickActionStrip != null && state.selectedElementId == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    quickActionStrip()
                }
            }
            if (resumeHero != null && state.selectedElementId == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    resumeHero()
                }
            }
            items(visibleEntries, key = { it.topic.id }) { entry ->
                val primarySkillId = entry.topic.skills.firstOrNull()?.id.orEmpty()
                TopicStickerCard(
                    entry = entry,
                    progress = state.progressByTopic[entry.topic.id],
                    mastery = state.masteryBySkill[primarySkillId],
                    onClick = { onStartTopic(entry.topic, entry.elementId, entry.elementName) }
                )
            }

            if (showPortfolioGallery) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Galeri Karyaku (${state.portfolioEntries.size})",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPurple,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (state.portfolioEntries.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        HahoTile(
                            fillColor = PaperWarm,
                            cornerRadius = HahoTokens.RadiusLarge,
                            shadowSize = HahoTokens.ShadowSmall,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada gambar di galeri karyamu. Pilih tantangan Seni Rupa di atas, gambar di kanvas, lalu simpan karyamu!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPurpleMuted
                            )
                        }
                    }
                } else {
                    items(state.portfolioEntries, key = { "portfolio_${it.id}" }) { entry ->
                        PortfolioArtworkCard(entry = entry, decodeStrokes = decodeStrokes)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PortfolioArtworkCard(
    entry: PortfolioEntryEntity,
    decodeStrokes: (String) -> List<CanvasStroke>
) {
    val strokes = remember(entry.id, entry.strokesJson) { decodeStrokes(entry.strokesJson) }
    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ArtworkPreviewCanvas(
                strokes = strokes,
                guideType = entry.guideType,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
            )
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                color = InkPurple,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HahoStickerBadge(text = entry.reflectionTag, fillColor = PastelLilac)
            if (entry.reflectionNote.isNotBlank()) {
                Text(
                    text = "\"${entry.reflectionNote}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ElementFilterChip(
    label: String,
    selected: Boolean,
    selectedColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    HahoTile(
        fillColor = if (selected) selectedColor else SurfaceWhite,
        cornerRadius = HahoTokens.RadiusPill,
        shadowSize = if (selected) HahoTokens.ShadowSmall else 2.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = InkPurple,
            maxLines = 1
        )
    }
}

@Composable
private fun TopicStickerCard(
    entry: TopicCardEntry,
    progress: TopicProgressEntity?,
    mastery: SkillMasteryEntity?,
    onClick: () -> Unit
) {
    val stars = progress?.starsEarned ?: 0
    val isDone = stars > 0
    val activityType = entry.topic.primaryActivityType

    HahoTile(
        fillColor = SurfaceWhite,
        cornerRadius = HahoTokens.RadiusLarge,
        shadowSize = HahoTokens.ShadowMedium,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("topic_card_${entry.topic.id}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HahoStickerBadge(
                    text = "${activityLabel(activityType)} • Kelas ${entry.topic.kelas}",
                    fillColor = entry.accentColor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (i in 1..3) {
                        Icon(
                            imageVector = if (i <= stars) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (i <= stars) KomoOrange else InkPurpleMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Text(
                text = entry.topic.title,
                style = MaterialTheme.typography.titleLarge,
                color = InkPurple,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val skillDesc = entry.topic.skills.firstOrNull()?.desc.orEmpty()
            if (skillDesc.isNotBlank()) {
                Text(
                    text = skillDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPurpleMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    mastery != null && mastery.masteryPercent > 0 -> {
                        HahoStickerBadge(
                            text = "Penguasaan ${mastery.masteryPercent}%",
                            fillColor = PastelMint
                        )
                    }
                    progress?.stickerTitle != null -> {
                        HahoStickerBadge(
                            text = progress.stickerTitle,
                            fillColor = PastelMint,
                            icon = Icons.Rounded.AutoAwesome
                        )
                    }
                    else -> {
                        Text(
                            text = entry.elementName,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkPurpleMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .background(
                            InkBlack,
                            RoundedCornerShape(HahoTokens.RadiusPill)
                        )
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = SurfaceWhite,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            activityType == "create" -> "Berkarya"
                            activityType == "scenario" -> "Jelajahi"
                            activityType == "read" -> "Baca"
                            isDone -> "Ulangi"
                            else -> "Buka"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = SurfaceWhite
                    )
                }
            }
        }
    }
}

private fun activityLabel(type: String): String = when (type) {
    "read" -> "Membaca"
    "scenario" -> "Cerita Nilai"
    "create", "reflect" -> "Karya Seni"
    else -> "Latihan"
}

internal fun subjectAccentColor(subject: SubjectKey): Color = when (subject) {
    SubjectKey.MATEMATIKA -> AquaPrimary
    SubjectKey.BINDONESIA -> TerracottaCoral
    SubjectKey.BARAB -> PeriwinkleBlue
    SubjectKey.BAINA_YADAIK -> ForestTeal
    SubjectKey.IPAS -> MarigoldAmber
    SubjectKey.PANCASILA -> BunkyTangerine
    SubjectKey.BINGGRIS -> DeepBerry
    SubjectKey.PAI -> ForestTeal
    SubjectKey.SENI -> ChartreuseLime
}

internal fun subjectOnAccentColor(subject: SubjectKey): Color = when (subject) {
    SubjectKey.MATEMATIKA, SubjectKey.IPAS, SubjectKey.SENI -> InkNavy
    SubjectKey.BINDONESIA, SubjectKey.BARAB, SubjectKey.BAINA_YADAIK, SubjectKey.PANCASILA, SubjectKey.BINGGRIS, SubjectKey.PAI -> SurfaceWhite
}

/** Same shape as res/drawable/ic_subject_arabic.xml, as an ImageVector for the subject tiles. */
private val arabicSubjectIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ArabicBook", defaultWidth = 24.dp, defaultHeight = 24.dp,
        viewportWidth = 24f, viewportHeight = 24f
    ).addPath(
        pathData = addPathNodes(
            "M3,5 L11,7 L11,19 L3,17 Z M21,5 L13,7 L13,19 L21,17 Z M6.6,8.6 L7.8,8.6 L7.8,15 L6.6,15 Z " +
                "M15.2,12.6 L18.8,12.6 L18.8,13.8 L15.2,13.8 Z M16.6,15.2 L17.6,15.2 L17.6,16.2 L16.6,16.2 Z"
        ),
        pathFillType = PathFillType.EvenOdd,
        fill = SolidColor(Color.Black)
    ).build()
}

internal fun subjectIcon(subject: SubjectKey): ImageVector = when (subject) {
    SubjectKey.MATEMATIKA -> Icons.Rounded.Calculate
    SubjectKey.BINDONESIA -> Icons.AutoMirrored.Rounded.MenuBook
    SubjectKey.IPAS -> Icons.Rounded.Science
    SubjectKey.PANCASILA -> Icons.Rounded.Favorite
    SubjectKey.SENI -> Icons.Rounded.Palette
    SubjectKey.BINGGRIS -> Icons.Rounded.Translate
    SubjectKey.PAI -> Icons.Rounded.AutoStories
    SubjectKey.BARAB, SubjectKey.BAINA_YADAIK -> arabicSubjectIcon
}

internal fun subjectSubtitle(subject: SubjectKey, fase: String = "B"): String = when (subject) {
    SubjectKey.MATEMATIKA -> "Berhitung & alat peraga"
    SubjectKey.BINDONESIA -> "Membaca & merangkai kata"
    SubjectKey.IPAS -> if (fase.equals("A", ignoreCase = true)) "Mengenal tubuh & alam" else "Ilmu alam & sosial"
    SubjectKey.PANCASILA -> "Cerita sikap & kebersamaan"
    SubjectKey.SENI -> "Menggambar & galeri karya"
    SubjectKey.BINGGRIS -> "Kosakata & cara baca"
    SubjectKey.PAI -> "Adab, akhlak & ibadah"
    SubjectKey.BARAB -> "Huruf, kata & percakapan"
    SubjectKey.BAINA_YADAIK -> "Kitab Jilid 1 • Semua usia"
}

@Composable
private fun StudyModeToggleRow(
    useAdventureMode: Boolean,
    onSelectAdventure: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(SurfaceWhite, CircleShape)
            .border(HahoTokens.OutlineThin, BorderWarm, CircleShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .clip(CircleShape)
                .background(if (useAdventureMode) InkBlack else Color.Transparent, CircleShape)
                .clickable { onSelectAdventure(true) }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics { selected = useAdventureMode; role = Role.Tab }
                .testTag("mode_toggle_adventure"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Map,
                contentDescription = null,
                tint = if (useAdventureMode) SurfaceWhite else InkNavy,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = " Peta Misi",
                style = MaterialTheme.typography.labelLarge,
                color = if (useAdventureMode) SurfaceWhite else InkNavy,
                maxLines = 1
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = HahoTokens.TouchTargetMin)
                .clip(CircleShape)
                .background(if (!useAdventureMode) InkBlack else Color.Transparent, CircleShape)
                .clickable { onSelectAdventure(false) }
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .semantics { selected = !useAdventureMode; role = Role.Tab }
                .testTag("mode_toggle_topics"),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.FormatListBulleted,
                contentDescription = null,
                tint = if (!useAdventureMode) SurfaceWhite else InkNavy,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = " Semua Materi",
                style = MaterialTheme.typography.labelLarge,
                color = if (!useAdventureMode) SurfaceWhite else InkNavy,
                maxLines = 1
            )
        }
    }
}

private fun elementAccentColor(elementId: String): Color = when {
    elementId.contains("bilangan") || elementId.contains("membaca") || elementId.contains("menyimak") -> PastelSky
    elementId.contains("aljabar") || elementId.contains("menciptakan") || elementId.contains("pemahaman") -> PastelLilac
    elementId.contains("pengukuran") || elementId.contains("bhinneka") || elementId.contains("nilai") || elementId.contains("sosial") -> PastelPeach
    elementId.contains("geometri") || elementId.contains("menulis") || elementId.contains("akhlak") || elementId.contains("akidah") || elementId.contains("fikih") -> PastelMint
    else -> PastelPink
}
