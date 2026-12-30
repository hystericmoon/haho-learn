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
        vm.openKidStudio()
        assertEquals(AppScreen.KID_STUDIO, vm.homeState.value.screen)
        vm.setKidLook(batik)
        vm.exitActivity()
        waitFor("home again") { vm.homeState.value.screen == AppScreen.HOME }

        val again = newViewModel()
        waitFor("saved look") { again.homeState.value.activeKidLook == batik }
    }

    @Test
    fun anotherChildHasTheirOwnLook() {
        val first = vm.homeState.value.activeChildId
        vm.setKidLook(batik)
        vm.createChildProfile("Aisyah", 2, "mint")
        waitFor("two children") { vm.homeState.value.childProfiles.size == 2 }
        vm.switchChildProfile(vm.homeState.value.childProfiles.first { it.name == "Aisyah" }.id)
        waitFor("second child") { vm.homeState.value.activeChildName == "Aisyah" }
        waitFor("default look") { vm.homeState.value.activeKidLook == HahoKidLook() }
        vm.switchChildProfile(first)
        waitFor("first look back") { vm.homeState.value.activeKidLook == batik }
    }

    @Test
    fun anOldTabletsBuddyChoiceIsIgnoredAndRowsKeepTheirOwnLooks() {
        val first = vm.homeState.value.activeChildId
        val cloudKey = vm.homeState.value.childProfiles.first { it.id == first }.cloudKey
        audio.edit().putString("paper_buddy_$cloudKey", "rocket").commit()
        vm.setKidLook(batik)

        // A restart with the old choice still on disk: it loads, and Haho is there as dressed.
        val again = newViewModel()
        waitFor("home") { again.homeState.value.screen == AppScreen.HOME }
        waitFor("saved look") { again.homeState.value.activeKidLook == batik }
        assertEquals("rocket", audio.getString("paper_buddy_$cloudKey", null))

        again.createChildProfile("Aisyah", 2, "mint")
        waitFor("two children") { again.homeState.value.childProfiles.size == 2 }
        val second = again.homeState.value.childProfiles.first { it.name == "Aisyah" }
        again.switchChildProfile(second.id)
        waitFor("second child") { again.homeState.value.activeChildName == "Aisyah" }
        waitFor("a look per child") {
            again.homeState.value.kidLooks == mapOf(first to batik, second.id to HahoKidLook())
        }
        val garden = HahoKidLook(outfit = KidOutfit.GARDEN)
        again.setKidLook(garden)
        assertEquals(mapOf(first to batik, second.id to garden), again.homeState.value.kidLooks)
        assertEquals(null, audio.getString("paper_buddy_${second.cloudKey}", null))

        again.deleteChildProfile(first)
        waitFor("old keys cleared") { audio.getString("paper_buddy_$cloudKey", null) == null }
    }
}
