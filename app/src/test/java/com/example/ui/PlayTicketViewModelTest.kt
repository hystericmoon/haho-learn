package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.DailyMissionEngine
import com.example.data.PlayTicketEngine
import com.example.data.SubjectKey
import com.example.data.SusunBatikGate
import com.example.data.local.HahoDatabase
import com.example.data.model.CurriculumTopic
import com.example.data.update.AppUpdateManager
import com.example.games.congklak.CongklakEngine
import com.example.games.congklak.CongklakSave
import com.example.games.damdaman.DamdamanEngine
import com.example.games.damdaman.DamdamanSave
import com.example.games.damdaman.toJsonString
import com.example.games.engklek.EngklekEngine
import com.example.games.engklek.EngklekSave
import com.example.games.engklek.TossOutcome
import com.example.games.kelereng.KelerengEngine
import com.example.games.kelereng.KelerengSave
import com.example.games.kelereng.toJsonString
import com.example.games.layangan.LayanganEngine
import com.example.games.layangan.LayanganInput
import com.example.games.layangan.LayanganSave
import com.example.games.susunbatik.BatikClothCatalog
import com.example.games.susunbatik.SusunBatikEngine
import com.example.games.susunbatik.SusunBatikSave
import com.example.ui.screens.CONGKLAK_PREFS
import com.example.ui.screens.DAMDAMAN_PREFS
import com.example.ui.screens.ENGKLEK_PREFS
import com.example.ui.screens.KELERENG_PREFS
import com.example.ui.screens.LAYANGAN_PREFS
import com.example.ui.screens.SUSUN_BATIK_PREFS
import com.example.ui.screens.congklakSaveKey
import com.example.ui.screens.damdamanSaveKey
import com.example.ui.screens.engklekSaveKey
import com.example.ui.screens.kelerengSaveKey
import com.example.ui.screens.layanganSaveKey
import com.example.ui.screens.susunBatikSaveKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Real view model and database: when tickets are earned, spent and cleared. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayTicketViewModelTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var audio: SharedPreferences
    private lateinit var batik: SharedPreferences
    private lateinit var congklakPrefs: SharedPreferences
    private lateinit var engklekPrefs: SharedPreferences
    private lateinit var layanganPrefs: SharedPreferences
    private lateinit var damdamanPrefs: SharedPreferences
    private lateinit var kelerengPrefs: SharedPreferences
    private lateinit var repo: CurriculumRepository
    private lateinit var vm: HahoViewModel

    @Before
    fun setUp() {
        try {
            val f = HahoDatabase::class.java.getDeclaredField("INSTANCE")
            f.isAccessible = true
            (f.get(null) as? HahoDatabase)?.close()
            f.set(null, null)
        } catch (_: Throwable) {
        }
        context.deleteDatabase("haho_learn.db")
        audio = context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE)
        audio.edit().clear().putBoolean("use_gemini_tts", false).commit()
        batik = context.getSharedPreferences(SUSUN_BATIK_PREFS, Context.MODE_PRIVATE)
        batik.edit().clear().commit()
        congklakPrefs = context.getSharedPreferences(CONGKLAK_PREFS, Context.MODE_PRIVATE)
        congklakPrefs.edit().clear().commit()
        engklekPrefs = context.getSharedPreferences(ENGKLEK_PREFS, Context.MODE_PRIVATE)
        engklekPrefs.edit().clear().commit()
        layanganPrefs = context.getSharedPreferences(LAYANGAN_PREFS, Context.MODE_PRIVATE)
        layanganPrefs.edit().clear().commit()
        damdamanPrefs = context.getSharedPreferences(DAMDAMAN_PREFS, Context.MODE_PRIVATE)
        damdamanPrefs.edit().clear().commit()
        kelerengPrefs = context.getSharedPreferences(KELERENG_PREFS, Context.MODE_PRIVATE)
        kelerengPrefs.edit().clear().commit()
        repo = CurriculumRepository(context, HahoDatabase.getInstance(context).hahoDao())
        runBlocking(Dispatchers.IO) {
            repo.ensureDefaultChildProfile()
            repo.setAutoUpdateEnabled(false)
        }
        vm = HahoViewModel(
            repository = repo,
            cloudSyncRepository = null,
            updateManager = AppUpdateManager(context),
            speaker = IndonesianTtsSpeaker(context),
            audioPrefs = audio,
            currentUserId = "",
            currentUserEmail = null,
            currentUserDisplayName = null,
            susunBatikPrefs = batik,
            congklakPrefs = congklakPrefs,
            engklekPrefs = engklekPrefs,
            layanganPrefs = layanganPrefs,
            damdamanPrefs = damdamanPrefs,
            kelerengPrefs = kelerengPrefs
        )
        waitFor("grade picker") { vm.homeState.value.screen == AppScreen.GRADE_PICKER }
        vm.selectKelas(1)
        waitFor("home") {
            vm.homeState.value.screen == AppScreen.HOME && vm.homeState.value.curriculum != null
        }
    }

    private fun waitFor(what: String, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            if (cond()) return
            Thread.sleep(20)
        }
        throw AssertionError("Timed out waiting for $what")
    }

    private fun settle() = repeat(15) {
        shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(20)
    }

    private val ticketState get() = vm.homeState.value.susunBatik
    private val cloudKey get() = vm.homeState.value.childProfiles
        .first { it.id == vm.homeState.value.activeChildId }.cloudKey

    private data class Pick(val topic: CurriculumTopic, val elementId: String, val elementName: String)

    private fun topics(subject: SubjectKey, activity: (String) -> Boolean): List<Pick> =
        runBlocking { repo.loadAllCurriculaForFase("A") }.getValue(subject).elements.flatMap { element ->
            element.topics.filter { activity(it.primaryActivityType) }
                .map { Pick(it, element.id, element.name) }
        }

    private fun open(subject: SubjectKey, pick: Pick) {
        vm.selectSubject(subject)
        // Picking a topic before its subject has loaded would open it under the old subject.
        waitFor("curriculum ${subject.id}") { vm.homeState.value.curriculum?.subject == subject.id }
        vm.startTopic(pick.topic, pick.elementId, pick.elementName)
    }

    /** Answers nothing (0 stars) up to the last question's answer screen. */
    private fun answerDrillToTheEnd() {
        while (true) {
            val state = vm.practiceState.value
            vm.submitAnswer()
            settle()
            if (vm.practiceState.value.currentIndex + 1 >= vm.practiceState.value.items.size) return
            vm.continueToNextItem()
            check(vm.practiceState.value.currentIndex > state.currentIndex)
        }
    }

    private fun finishDrill() {
        answerDrillToTheEnd()
        vm.continueToNextItem()
        waitFor("finish view") { vm.practiceState.value.isSessionComplete }
    }

    private fun finishScenario(subject: SubjectKey, pick: Pick) {
        open(subject, pick)
        waitFor("scenario") {
            vm.homeState.value.screen == AppScreen.SCENARIO &&
                vm.scenarioState.value.topic?.id == pick.topic.id && !vm.scenarioState.value.isComplete
        }
        repeat(vm.scenarioState.value.lesson!!.steps.size) { vm.nextScenarioStep() }
        waitFor("scenario finish") { vm.scenarioState.value.isComplete }
        vm.exitActivity()
    }

    private val scenarios get() = topics(SubjectKey.PANCASILA) { it == "scenario" }

    @Test
    fun dailyMissionEarnsOnceEvenWithNoStars_andReplayEarnsNothing() {
        assertEquals(0, ticketState.tickets)
        vm.startDailyMission()
        waitFor("mission") { vm.homeState.value.screen == AppScreen.PRACTICE }
        finishDrill()
        assertEquals(0, vm.practiceState.value.earnedStars)
        assertTrue(vm.practiceState.value.earnedTicket)
        assertEquals(1, ticketState.tickets)

        vm.replayCurrentTopic()
        waitFor("mission replay") { !vm.practiceState.value.isSessionComplete }
        finishDrill()
        assertFalse(vm.practiceState.value.earnedTicket)
        assertEquals(1, ticketState.tickets)
    }

    @Test
    fun firstTopicCompletionEarns_replayDoesNot_andTwoADayIsTheMost() {
        val (first, second) = topics(SubjectKey.MATEMATIKA) { it != "read" && it != "scenario" && it != "create" && it != "reflect" }
        open(SubjectKey.MATEMATIKA, first)
        waitFor("drill") { vm.homeState.value.screen == AppScreen.PRACTICE }
        finishDrill()
        assertTrue(vm.practiceState.value.earnedTicket)
        assertEquals(1, ticketState.tickets)

        vm.replayCurrentTopic()
        waitFor("replay") { !vm.practiceState.value.isSessionComplete }
        finishDrill()
        assertFalse(vm.practiceState.value.earnedTicket)
        assertEquals(1, ticketState.tickets)
        vm.exitActivity()

        // Leaving from the last answer (no finish view) is a finish too.
        open(SubjectKey.MATEMATIKA, second)
        waitFor("second drill") {
            vm.homeState.value.screen == AppScreen.PRACTICE && vm.practiceState.value.topic?.id == second.topic.id
        }
        answerDrillToTheEnd()
        vm.exitActivity()
        waitFor("ticket on leave") { ticketState.tickets == 2 }

        vm.onSusunBatikRoundStarted()
        vm.onSusunBatikRoundStarted()
        assertEquals(0, ticketState.tickets)
        finishScenario(SubjectKey.PANCASILA, scenarios.first())
        assertFalse(vm.scenarioState.value.earnedTicket)
        assertEquals(0, ticketState.tickets)
        assertEquals(SusunBatikGate.LIMIT_REACHED, ticketState.gate)
    }

    @Test
    fun leavingWhileLookingBackDoesNotFinishAnUnansweredLastQuestion() {
        val pick = topics(SubjectKey.MATEMATIKA) { it != "read" && it != "scenario" && it != "create" && it != "reflect" }.first()
        open(SubjectKey.MATEMATIKA, pick)
        waitFor("drill") { vm.homeState.value.screen == AppScreen.PRACTICE }
        while (vm.practiceState.value.currentIndex + 1 < vm.practiceState.value.items.size) {
            vm.submitAnswer()
            settle()
            vm.continueToNextItem()
        }
        vm.goToPreviousItem()
        assertTrue(vm.practiceState.value.isViewingHistory)
        vm.exitActivity()
        settle()
        assertEquals(0, ticketState.tickets)
        assertNull(runBlocking { repo.getTopicProgressOnce(vm.homeState.value.activeChildId, pick.topic.id) })
    }

    @Test
    fun readingScenarioAndArtworkFinishesEarn() {
        val reading = topics(SubjectKey.BINDONESIA) { it == "read" }.first()
        open(SubjectKey.BINDONESIA, reading)
        waitFor("reading") { vm.homeState.value.screen == AppScreen.READING }
        repeat(vm.readingState.value.lesson!!.questions.size) {
            vm.submitReadingAnswer()
            vm.continueReadingQuestion()
        }
        waitFor("reading finish") { vm.readingState.value.isSessionComplete }
        assertTrue(vm.readingState.value.earnedTicket)
        assertEquals(1, ticketState.tickets)
        vm.exitActivity()

        finishScenario(SubjectKey.PANCASILA, scenarios.first())
        assertTrue(vm.scenarioState.value.earnedTicket)
        assertEquals(2, ticketState.tickets)

        // A new day allows more, after the pocket has room.
        audio.edit().putString("play_tickets_$cloudKey", "0|2000-01-01|2|2|1").commit()
        val art = topics(SubjectKey.SENI) { it == "create" || it == "reflect" }.first()
        open(SubjectKey.SENI, art)
        waitFor("create") { vm.homeState.value.screen == AppScreen.CREATE_REFLECT }
        vm.savePortfolioArtwork()
        waitFor("saved") { vm.createState.value.isSaved }
        assertTrue(vm.createState.value.earnedTicket)
        assertEquals(1, ticketState.tickets)
    }

    @Test
    fun switchedOffEarnsNothingAndKeepsWhatWasThere() {
        finishScenario(SubjectKey.PANCASILA, scenarios[0])
        assertEquals(1, ticketState.tickets)
        // Turning off only Susun Batik still earns tickets while Congklak is on.
        vm.setSusunBatikEnabled(false)
        assertFalse(ticketState.enabled)
        assertTrue(vm.homeState.value.congklak.enabled)
        finishScenario(SubjectKey.PANCASILA, scenarios[1])
        assertTrue(vm.scenarioState.value.earnedTicket)
        assertEquals(2, ticketState.tickets)

        // Turning off all six stops earning tickets and preserves existing tickets.
        vm.setCongklakEnabled(false)
        vm.setEngklekEnabled(false)
        vm.setLayanganEnabled(false)
        vm.setDamdamanEnabled(false)
        vm.setKelerengEnabled(false)
        vm.setSusunBatikDailyLimit(1)
        assertFalse(vm.homeState.value.congklak.enabled)
        assertFalse(vm.homeState.value.engklek.enabled)
        assertFalse(vm.homeState.value.layangan.enabled)
        assertFalse(vm.homeState.value.damdaman.enabled)
        assertFalse(vm.homeState.value.kelereng.enabled)
        finishScenario(SubjectKey.PANCASILA, scenarios[2])
        assertFalse(vm.scenarioState.value.earnedTicket)
        assertEquals(2, ticketState.tickets)
        vm.setSusunBatikEnabled(true)
        vm.setCongklakEnabled(true)
        vm.setEngklekEnabled(true)
        vm.setLayanganEnabled(true)
        vm.setDamdamanEnabled(true)
        vm.setKelerengEnabled(true)
        assertEquals(2, ticketState.tickets)
        assertEquals(1, ticketState.dailyLimit)
    }

    @Test
    fun congklakSharesTicketsAndOpensFreeWhenInProgress() {
        val today = DailyMissionEngine.todayDateKey()
        audio.edit().putString("play_tickets_$cloudKey", "2|$today|2|0|0").commit()
        vm.openCongklak()
        vm.onCongklakRoundStarted()
        assertEquals(1, vm.homeState.value.congklak.tickets)
        assertEquals(1, vm.homeState.value.susunBatik.tickets)
        assertEquals(1, vm.homeState.value.congklak.playedToday)

        val g = CongklakEngine.createGame()
        congklakPrefs.edit().putString(
            congklakSaveKey(cloudKey),
            CongklakSave(activeGame = g.copy(movesPlayed = 1)).toJsonString()
        ).commit()
        vm.onSusunBatikRoundStarted()
        assertEquals(0, vm.homeState.value.congklak.tickets)
        assertTrue(vm.homeState.value.congklak.inProgress)
        assertEquals(SusunBatikGate.OPEN, vm.homeState.value.congklak.gate)
    }

    @Test
    fun engklekSharesTicketsAndOpensFreeWhenInProgress() {
        val today = DailyMissionEngine.todayDateKey()
        audio.edit().putString("play_tickets_$cloudKey", "2|$today|2|0|0").commit()
        vm.openEngklek()
        vm.onEngklekRoundStarted()
        assertEquals(1, vm.homeState.value.engklek.tickets)
        assertEquals(1, vm.homeState.value.susunBatik.tickets)
        assertEquals(1, vm.homeState.value.congklak.tickets)

        val g = (EngklekEngine.tossDirectToTarget(EngklekEngine.createGame()) as TossOutcome.Hit).state
        engklekPrefs.edit().putString(
            engklekSaveKey(cloudKey),
            EngklekSave(activeGame = g).toJsonString()
        ).commit()
        vm.onEngklekRoundStarted()
        assertEquals(0, vm.homeState.value.engklek.tickets)
        assertTrue(vm.homeState.value.engklek.inProgress)
        assertEquals(SusunBatikGate.OPEN, vm.homeState.value.engklek.gate)
    }

    @Test
    fun layanganSharesTicketsAndOpensFreeWhenInProgress() {
        val today = DailyMissionEngine.todayDateKey()
        audio.edit().putString("play_tickets_$cloudKey", "2|$today|2|0|0").commit()
        vm.openLayangan()
        vm.onLayanganRoundStarted()
        assertEquals(1, vm.homeState.value.layangan.tickets)
        assertEquals(1, vm.homeState.value.susunBatik.tickets)
        assertEquals(1, vm.homeState.value.congklak.tickets)
        assertEquals(1, vm.homeState.value.engklek.tickets)

        val started = LayanganEngine.step(
            LayanganEngine.createGame(),
            LayanganInput(pulling = true, pullStrength = 0.8f),
            1f / 30f
        ).state
        layanganPrefs.edit().putString(
            layanganSaveKey(cloudKey),
            LayanganSave(activeGame = started).toJsonString()
        ).commit()
        vm.onLayanganRoundStarted()
        assertEquals(0, vm.homeState.value.layangan.tickets)
        assertTrue(vm.homeState.value.layangan.inProgress)
        assertEquals(SusunBatikGate.OPEN, vm.homeState.value.layangan.gate)
    }

    @Test
    fun damdamanSharesTicketsAndOpensFreeWhenInProgress() {
        val today = DailyMissionEngine.todayDateKey()
        audio.edit().putString("play_tickets_$cloudKey", "2|$today|2|0|0").commit()
        vm.openDamdaman()
        vm.onDamdamanRoundStarted()
        assertEquals(1, vm.homeState.value.damdaman.tickets)
        assertEquals(1, vm.homeState.value.susunBatik.tickets)
        assertEquals(1, vm.homeState.value.congklak.tickets)
        assertEquals(1, vm.homeState.value.engklek.tickets)
        assertEquals(1, vm.homeState.value.layangan.tickets)

        val fresh = DamdamanEngine.createGame()
        val moved = DamdamanEngine.applyMove(fresh, DamdamanEngine.legalMoves(fresh).first()).state
        damdamanPrefs.edit().putString(
            damdamanSaveKey(cloudKey),
            DamdamanSave(activeGame = moved).toJsonString()
        ).commit()
        vm.onDamdamanRoundStarted()
        assertEquals(0, vm.homeState.value.damdaman.tickets)
        assertTrue(vm.homeState.value.damdaman.inProgress)
        assertEquals(SusunBatikGate.OPEN, vm.homeState.value.damdaman.gate)
    }

    @Test
    fun kelerengSharesTicketsAndOpensFreeWhenInProgress() {
        val today = DailyMissionEngine.todayDateKey()
        audio.edit().putString("play_tickets_$cloudKey", "2|$today|2|0|0").commit()
        vm.openKelereng()
        vm.onKelerengRoundStarted()
        assertEquals(1, vm.homeState.value.kelereng.tickets)
        assertEquals(1, vm.homeState.value.susunBatik.tickets)
        assertEquals(1, vm.homeState.value.damdaman.tickets)

        val fresh = KelerengEngine.createGame()
        val shot = KelerengEngine.hintShot(fresh)!!
        val moved = KelerengEngine.applyShot(fresh, shot, recordFrames = false).state
        kelerengPrefs.edit().putString(
            kelerengSaveKey(cloudKey),
            KelerengSave(activeGame = moved).toJsonString()
        ).commit()
        vm.onKelerengRoundStarted()
        assertEquals(0, vm.homeState.value.kelereng.tickets)
        assertTrue(vm.homeState.value.kelereng.inProgress)
        assertEquals(SusunBatikGate.OPEN, vm.homeState.value.kelereng.gate)
    }

    @Test
    fun startedClothShowsAsInProgressAndStaysOpen() {
        val round = SusunBatikEngine.createRound(
            cloth = BatikClothCatalog.nextUnfinished(emptySet()),
            boardSize = SusunBatikEngine.BOARD_SIZE_PHONE,
            seed = 1L
        )
        fun store(moves: Int) {
            val save = SusunBatikSave(activeRound = round.copy(movesPlayed = moves))
            batik.edit().putString(susunBatikSaveKey(cloudKey), save.toJsonString()).commit()
            vm.openSusunBatik()
            vm.exitActivity()
        }
        store(0)
        assertFalse(ticketState.inProgress)
        store(1)
        assertTrue(ticketState.inProgress)
        assertEquals(SusunBatikGate.OPEN, ticketState.gate)

        batik.edit().putString(susunBatikSaveKey(cloudKey), "{not json").commit()
        audio.edit().putInt("play_tickets_$cloudKey", 7).putString("susun_batik_limit_$cloudKey", "x").commit()
        vm.openSusunBatik()
        assertFalse(ticketState.inProgress)
        assertEquals(0, ticketState.tickets)
        assertEquals(PlayTicketEngine.DEFAULT_DAILY_LIMIT, ticketState.dailyLimit)
    }

    @Test
    fun resetClearsTicketsAndSaveButKeepsParentSettings() {
        val key = cloudKey
        finishScenario(SubjectKey.PANCASILA, scenarios.first())
        batik.edit().putString(susunBatikSaveKey(key), SusunBatikSave().toJsonString()).commit()
        congklakPrefs.edit().putString(congklakSaveKey(key), CongklakSave().toJsonString()).commit()
        vm.setSusunBatikDailyLimit(1)
        vm.setSusunBatikEnabled(false)
        vm.setCongklakEnabled(false)
        vm.resetActiveChildProfile()
        waitFor("reset") { vm.homeState.value.screen == AppScreen.GRADE_PICKER }
        assertNull(audio.getString("play_tickets_$key", null))
        assertFalse(batik.contains(susunBatikSaveKey(key)))
        assertFalse(congklakPrefs.contains(congklakSaveKey(key)))
        assertEquals(1, audio.getInt("susun_batik_limit_$key", 0))
        assertFalse(audio.getBoolean("susun_batik_on_$key", true))
        assertFalse(audio.getBoolean("congklak_on_$key", true))
    }

    @Test
    fun deletingAChildClearsItsTicketsSaveAndSettings() {
        vm.createChildProfile("Adik", 1, "mint")
        waitFor("second child") {
            vm.homeState.value.childProfiles.size == 2 && vm.homeState.value.activeChildName == "Adik"
        }
        val child = vm.homeState.value.childProfiles.first { it.name == "Adik" }
        val key = child.cloudKey
        val today = DailyMissionEngine.todayDateKey()
        audio.edit().putString("play_tickets_$key", "2|$today|2|0|0").commit()
        batik.edit().putString(susunBatikSaveKey(key), SusunBatikSave().toJsonString()).commit()
        congklakPrefs.edit().putString(congklakSaveKey(key), CongklakSave().toJsonString()).commit()
        vm.setSusunBatikDailyLimit(1)
        vm.setCongklakEnabled(false)
        vm.deleteChildProfile(child.id)
        waitFor("deleted") { !audio.contains("play_tickets_$key") }
        assertFalse(audio.contains("susun_batik_limit_$key"))
        assertFalse(audio.contains("congklak_on_$key"))
        assertFalse(batik.contains(susunBatikSaveKey(key)))
        assertFalse(congklakPrefs.contains(congklakSaveKey(key)))
    }

    @Test
    fun freePlayOpensAllFiveGamesWithoutSpendingTickets() {
        val state = vm.homeState.value
        assertFalse(state.susunBatik.freePlay)
        assertEquals(SusunBatikGate.NO_TICKET, state.susunBatik.gate)

        vm.setMiniGameFreePlay(true)
        val free = vm.homeState.value
        listOf(free.susunBatik, free.congklak, free.engklek, free.layangan, free.damdaman, free.kelereng).forEach {
            assertTrue(it.freePlay)
            assertEquals(SusunBatikGate.OPEN, it.gate)
            assertTrue(it.canStartRound)
            assertFalse(it.limitReached)
        }

        vm.onSusunBatikRoundStarted()
        vm.onDamdamanRoundStarted()
        vm.onKelerengRoundStarted()
        val after = vm.homeState.value
        assertEquals(0, after.susunBatik.tickets)
        assertEquals(0, after.susunBatik.playedToday)
        assertEquals(0, after.damdaman.playedToday)
        assertEquals(0, after.kelereng.playedToday)

        vm.setMiniGameFreePlay(false)
        val normal = vm.homeState.value
        assertFalse(normal.susunBatik.freePlay)
        assertEquals(SusunBatikGate.NO_TICKET, normal.susunBatik.gate)
        assertFalse(normal.susunBatik.canStartRound)
    }
}
