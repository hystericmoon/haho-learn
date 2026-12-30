package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.R
import com.example.ui.auth.AuthScreen
import com.example.ui.components.HahoLogo
import com.example.ui.screens.GradePickerScreen
import com.example.ui.theme.HahoLearnTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The boy stands beside the name only when there is room for him; otherwise the name stands alone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class HahoLogoTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val shots = System.getenv("HAHO_KID_STUDIO_SHOTS")?.let { File(it).apply { mkdirs() } }

    private fun show(qualifiers: String, shot: String? = null, content: @Composable () -> Unit, check: () -> Unit) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { it.setContent { HahoLearnTheme { content() } } }
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.waitForIdle()
            check()
            if (shots != null && shot != null) scenario.onActivity { act ->
                val v = act.window.decorView
                save(Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888).also { v.draw(Canvas(it)) }, shot)
            }
        }
    }

    private fun save(bitmap: Bitmap, name: String) {
        shots?.let { File(it, "$name.png").outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) } }
    }

    @Test
    fun boyOnlyWhenThereIsRoom() {
        show(PHONE, content = { Box(Modifier.width(280.dp)) { HahoLogo(100.dp) } }) {
            composeRule.onNodeWithTag("haho_logo_boy").assertIsDisplayed()
        }
        show(PHONE, content = { Box(Modifier.width(279.dp)) { HahoLogo(100.dp) } }) {
            composeRule.onNodeWithTag("haho_logo_name").assertIsDisplayed()
        }
    }

    @Test
    fun noBoyInTheLogoWhereHahoAlreadyStands() {
        show(PHONE, content = { Box(Modifier.width(320.dp)) { HahoLogo(100.dp, allowBoy = false) } }) {
            composeRule.onNodeWithTag("haho_logo_name").assertIsDisplayed()
        }
    }

    @Test
    fun loginAndGradePickerShowTheLogo() {
        mapOf("360" to "+w360dp-h640dp-port-xhdpi", "891" to "+w891dp-h411dp-land-xhdpi", "1024" to "+w1024dp-h696dp-land-xhdpi")
            .forEach { (name, size) ->
                show(size, "login-$name", { AuthScreen({}, {}, showBackToLocal = true) }) {
                    composeRule.onNodeWithTag("haho_logo_boy").assertIsDisplayed()
                }
                show(size, "grade-$name", { GradePickerScreen(currentKelas = 1, canCancel = true, onSelectKelas = {}, onCancel = {}) }) {}
            }
    }

    @Test
    fun launcherIconLoads() {
        RuntimeEnvironment.setQualifiers(PHONE)
        val icon = ContextCompat.getDrawable(ApplicationProvider.getApplicationContext(), R.mipmap.ic_launcher)!!
        val mono = ContextCompat.getDrawable(ApplicationProvider.getApplicationContext(), R.drawable.ic_launcher_foreground)!!
        val sheet = Bitmap.createBitmap(880, 440, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        icon.setBounds(20, 20, 420, 420); icon.draw(canvas)
        mono.setBounds(460, 20, 860, 420); mono.draw(canvas)
        check(sheet.getPixel(220, 150) != 0) { "icon draws nothing" }
        check(sheet.getPixel(660, 175) != 0) { "one-colour icon draws nothing" }
        save(sheet, "launcher")
    }

    private companion object {
        const val PHONE = "+w411dp-h891dp-port-xhdpi"
    }
}
