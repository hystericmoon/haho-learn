package com.example.ui

import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import com.example.data.update.AppUpdateManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** "Ulang Soal" with a real view model and database: missed questions first, then what is due. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReviewStartViewModelTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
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
        val audio = context.getSharedPreferences("haho_audio_prefs", Context.MODE_PRIVATE)
        audio.edit().clear().putBoolean("use_gemini_tts", false).commit()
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
            currentUserDisplayName = null
        )
        waitFor("grade picker") { vm.homeState.value.screen == AppScreen.GRADE_PICKER }
        vm.selectKelas(1)
        waitFor("home") { vm.homeState.value.screen == AppScreen.HOME && vm.homeState.value.curriculum != null }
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

    private val drill by lazy {
        vm.homeState.value.curriculum!!.elements.flatMap { it.topics }.first { it.primaryActivityType == "drill" }
    }

    private fun makeDue() {
        runBlocking(Dispatchers.IO) {
            repo.recordSkillAttempt(
                vm.homeState.value.activeChildId, drill.skills.first().id, SubjectKey.MATEMATIKA.id, "A", false
            )
        }
        waitFor("a due skill") { vm.homeState.value.dueReviewSkills.isNotEmpty() }
    }

    private fun miss(topicId: String) {
        runBlocking(Dispatchers.IO) {
            repo.recordMistake(vm.homeState.value.activeChildId, "x", topicId, SubjectKey.MATEMATIKA.id, "A")
        }
        waitFor("a mistake") { vm.homeState.value.mistakeCount == 1 }
    }

    private fun startedReview(): String {
        vm.startReview()
        waitFor("practice") { vm.homeState.value.screen == AppScreen.PRACTICE }
        return vm.practiceState.value.elementId
    }

    @Test
    fun missedQuestionsComeFirst() {
        makeDue()
        miss(drill.id)
        assertEquals("mistake_pocket", startedReview())
    }

    @Test
    fun withNoMistakesTheDueSkillsAreReviewed() {
        makeDue()
        assertEquals("spaced_review", startedReview())
    }

    @Test
    fun mistakesThatCannotBeRebuiltStillLeadToTheDueSkills() {
        makeDue()
        runBlocking(Dispatchers.IO) {
            repo.recordMistake(vm.homeState.value.activeChildId, "x", "gone", "no-such-subject", "A")
        }
        waitFor("a mistake") { vm.homeState.value.mistakeCount == 1 }
        assertEquals("spaced_review", startedReview())
    }
}
