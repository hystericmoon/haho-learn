package com.example.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import com.example.ui.components.HahoKidLook
import com.example.ui.components.HahoKidShip
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.io.File
import java.time.Duration

/** The sea on the real clock (Compose test rules freeze endless animations, so there is none here). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "+w411dp-h620dp-port-mdpi")
class SeaMotionTest {

    private fun sea(block: (ActivityScenario<ComponentActivity>) -> Unit) {
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            // From here frames come only as the clock is moved on; else the first idle runs until the sea rests.
            ShadowChoreographer.setPaused(true)
            ShadowChoreographer.setFrameDelay(Duration.ofMillis(20))
            scenario.onActivity { it.setContent { HahoKidShip(HahoKidLook(), "Haho", Modifier.fillMaxSize()) } }
            pass(100)
            block(scenario)
        }
    }

    /** Frame by frame, as on a tablet: one long jump would count as a single frame. */
    private fun pass(millis: Long) = repeat((millis / 20).toInt()) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20))
    }

    private fun ActivityScenario<ComponentActivity>.picture(): Bitmap {
        lateinit var bmp: Bitmap
        onActivity {
            val v = it.window.decorView
            bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
            v.draw(Canvas(bmp))
        }
        return bmp
    }

    private fun ActivityScenario<ComponentActivity>.tap() = onActivity {
        val now = SystemClock.uptimeMillis()
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            val event = MotionEvent.obtain(now, now, action, 200f, 300f, 0)
            it.window.decorView.dispatchTouchEvent(event)
            event.recycle()
        }
    }

    @Test
    fun movesThenRestsAndWakesOnTouch() = sea { screen ->
        val first = screen.picture()
        pass(2_000)
        assertFalse("the sea should move", first.sameAs(screen.picture()))
        pass(40_000)
        val rest = screen.picture()
        pass(2_000)
        assertTrue("the sea should rest", rest.sameAs(screen.picture()))
        screen.tap()
        pass(3_000)
        val awake = screen.picture()
        pass(500)
        assertFalse("a touch should wake the sea", awake.sameAs(screen.picture()))
    }

    @Test
    fun staysStillWithLessMotion() {
        Settings.Global.putFloat(
            RuntimeEnvironment.getApplication().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f
        )
        sea { screen ->
            val first = screen.picture()
            pass(3_000)
            screen.tap()
            pass(400)
            assertTrue(first.sameAs(screen.picture()))
        }
    }

    /** Frames for a video: HAHO_SEA_FRAMES=<folder>. */
    @Test
    fun frames() {
        val dir = System.getenv("HAHO_SEA_FRAMES")?.let { File(it).apply { mkdirs() } }
        assumeTrue(dir != null)
        sea { screen ->
            repeat(200) { i ->
                if (i == 90) screen.tap()
                screen.picture().let { bmp -> File(dir, "f%03d.jpg".format(i)).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) } }
                pass(40)
            }
        }
    }
}
