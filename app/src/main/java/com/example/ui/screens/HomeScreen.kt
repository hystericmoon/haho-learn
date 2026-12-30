package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdventureStop
import com.example.data.PhonicsMode
import com.example.data.SavedPracticeSession
import com.example.data.SubjectKey
import com.example.data.SusunBatikGate
import com.example.ui.components.PlayGateDialog
import com.example.data.local.PortfolioEntryEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.example.data.model.CanvasStroke
import com.example.data.model.CurriculumTopic
import com.example.data.update.UpdateCheckResult
import com.example.ui.HomeUiState
import com.example.ui.LastLearnedTopic
import com.example.ui.UpcomingTopicItem
import com.example.ui.components.ChildProfileDialog
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.ClayGlassProgressBar
import com.example.ui.components.HahoLayout
import com.example.ui.components.HahoTabletTypography
import com.example.ui.components.PaperBuddy
import com.example.ui.components.clayGlassSurface
import com.example.ui.components.hahoLayout
import com.example.ui.components.isPhoneLandscape
import com.example.ui.theme.AquaPrimary
import com.example.ui.theme.BunkyTangerine
import com.example.ui.theme.ChartreuseLime
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayEmptyStar
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayLavenderTint
import com.example.ui.theme.ClayLavenderTintLip
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintTint
import com.example.ui.theme.ClayMintTintLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.DeepBerry
import com.example.ui.theme.ForestTeal
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.PeriwinkleBlue
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TerracottaCoral

private data class TopicCardEntry(
    val topic: CurriculumTopic,
    val elementId: String,
    val elementName: String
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
    onResumeLastTopic: (LastLearnedTopic) -> Unit = {},
    onDownloadAndInstallUpdate: () -> Unit = {},
    onSpeakAdventureStory: (List<String>) -> Unit,
    onStartSpacedReview: () -> Unit,
    onStartDailyMission: () -> Unit = {},
    onStartMistakeReview: () -> Unit = {},
    onOpenFlashcards: () -> Unit = {},
    onOpenTracing: () -> Unit = {},
    onOpenSpeaking: () -> Unit = {},
    onOpenScrapbook: () -> Unit = {},
    onOpenCoPlay: () -> Unit = {},
    onOpenMengaji: () -> Unit = {},
    onOpenStoryCorner: () -> Unit = {},
    onOpenSusunBatik: () -> Unit = {},
    onOpenSusunBatikCollection: () -> Unit = {},
    onOpenCongklak: () -> Unit = {},
    onOpenCongklakCollection: () -> Unit = {},
    onOpenEngklek: () -> Unit = {},
    onOpenEngklekCollection: () -> Unit = {},
    onOpenLayangan: () -> Unit = {},
    onOpenLayanganCollection: () -> Unit = {},
    onOpenDamdaman: () -> Unit = {},
    onOpenDamdamanCollection: () -> Unit = {},
    onOpenKelereng: () -> Unit = {},
    onOpenKelerengCollection: () -> Unit = {},
    onOpenBolaBekel: () -> Unit = {},
    onOpenBolaBekelCollection: () -> Unit = {},
    onSpeakUiText: (String) -> Unit = {},
    onLaunchPinnedTopic: (UpcomingTopicItem) -> Unit = {},
    onOpenPhonicsStudio: (PhonicsMode) -> Unit,
    onSwitchChild: (Long) -> Unit,
    onCreateChild: (String, Int, String, String, PaperBuddy) -> Unit,
    onDeleteChild: (Long) -> Unit,
    onSelectPaperBuddy: (PaperBuddy) -> Unit = {},
    onOpenKidStudio: (() -> Unit)? = null,
    onSelectHomeRoom: ((String, Boolean, Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    @Suppress("UNUSED_VARIABLE")
    val keepPhonicsCallback = onOpenPhonicsStudio
    @Suppress("UNUSED_VARIABLE")
    val keepElementCallback = onSelectElement

    val curriculum = state.curriculum
    val elements = curriculum?.elements.orEmpty()

    val faseTopicEntries = elements.flatMap { element ->
        element.topics.map { topic ->
            TopicCardEntry(
                topic = topic,
                elementId = element.id,
                elementName = element.name
            )
        }
    }

    val isAllAgesSubject = state.activeSubject == SubjectKey.BAINA_YADAIK
    val hasExactGradeTopics = faseTopicEntries.any { it.topic.kelas == state.selectedKelas }

    val allTopicEntries = if (isAllAgesSubject || !hasExactGradeTopics) {
        faseTopicEntries
    } else {
        faseTopicEntries.filter { it.topic.kelas == state.selectedKelas }
    }

    val unlockedStickers = state.progressByTopic.values
        .mapNotNull { it.stickerTitle?.let { t -> com.example.data.CurriculumRepository.normalizeStickerTitle(t) } }
        .distinct()

    val availableSubjects = remember(
        state.activeFase,
        state.paiParentApproved,
        state.arabicEnabled,
        state.schoolType,
        state.bainaYadaikEnabled,
        state.japaneseEnabled
    ) {
        SubjectKey.availableFor(
            fase = state.activeFase,
            paiApproved = state.paiParentApproved,
            arabicEnabled = state.arabicEnabled,
            schoolType = state.schoolType,
            bainaYadaikEnabled = state.bainaYadaikEnabled,
            japaneseEnabled = state.japaneseEnabled
        )
    }

    val hasAppUpdate = state.updateStatus is UpdateCheckResult.AppUpdateAvailable
    var localActiveRoom by rememberSaveable { mutableStateOf(SchoolbagRoom.TODAY) }
    var localViewingSubjectDetail by rememberSaveable { mutableStateOf(false) }
    var localViewingAdventureMap by rememberSaveable { mutableStateOf(false) }
    val activeRoom = if (onSelectHomeRoom != null) {
        SchoolbagRoom.entries.firstOrNull { it.id == state.activeHomeRoomId } ?: SchoolbagRoom.TODAY
    } else {
        localActiveRoom
    }
    val viewingSubjectDetail = if (onSelectHomeRoom != null) state.viewingSubjectDetail else localViewingSubjectDetail
    val viewingAdventureMap = if (onSelectHomeRoom != null) state.viewingAdventureMap else localViewingAdventureMap
    val updateHomeNav: (SchoolbagRoom, Boolean, Boolean) -> Unit = { room, subjectDetail, mapView ->
        if (onSelectHomeRoom != null) {
            onSelectHomeRoom(room.id, subjectDetail, mapView)
        } else {
            localActiveRoom = room
            localViewingSubjectDetail = subjectDetail
            localViewingAdventureMap = mapView
        }
    }
    var showProfileDialog by remember { mutableStateOf(false) }
    var playGate by rememberSaveable { mutableStateOf<SusunBatikGate?>(null) }
    var playGateTarget by rememberSaveable { mutableStateOf("susun_batik") }

    BackHandler(enabled = viewingSubjectDetail || viewingAdventureMap || activeRoom != SchoolbagRoom.TODAY) {
        when {
            viewingSubjectDetail -> updateHomeNav(activeRoom, false, false)
            viewingAdventureMap -> updateHomeNav(activeRoom, false, false)
            else -> updateHomeNav(SchoolbagRoom.TODAY, false, false)
        }
    }

    if (showProfileDialog) {
        ChildProfileDialog(
            profiles = state.childProfiles,
            activeChildId = state.activeChildId,
            activePaperBuddy = state.activePaperBuddy,
            onDismiss = { showProfileDialog = false },
            onSwitchChild = onSwitchChild,
            onCreateChild = onCreateChild,
            onDeleteChild = onDeleteChild,
            onSelectPaperBuddy = onSelectPaperBuddy,
            onChangeGrade = onChangeGrade,
            activeKidLook = state.activeKidLook,
            onOpenKidStudio = onOpenKidStudio
        )
    }

    playGate?.let { gate ->
        PlayGateDialog(
            gate = gate,
            autoRead = state.autoReadEnabled,
            onSpeak = onSpeakUiText,
            onPrimary = {
                playGate = null
                // The daily mission and the topics start from the first Home room.
                if (gate == SusunBatikGate.NO_TICKET) updateHomeNav(SchoolbagRoom.TODAY, false, false)
            },
            onShowCollection = {
                playGate = null
                when (playGateTarget) {
                    "congklak" -> onOpenCongklakCollection()
                    "engklek" -> onOpenEngklekCollection()
                    "layangan" -> onOpenLayanganCollection()
                    "damdaman" -> onOpenDamdamanCollection()
                    "kelereng" -> onOpenKelerengCollection()
                    "bola_bekel" -> onOpenBolaBekelCollection()
                    else -> onOpenSusunBatikCollection()
                }
            },
            onDismiss = { playGate = null }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ClayCreamCanvas)
    ) {
        val windowLayout = hahoLayout(maxWidth, maxHeight)
        val phoneLandscape = isPhoneLandscape(maxWidth, maxHeight)
        val isTabletLandscape = maxWidth >= 720.dp && windowLayout != HahoLayout.TABLET_PORTRAIT
        val compactTopBar = maxWidth < 460.dp
        val shortScreen = maxHeight < 480.dp

        HahoTabletTypography(windowLayout) {
            val isImmersiveToday = activeRoom == SchoolbagRoom.TODAY && !viewingAdventureMap
            val roomContent: @Composable (Modifier) -> Unit = { contentMod ->
                Box(modifier = contentMod) {
                    AnimatedContent(
                        targetState = activeRoom,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 28 }) togetherWith
                                (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 40 })
                        },
                        label = "schoolbag_room_transition"
                    ) { room ->
                        when (room) {
                            SchoolbagRoom.TODAY -> {
                                if (viewingAdventureMap && state.adventureChapters.isNotEmpty()) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        SubjectTopicDetailHeader(
                                            subjectTitle = "Peta Misi Nusantara",
                                            accentColor = ClayMintTint,
                                            onAccentColor = ClayCocoa,
                                            clayIconRes = R.drawable.clay_peta_misi,
                                            lipColor = ClayMintTintLip,
                                            onBackToSubjects = { updateHomeNav(SchoolbagRoom.TODAY, false, false) }
                                        )
                                        AdventureMapView(
                                            childName = state.activeChildName,
                                            selectedKelas = state.selectedKelas,
                                            activeFase = state.activeFase,
                                            activeBuddy = state.activePaperBuddy,
                                            chapters = state.adventureChapters,
                                            dueReviewCount = 0,
                                            onStartStop = onStartAdventureStop,
                                            onSpeakStory = onSpeakAdventureStory,
                                            onStartSpacedReview = onStartSpacedReview,
                                            compactHero = shortScreen,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 16.dp)
                                        )
                                    }
                                } else {
                                    TodayRoom(
                                        state = state,
                                        isWide = isTabletLandscape,
                                        isPhoneLandscape = phoneLandscape,
                                        unlockedStickerCount = unlockedStickers.size,
                                        onStartDailyMission = onStartDailyMission,
                                        onStartMistakeReview = onStartMistakeReview,
                                        onStartSpacedReview = onStartSpacedReview,
                                        onLaunchPinnedTopic = onLaunchPinnedTopic,
                                        onStartAdventureStop = onStartAdventureStop,
                                        onResumeLastTopic = onResumeLastTopic,
                                        onDownloadAndInstallUpdate = onDownloadAndInstallUpdate,
                                        onOpenAdventureMap = { updateHomeNav(SchoolbagRoom.TODAY, false, true) },
                                        onGoToMyStuff = { updateHomeNav(SchoolbagRoom.MY_STUFF, false, false) }
                                    )
                                }
                            }

                            SchoolbagRoom.SUBJECTS -> {
                                if (!viewingSubjectDetail) {
                                    SubjectsGridRoom(
                                        state = state,
                                        availableSubjects = availableSubjects,
                                        isWide = isTabletLandscape,
                                        isPhoneLandscape = phoneLandscape,
                                        onOpenSubject = { subj ->
                                            onSelectSubject(subj)
                                            updateHomeNav(SchoolbagRoom.SUBJECTS, true, false)
                                        },
                                        onOpenMengaji = onOpenMengaji
                                    )
                                } else {
                                    val palette = subjectClayPalette(state.activeSubject)
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        SubjectTopicDetailHeader(
                                            subjectTitle = state.activeSubject.displayLabelFor(state.activeFase),
                                            accentColor = palette.fill,
                                            onAccentColor = ClayCocoa,
                                            clayIconRes = subjectClayIconRes(state.activeSubject),
                                            lipColor = palette.lip,
                                            onBackToSubjects = { updateHomeNav(SchoolbagRoom.SUBJECTS, false, false) }
                                        )
                                        SubjectBoard(
                                            state = state,
                                            visibleEntries = allTopicEntries,
                                            palette = palette,
                                            decodeStrokes = decodeStrokes,
                                            onStartTopic = onStartTopic,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = if (isTabletLandscape && !phoneLandscape) 24.dp else 14.dp)
                                        )
                                    }
                                }
                            }

                            SchoolbagRoom.STUDIO -> {
                                StudioRoom(
                                    isWide = isTabletLandscape,
                                    isPhoneLandscape = phoneLandscape,
                                    onOpenFlashcards = onOpenFlashcards,
                                    onOpenTracing = onOpenTracing,
                                    onOpenVoiceStudio = onOpenSpeaking,
                                    onOpenCoPlay = onOpenCoPlay,
                                    onOpenSusunBatik = {
                                        val gate = state.susunBatik.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenSusunBatik()
                                        } else {
                                            playGateTarget = "susun_batik"
                                            playGate = gate
                                        }
                                    },
                                    onOpenCongklak = {
                                        val gate = state.congklak.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenCongklak()
                                        } else {
                                            playGateTarget = "congklak"
                                            playGate = gate
                                        }
                                    },
                                    onOpenEngklek = {
                                        val gate = state.engklek.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenEngklek()
                                        } else {
                                            playGateTarget = "engklek"
                                            playGate = gate
                                        }
                                    },
                                    onOpenLayangan = {
                                        val gate = state.layangan.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenLayangan()
                                        } else {
                                            playGateTarget = "layangan"
                                            playGate = gate
                                        }
                                    },
                                    onOpenDamdaman = {
                                        val gate = state.damdaman.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenDamdaman()
                                        } else {
                                            playGateTarget = "damdaman"
                                            playGate = gate
                                        }
                                    },
                                    onOpenKelereng = {
                                        val gate = state.kelereng.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenKelereng()
                                        } else {
                                            playGateTarget = "kelereng"
                                            playGate = gate
                                        }
                                    },
                                    onOpenBolaBekel = {
                                        val gate = state.bolaBekel.gate
                                        if (gate == SusunBatikGate.OPEN) {
                                            onOpenBolaBekel()
                                        } else {
                                            playGateTarget = "bola_bekel"
                                            playGate = gate
                                        }
                                    },
                                    susunBatik = state.susunBatik,
                                    congklak = state.congklak,
                                    engklek = state.engklek,
                                    layangan = state.layangan,
                                    damdaman = state.damdaman,
                                    kelereng = state.kelereng,
                                    bolaBekel = state.bolaBekel,
                                    readStoryCount = state.readStoryIds.size,
                                    onOpenStoryCorner = onOpenStoryCorner
                                )
                            }

                            SchoolbagRoom.MY_STUFF -> {
                                MyStuffRoom(
                                    state = state,
                                    unlockedStickers = unlockedStickers.toSet(),
                                    decodeStrokes = decodeStrokes,
                                    isWide = isTabletLandscape,
                                    isPhoneLandscape = phoneLandscape,
                                    onOpenScrapbook = onOpenScrapbook,
                                    onOpenKidStudio = onOpenKidStudio,
                                    onGoToSeniRupa = {
                                        onSelectSubject(SubjectKey.SENI)
                                        updateHomeNav(SchoolbagRoom.SUBJECTS, true, false)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isImmersiveToday && !isTabletLandscape) {
                // Option 3: Edge-to-edge full-screen clay world with floating glass top bar & dock
                Box(modifier = Modifier.fillMaxSize()) {
                    roomContent(Modifier.fillMaxSize())
                    SchoolbagTopBar(
                        state = state,
                        hasAppUpdate = hasAppUpdate,
                        compactWidth = compactTopBar,
                        floatingTransparent = true,
                        onOpenProfileSwitcher = { showProfileDialog = true },
                        onOpenParentArea = onOpenParentArea,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                    SchoolbagBottomBar(
                        activeRoom = activeRoom,
                        floatingDock = true,
                        onSelectRoom = { room ->
                            updateHomeNav(room, false, false)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            } else if (isImmersiveToday && isTabletLandscape) {
                // Landscape tablet: keep clean Clay Left Rail + full-bleed clay world with floating top bar
                Row(modifier = Modifier.fillMaxSize()) {
                    SchoolbagSideRail(
                        activeRoom = activeRoom,
                        onSelectRoom = { room ->
                            updateHomeNav(room, false, false)
                        },
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
                        )
                    )
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        roomContent(Modifier.fillMaxSize())
                        SchoolbagTopBar(
                            state = state,
                            hasAppUpdate = hasAppUpdate,
                            compactWidth = compactTopBar,
                            floatingTransparent = true,
                            onOpenProfileSwitcher = { showProfileDialog = true },
                            onOpenParentArea = onOpenParentArea,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    SchoolbagTopBar(
                        state = state,
                        hasAppUpdate = hasAppUpdate,
                        compactWidth = compactTopBar,
                        onOpenProfileSwitcher = { showProfileDialog = true },
                        onOpenParentArea = onOpenParentArea
                    )

                    if (isTabletLandscape) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                        ) {
                            SchoolbagSideRail(
                                activeRoom = activeRoom,
                                onSelectRoom = { room ->
                                    updateHomeNav(room, false, false)
                                }
                            )
                            roomContent(Modifier.weight(1f).fillMaxHeight())
                        }
                    } else {
                        roomContent(
                            Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                        )
                        SchoolbagBottomBar(
                            activeRoom = activeRoom,
                            onSelectRoom = { room ->
                                updateHomeNav(room, false, false)
                            }
                        )
                    }
                }
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 20.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .testTag("home_notice_banner")
            ) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    color = ClayCocoa,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun SubjectBoard(
    state: HomeUiState,
    visibleEntries: List<TopicCardEntry>,
    palette: SubjectClayPalette,
    decodeStrokes: (String) -> List<CanvasStroke>,
    onStartTopic: (CurriculumTopic, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val showPortfolioGallery = state.activeSubject == SubjectKey.SENI

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 320.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 20.dp),
            modifier = Modifier.weight(1f)
        ) {
            itemsIndexed(visibleEntries, key = { _, it -> it.topic.id }) { index, entry ->
                val primarySkillId = entry.topic.skills.firstOrNull()?.id.orEmpty()
                TopicClayRowCard(
                    stepNumber = index + 1,
                    entry = entry,
                    palette = palette,
                    progress = state.progressByTopic[entry.topic.id],
                    mastery = state.masteryBySkill[primarySkillId],
                    savedSession = state.savedSessionsByTopic[entry.topic.id],
                    sessionSize = state.sessionSize,
                    onClick = { onStartTopic(entry.topic, entry.elementId, entry.elementName) }
                )
            }

            if (showPortfolioGallery) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "Galeri Karyaku (${state.portfolioEntries.size})",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                if (state.portfolioEntries.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ClayGlassCard(
                            fillColor = ClayGlassWhite,
                            lipColor = ClayCardLip,
                            cornerRadius = 22.dp,
                            lipHeight = 4.dp,
                            contentPadding = PaddingValues(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Belum ada gambar di galeri karyamu. Pilih tantangan Seni Rupa di atas lalu simpan karyamu!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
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
private fun TopicClayRowCard(
    stepNumber: Int,
    entry: TopicCardEntry,
    palette: SubjectClayPalette,
    progress: TopicProgressEntity?,
    mastery: SkillMasteryEntity?,
    savedSession: SavedPracticeSession?,
    sessionSize: Int,
    onClick: () -> Unit
) {
    val stars = (progress?.starsEarned ?: 0).coerceIn(0, 3)
    val isDone = stars > 0
    val activeSession = savedSession?.takeIf { it.isValidForResume }
    val hasPausedSession = activeSession != null
    val activityType = entry.topic.primaryActivityType
    val progressFraction = when {
        hasPausedSession -> activeSession.progressFraction
        isDone && mastery != null && mastery.masteryPercent > 0 -> (mastery.masteryPercent / 100f).coerceIn(0f, 1f)
        isDone -> stars / 3f
        else -> 0f
    }

    ClayGlassCard(
        fillColor = when {
            hasPausedSession -> ClaySunnyTint.copy(alpha = 0.70f)
            isDone -> ClayMintTint.copy(alpha = 0.75f)
            else -> ClayGlassWhite
        },
        lipColor = when {
            hasPausedSession -> ClaySunnyTintLip
            isDone -> ClayMintTintLip
            else -> ClayCardLip
        },
        cornerRadius = 24.dp,
        lipHeight = 5.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
            .testTag("topic_card_${entry.topic.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tactile clay step badge
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clayGlassSurface(
                        fillColor = when {
                            hasPausedSession -> ClaySunnyTint
                            isDone -> ClayMintGreen
                            else -> palette.fill
                        },
                        lipColor = when {
                            hasPausedSession -> ClaySunnyTintLip
                            isDone -> ClayMintTintLip
                            else -> palette.lip
                        },
                        cornerRadius = 16.dp,
                        lipHeight = 3.dp
                    )
                    .padding(bottom = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                if (hasPausedSession) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Lanjutkan latihan",
                        tint = ClayCocoa,
                        modifier = Modifier.size(28.dp)
                    )
                } else if (isDone) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Sudah selesai",
                        tint = ClayCocoa,
                        modifier = Modifier.size(26.dp)
                    )
                } else {
                    Text(
                        text = "$stepNumber",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa
                    )
                }
            }

            // Short bold title + glossy progress bar
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.topic.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ClayGlassProgressBar(
                        progress = progressFraction,
                        fillColor = if (isDone && !hasPausedSession) ClayMintGreen else palette.bar,
                        height = 9.dp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = when {
                            hasPausedSession -> "Lanjut ${activeSession.currentIndex}/${activeSession.items.size}"
                            activityType == "drill" -> "$sessionSize soal"
                            else -> activityLabel(activityType)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (hasPausedSession) ClayCocoa else InkMuted,
                        maxLines = 1
                    )
                }
            }

            // 3 shiny clay stars
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 1..3) {
                    if (i <= stars) {
                        Image(
                            painter = painterResource(id = R.drawable.clay_ic_star),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = ClayEmptyStar,
                            modifier = Modifier.size(20.dp)
                        )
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
    ClayGlassCard(
        fillColor = ClayGlassWhite,
        lipColor = ClayCardLip,
        cornerRadius = 24.dp,
        lipHeight = 5.dp,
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
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = ClayCocoa
            )
            ClayGlassPill(
                text = entry.reflectionTag,
                fillColor = ClayLavenderTint,
                lipColor = ClayLavenderTintLip,
                textColor = ClayCocoa,
                maxLines = Int.MAX_VALUE
            )
            if (entry.reflectionNote.isNotBlank()) {
                Text(
                    text = "\"${entry.reflectionNote}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun activityLabel(type: String): String = when (type) {
    "read" -> "Membaca"
    "scenario" -> "Cerita"
    "create", "reflect" -> "Karya"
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
    SubjectKey.BJEPANG -> com.example.ui.theme.ClaySakuraAccent
}

internal fun subjectOnAccentColor(subject: SubjectKey): Color = when (subject) {
    SubjectKey.MATEMATIKA, SubjectKey.IPAS, SubjectKey.SENI -> InkNavy
    SubjectKey.BINDONESIA, SubjectKey.BARAB, SubjectKey.BAINA_YADAIK, SubjectKey.BJEPANG, SubjectKey.PANCASILA, SubjectKey.BINGGRIS, SubjectKey.PAI -> SurfaceWhite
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
    SubjectKey.BJEPANG -> Icons.Rounded.Translate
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
    SubjectKey.BJEPANG -> "Sapaan, angka & huruf Jepang"
}
