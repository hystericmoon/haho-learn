package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import com.example.data.local.ChildProfileEntity
import com.example.data.model.CreateLesson
import com.example.data.model.PracticeItem
import com.example.data.model.ScenarioChoice
import com.example.data.model.ScenarioLesson
import com.example.data.model.ScenarioStep
import com.example.ui.components.ChildProfileDialog
import com.example.ui.components.HahoFeedbackSheet
import com.example.ui.components.HahoHintDialog
import com.example.ui.components.HahoKidLook
import com.example.ui.components.KidOutfit
import com.example.ui.components.KidStage
import com.example.ui.components.LocalHahoLook
import com.example.ui.components.PopUpBookOpeningOverlay
import com.example.ui.screens.CreateReflectScreen
import com.example.ui.screens.GradePickerScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ScenarioScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/**
 * Haho is the only learning friend: the places that show him, at the sizes that are tightest.
 * Set HAHO_KID_STUDIO_SHOTS to a folder to also get pictures.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class HahoFriendUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val batik = HahoKidLook(outfit = KidOutfit.BATIK, stage = KidStage.TEAL)

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun show(
        qualifiers: String,
        content: @Composable () -> Unit,
        check: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity {
                it.setContent {
                    HahoLearnTheme {
                        CompositionLocalProvider(LocalHahoLook provides batik) { content() }
                    }
                }
            }
            idle()
            check(scenario)
        }
    }

    private val sizes = mapOf(
        "360" to "+w360dp-h640dp-port-xhdpi",
        "891" to "+w891dp-h411dp-land-xhdpi",
        "1024" to "+w1024dp-h696dp-land-xhdpi"
    )

    @Test
    fun openingShowsNameAndOneBigHahoWithoutClipping() {
        sizes.forEach { (name, size) ->
            composeRule.mainClock.autoAdvance = false
            show(size, { PopUpBookOpeningOverlay(visible = true, onFinished = {}) }) { scenario ->
                composeRule.mainClock.advanceTimeBy(760)
                shadowOf(Looper.getMainLooper()).idle()
                shot(scenario, "opening-$name")
                composeRule.onNodeWithTag("popup_opening_haho", useUnmergedTree = true).assertIsDisplayed()
                composeRule.onNodeWithTag("haho_logo_name", useUnmergedTree = true).assertIsDisplayed()
                composeRule.onNodeWithText("Ketuk untuk langsung mulai").assertIsDisplayed()
                shot(scenario, "opening-$name")
            }
        }
    }

    @Test
    fun gradePickerKeepsTheNameOnlyLogo() {
        sizes.forEach { (name, size) ->
            show(size, { GradePickerScreen(currentKelas = 0, canCancel = false, onSelectKelas = {}, onCancel = {}) }) {
                composeRule.onNodeWithTag("haho_logo_name", useUnmergedTree = true).assertExists()
                shot(it, "picker-$name")
            }
        }
    }

    @Test
    fun profileSheetHasNoFriendChoice() {
        val children = listOf(
            ChildProfileEntity(id = 1L, name = "Hamid", selectedKelas = 1),
            ChildProfileEntity(id = 2L, name = "Aisyah", selectedKelas = 3)
        )
        sizes.forEach { (name, size) ->
            show(size, {
                ChildProfileDialog(
                    profiles = children,
                    activeChildId = 1L,
                    onDismiss = {},
                    onSwitchChild = {},
                    onCreateChild = { _, _, _, _ -> },
                    onDeleteChild = {},
                    activeKidLook = batik,
                    kidLooks = mapOf(1L to batik, 2L to HahoKidLook(outfit = KidOutfit.GARDEN)),
                    onOpenKidStudio = {}
                )
            }) {
                composeRule.onNodeWithText("Pilih Anak").assertIsDisplayed()
                composeRule.onNodeWithTag("child_row_haho_2", useUnmergedTree = true).assertIsDisplayed()
                composeRule.onNodeWithText("Ganti Seragam").performScrollTo().assertIsDisplayed()
                dialogShot("profiles-$name")
                composeRule.onNodeWithTag("open_add_child_form").performScrollTo().performClick()
                idle()
                composeRule.onNodeWithText("Pilih Teman Belajar").assertDoesNotExist()
                composeRule.onNodeWithTag("save_new_child_button").performScrollTo().assertIsDisplayed()
                dialogShot("profiles-new-$name")
            }
        }
    }

    @Test
    fun hintAndFeedbackShowHahoWithWords() {
        sizes.forEach { (name, size) ->
            show(size, { HahoHintDialog("Petunjuk Haho", "Hitung satu per satu, pelan-pelan.", {}) }) {
                composeRule.onNodeWithText("Petunjuk Haho").assertIsDisplayed()
                dialogShot("hint-$name")
            }
            show(size, {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HahoFeedbackSheet(true, true, "Tiga ditambah dua sama dengan lima.", "cp", "Lanjut", {})
                    HahoFeedbackSheet(true, false, "Coba hitung lagi dari angka tiga.", "cp", "Lanjut", {})
                }
            }) {
                composeRule.onNodeWithContentDescription("Haho ikut senang").assertExists()
                composeRule.onNodeWithContentDescription("Haho menyemangati").assertExists()
                shot(it, "feedback-$name")
            }
        }
    }

    @Test
    fun practiceResult() {
        sizes.forEach { (name, size) ->
            show(size, {
                PracticeScreen(
                    PracticeUiState(isSessionComplete = true, earnedStars = 2, originalItemCount = 5),
                    {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}
                )
            }) {
                composeRule.onNodeWithTag("session_complete_card").assertExists()
                shot(it, "result-$name")
            }
        }
    }

    @Test
    fun scenarioReflection() {
        val choice = ScenarioChoice("a", "Membantu", "Dimas tersenyum lega.", "Menolong itu baik.", "Sila ke-2")
        val step = ScenarioStep("s", "yard", listOf("Dimas"), "Dimas jatuh.", "Dimas jatuh.", "Apa yang kamu lakukan?", listOf(choice))
        val state = ScenarioUiState(lesson = ScenarioLesson("l", "cp", "Tolong Menolong", "Bagus.", listOf(step)), selectedChoice = choice)
        sizes.forEach { (name, size) ->
            show(size, { ScenarioScreen(state, {}, {}, {}, {}, {}, {}) }) {
                composeRule.onNodeWithContentDescription("Sahabat Haho menemani renungan").performScrollTo()
                composeRule.onNodeWithText("Renungan Haho: Menolong itu baik.").performScrollTo()
                shot(it, "scenario-$name")
            }
        }
        sizes.forEach { (name, size) ->
            show(size, { ScenarioScreen(state.copy(isComplete = true), {}, {}, {}, {}, {}, {}) }) {
                composeRule.onNodeWithContentDescription("Haho merayakan refleksi Pancasila").assertExists()
                shot(it, "scenario-done-$name")
            }
        }
    }

    @Test
    fun createAndReflect() {
        val lesson = CreateLesson(
            "c", "cp", "Gambar Daun", "Gambar sehelai daun.", "Gambar sehelai daun.", listOf("Gambar daun"),
            "none", listOf("Warna apa yang kamu pakai?"), listOf("Senang")
        )
        val state = CreateReflectUiState(lesson = lesson, isReflecting = true)
        sizes.forEach { (name, size) ->
            listOf("reflect" to state, "saved" to state.copy(isSaved = true)).forEach { (step, s) ->
                show(size, { CreateReflectScreen(s, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}) }) {
                    val words = if (s.isSaved) "Haho merayakan karyamu" else "Sahabat Haho bertanya tentang karyamu"
                    composeRule.onNodeWithContentDescription(words).performScrollTo().assertIsDisplayed()
                    shot(it, "$step-$name")
                }
            }
        }
    }

    private fun shot(scenario: ActivityScenario<ComponentActivity>, name: String) {
        scenario.onActivity { save(it.window.decorView, name) }
    }

    /** A dialog lives in its own window, so the activity's picture would not show it. */
    private fun dialogShot(name: String) {
        ShadowDialog.getLatestDialog()?.window?.decorView?.let { save(it, name) }
    }

    private fun save(view: View, name: String) {
        val out = System.getenv("HAHO_KID_STUDIO_SHOTS") ?: return
        if (view.width <= 0 || view.height <= 0) return
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val dir = File(out).apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
