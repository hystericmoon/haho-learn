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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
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
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.People
import androidx.compose.runtime.mutableStateOf
import com.example.ui.components.ChildProfileDialog
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoProgressBar
import com.example.ui.components.HahoTabletTypography
import com.example.ui.components.HahoLayout
import com.example.ui.components.hahoLayout
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.KomoMascot
import com.example.ui.components.KomoPose
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PaperWarm
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelLilac
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelPink
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite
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
    onOpenPhonicsStudio: (PhonicsMode) -> Unit,
    onSwitchChild: (Long) -> Unit,
    onCreateChild: (String, Int, String) -> Unit,
    onDeleteChild: (Long) -> Unit,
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

    val hasExactGradeTopics = faseTopicEntries.any { it.topic.kelas == state.selectedKelas }
    val hasOtherGradeInFase = faseTopicEntries.any { it.topic.kelas != state.selectedKelas }

    val allTopicEntries = if (state.showAllFaseTopics || !hasExactGradeTopics) {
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

    val availableSubjects = remember(state.activeFase, state.paiParentApproved, state.arabicEnabled) {
        SubjectKey.availableFor(state.activeFase, state.paiParentApproved, state.arabicEnabled)
    }

    val hasAppUpdate = state.updateStatus is UpdateCheckResult.AppUpdateAvailable
    var mobileTab by rememberSaveable { mutableIntStateOf(0) }
    var useAdventureMode by rememberSaveable { mutableStateOf(true) }
    var showProfileDialog by remember { mutableStateOf(false) }

    if (showProfileDialog) {
        ChildProfileDialog(
            profiles = state.childProfiles,
            activeChildId = state.activeChildId,
            onDismiss = { showProfileDialog = false },
            onSwitchChild = onSwitchChild,
            onCreateChild = onCreateChild,
            onDeleteChild = onDeleteChild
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
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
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
                        .width(308.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            chapters = state.adventureChapters,
                            dueReviewCount = state.dueReviewSkills.size,
                            onStartStop = onStartAdventureStop,
                            onSpeakStory = onSpeakAdventureStory,
                            onStartSpacedReview = onStartSpacedReview,
                            compactHero = shortScreen,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        val isLanguageSubject = state.activeSubject == SubjectKey.BINDONESIA ||
                            state.activeSubject == SubjectKey.BINGGRIS
                        val hasQuickStrip = state.dueReviewSkills.isNotEmpty() || isLanguageSubject
                        SubjectBoard(
                            state = state,
                            elements = visibleElements,
                            visibleEntries = visibleEntries,
                            hasGradeScopeToggle = hasExactGradeTopics && hasOtherGradeInFase,
                            decodeStrokes = decodeStrokes,
                            showHeader = true,
                            quickActionStrip = if (hasQuickStrip) {
                                {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        UlangPintarBanner(
                                            dueCount = state.dueReviewSkills.size,
                                            onStartSpacedReview = onStartSpacedReview
                                        )
                                        ContextualPhonicsBanner(
                                            subject = state.activeSubject,
                                            onOpenPhonics = onOpenPhonicsStudio
                                        )
                                    }
                                }
                            } else null,
                            onSelectElement = onSelectElement,
                            onToggleShowAllFase = onToggleShowAllFase,
                            onStartTopic = onStartTopic,
                            modifier = Modifier.weight(1f)
                        )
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
                                        chapters = state.adventureChapters,
                                        dueReviewCount = state.dueReviewSkills.size,
                                        onStartStop = onStartAdventureStop,
                                        onSpeakStory = onSpeakAdventureStory,
                                        onStartSpacedReview = onStartSpacedReview,
                                        compactHero = shortScreen,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 14.dp)
                                    )
                                } else {
                                    val isLanguageSubject = state.activeSubject == SubjectKey.BINDONESIA ||
                                        state.activeSubject == SubjectKey.BINGGRIS
                                    val hasQuickStrip = state.dueReviewSkills.isNotEmpty() || isLanguageSubject
                                    SubjectBoard(
                                        state = state,
                                        elements = visibleElements,
                                        visibleEntries = visibleEntries,
                                        hasGradeScopeToggle = hasExactGradeTopics && hasOtherGradeInFase,
                                        decodeStrokes = decodeStrokes,
                                        showHeader = false,
                                        quickActionStrip = if (hasQuickStrip) {
                                            {
                                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    UlangPintarBanner(
                                                        dueCount = state.dueReviewSkills.size,
                                                        onStartSpacedReview = onStartSpacedReview
                                                    )
                                                    ContextualPhonicsBanner(
                                                        subject = state.activeSubject,
                                                        onOpenPhonics = onOpenPhonicsStudio
                                                    )
                                                }
                                            }
                                        } else null,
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
    hasAppUpdate: Boolean,
    onOpenProfileSwitcher: () -> Unit,
    onChangeGrade: () -> Unit,
    onOpenParentArea: () -> Unit,
    onOpenPhonicsStudio: (PhonicsMode) -> Unit,
    onSelectSubject: (SubjectKey) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Komo Greeting, Active Child & Grade Card
        HahoTile(
            fillColor = PastelButter,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowLarge,
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KomoMascot(
                        pose = KomoPose.IDLE,
                        size = 80.dp,
                        animate = true,
                        contentDesc = stringResource(R.string.cd_komo_mascot)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.activeChildName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPurple,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        HahoStickerBadge(
                            text = "Kelas ${state.selectedKelas} • Fase ${state.activeFase}",
                            fillColor = SurfaceWhite
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HahoButton(
                        text = "Profil Anak",
                        onClick = onOpenProfileSwitcher,
                        fillColor = PastelMint,
                        leadingIcon = Icons.Rounded.People,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tablet_profile_switcher")
                    )
                    HahoButton(
                        text = "Kelas",
                        onClick = onChangeGrade,
                        fillColor = SurfaceWhite,
                        leadingIcon = Icons.Rounded.SwapHoriz,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("change_grade_button")
                    )
                }
            }
        }

        // Active Subject Switcher Tiles for current Fase
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Mata Pelajaran (${availableSubjects.size})",
                style = MaterialTheme.typography.titleSmall,
                color = InkPurpleMuted
            )
            availableSubjects.forEach { subject ->
                val active = state.activeSubject == subject
                val fill = if (active) subjectAccentColor(subject) else SurfaceWhite
                HahoTile(
                    fillColor = fill,
                    cornerRadius = HahoTokens.RadiusMedium,
                    shadowSize = if (active) HahoTokens.ShadowSmall else 2.dp,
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
                                .size(34.dp)
                                .background(SurfaceWhite, RoundedCornerShape(10.dp))
                                .border(2.dp, InkPurple, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = subjectIcon(subject),
                                contentDescription = null,
                                tint = InkPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subject.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPurple
                            )
                            Text(
                                text = subjectSubtitle(subject),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPurpleMuted
                            )
                        }
                    }
                }
            }

            // Dedicated Extra Language Practice tile in Tablet Sidebar
            Text(
                text = "Latihan Tambahan",
                style = MaterialTheme.typography.titleSmall,
                color = InkPurpleMuted,
                modifier = Modifier.padding(top = 4.dp)
            )
            HahoTile(
                fillColor = PastelPink,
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
                            .size(34.dp)
                            .background(SurfaceWhite, RoundedCornerShape(10.dp))
                            .border(2.dp, InkPurple, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                                Icon(
                                    imageVector = Icons.Rounded.Hearing,
                                    contentDescription = "Latihan Eja & Lafal",
                                    tint = InkPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Latihan Eja & Lafal",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkPurple
                                )
                                Text(
                                    text = "Eja kata & lafal Inggris",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkPurpleMuted
                                )
                            }
                }
            }
        }

        // Progress & Stars Card
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowMedium,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HahoStickerBadge(
                        text = "${state.totalStars} Bintang",
                        fillColor = SunYellow,
                        icon = Icons.Rounded.Star
                    )
                    HahoStickerBadge(
                        text = "${state.totalStickers} Stiker",
                        fillColor = PastelPink,
                        icon = Icons.Rounded.AutoAwesome
                    )
                }

                Text(
                    text = "Capaian ${state.activeSubject.label} Fase ${state.activeFase}",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple
                )
                HahoProgressBar(
                    progress = subjectProgress,
                    fillColor = KomoGreen,
                    label = "$completedCount/$totalTopics"
                )
            }
        }

        // Sticker Album Mini-Tray
        HahoTile(
            fillColor = SurfaceWhite,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowMedium,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Koleksi Stikerku",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPurple
                )
                if (unlockedStickers.isEmpty()) {
                    Text(
                        text = "Selesaikan 1 topik untuk membuka stiker Nusantara pertamamu!",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkPurpleMuted
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        unlockedStickers.take(8).forEachIndexed { idx, sticker ->
                            val chipColor = when (idx % 4) {
                                0 -> PastelSky
                                1 -> PastelPeach
                                2 -> PastelMint
                                else -> PastelLilac
                            }
                            HahoStickerBadge(
                                text = sticker,
                                fillColor = chipColor,
                                icon = Icons.Rounded.AutoAwesome
                            )
                        }
                    }
                }
            }
        }

        // Parent Area Gate Button
        HahoButton(
            text = if (hasAppUpdate) "Area Orang Tua • Baru" else "Area Orang Tua",
            onClick = onOpenParentArea,
            fillColor = if (hasAppUpdate) PastelButter else PaperWarm,
            leadingIcon = Icons.Rounded.Lock,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_parent_area_button")
        )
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
                    text = if (state.showAllFaseTopics) {
                        "${state.activeSubject.label} — Semua Fase ${state.activeFase}"
                    } else {
                        "${state.activeSubject.label} — Kelas ${state.selectedKelas}"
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
                            if (isDone) PastelButter else SunYellow,
                            RoundedCornerShape(HahoTokens.RadiusPill)
                        )
                        .border(2.dp, InkPurple, RoundedCornerShape(HahoTokens.RadiusPill))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Rounded.Replay else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = InkPurple,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when {
                            activityType == "create" -> "Berkarya"
                            activityType == "scenario" -> "Jelajahi"
                            activityType == "read" -> "Baca"
                            isDone -> "Ulangi"
                            else -> "Mulai"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = InkPurple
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
    SubjectKey.MATEMATIKA -> PastelMint
    SubjectKey.BINDONESIA -> PastelSky
    SubjectKey.IPAS -> PastelButter
    SubjectKey.PANCASILA -> PastelPeach
    SubjectKey.SENI -> PastelLilac
    SubjectKey.BINGGRIS -> PastelPink
    SubjectKey.PAI -> PastelMint
    SubjectKey.BARAB -> PastelButter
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
    SubjectKey.BINDONESIA -> Icons.Rounded.MenuBook
    SubjectKey.IPAS -> Icons.Rounded.Science
    SubjectKey.PANCASILA -> Icons.Rounded.Favorite
    SubjectKey.SENI -> Icons.Rounded.Palette
    SubjectKey.BINGGRIS -> Icons.Rounded.Translate
    SubjectKey.PAI -> Icons.Rounded.AutoStories
    SubjectKey.BARAB -> arabicSubjectIcon
}

internal fun subjectSubtitle(subject: SubjectKey): String = when (subject) {
    SubjectKey.MATEMATIKA -> "Berhitung & alat peraga"
    SubjectKey.BINDONESIA -> "Membaca & merangkai kata"
    SubjectKey.IPAS -> "Ilmu alam & sosial"
    SubjectKey.PANCASILA -> "Cerita sikap & kebersamaan"
    SubjectKey.SENI -> "Menggambar & galeri karya"
    SubjectKey.BINGGRIS -> "Kosakata & cara baca"
    SubjectKey.PAI -> "Adab, akhlak & ibadah"
    SubjectKey.BARAB -> "Huruf, kata & percakapan"
}

@Composable
private fun StudyModeToggleRow(
    useAdventureMode: Boolean,
    onSelectAdventure: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HahoTile(
            fillColor = if (useAdventureMode) SunYellow else SurfaceWhite,
            cornerRadius = HahoTokens.RadiusPill,
            shadowSize = if (useAdventureMode) HahoTokens.ShadowSmall else 2.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            onClick = { onSelectAdventure(true) },
            modifier = Modifier
                .weight(1f)
                .semantics { selected = useAdventureMode; role = Role.Tab }
                .testTag("mode_toggle_adventure")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Map,
                    contentDescription = null,
                    tint = InkPurple,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = " Peta Misi",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple,
                    maxLines = 1
                )
            }
        }
        HahoTile(
            fillColor = if (!useAdventureMode) PastelMint else SurfaceWhite,
            cornerRadius = HahoTokens.RadiusPill,
            shadowSize = if (!useAdventureMode) HahoTokens.ShadowSmall else 2.dp,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            onClick = { onSelectAdventure(false) },
            modifier = Modifier
                .weight(1f)
                .semantics { selected = !useAdventureMode; role = Role.Tab }
                .testTag("mode_toggle_topics")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatListBulleted,
                    contentDescription = null,
                    tint = InkPurple,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = " Semua Materi",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPurple,
                    maxLines = 1
                )
            }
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
