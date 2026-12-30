package com.example.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.audio.IndonesianTtsSpeaker
import com.example.data.CurriculumRepository
import com.example.data.local.HahoDatabase
import com.example.data.update.AppUpdateManager
import com.example.ui.components.HahoKidLook
import com.example.ui.components.KidOutfit
import com.example.ui.components.KidScarfColor
import com.example.ui.components.PaperBuddy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Real view model and database: each child keeps their own look, and it survives a restart. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KidLookViewModelTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var audio: SharedPreferences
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
        repo = CurriculumRepository(context, HahoDatabase.getInstance(context).hahoDao())
        runBlocking(Dispatchers.IO) {
            repo.ensureDefaultChildProfile()
            repo.setAutoUpdateEnabled(false)
        }
        vm = newViewModel()
        waitFor("grade picker") { vm.homeState.value.screen == AppScreen.GRADE_PICKER }
        vm.selectKelas(1)
        waitFor("home") { vm.homeState.value.screen == AppScreen.HOME && vm.homeState.value.curriculum != null }
    }

    private fun newViewModel() = HahoViewModel(
        repository = repo,
        cloudSyncRepository = null,
        updateManager = AppUpdateManager(context),
        speaker = IndonesianTtsSpeaker(context),
        audioPrefs = audio,
        currentUserId = "",
        currentUserEmail = null,
        currentUserDisplayName = null
    )

    private fun waitFor(what: String, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            if (cond()) return
            Thread.sleep(20)
        }
        throw AssertionError("Timed out waiting for $what")
    }

    private val batik = HahoKidLook(outfit = KidOutfit.BATIK, scarfColor = KidScarfColor.GREEN)

    @Test
    fun dressingSavesAtOnceAndSurvivesARestart() {
        assertEquals(PaperBuddy.ORIGAMI_BOAT, vm.homeState.value.activePaperBuddy)
        vm.openKidStudio()
        assertEquals(AppScreen.KID_STUDIO, vm.homeState.value.screen)
        vm.setKidLook(batik)
        assertEquals("dressing alone does not swap the buddy", PaperBuddy.ORIGAMI_BOAT, vm.homeState.value.activePaperBuddy)
        vm.wearKid()
        waitFor("home again") { vm.homeState.value.screen == AppScreen.HOME }

        val again = newViewModel()
        waitFor("saved look") { again.homeState.value.activeKidLook == batik }
        assertEquals(PaperBuddy.HAHO_KID, again.homeState.value.activePaperBuddy)
    }

    @Test
    fun anotherChildHasTheirOwnLook() {
        val first = vm.homeState.value.activeChildId
        vm.setKidLook(batik)
        vm.createChildProfile("Aisyah", 2, "mint", paperBuddy = PaperBuddy.HAHO_KID)
        waitFor("two children") { vm.homeState.value.childProfiles.size == 2 }
        vm.switchChildProfile(vm.homeState.value.childProfiles.first { it.name == "Aisyah" }.id)
        waitFor("second child") { vm.homeState.value.activeChildName == "Aisyah" }
        waitFor("default look") { vm.homeState.value.activeKidLook == HahoKidLook() }
        vm.switchChildProfile(first)
        waitFor("first look back") { vm.homeState.value.activeKidLook == batik }
    }
}
