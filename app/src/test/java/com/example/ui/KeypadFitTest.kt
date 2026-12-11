package com.example.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.ReadingScreen
import com.example.ui.theme.HahoLearnTheme
import com.squareup.moshi.Moshi
import org.json.JSONArray
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Focused render of the practice keypad (extra key row) and reading screens.
 * Skipped unless env HAHO_KEYPAD_CHECK=1. Output: env HAHO_KEYPAD_OUT (default /tmp/keypad-check).
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class KeypadFitTest(private val device: String, private val qualifiers: String) {
    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun devices(): List<Array<Any>> = listOf(
            arrayOf("phone-small", "w360dp-h640dp-port-hdpi"),
            arrayOf("tabs2-land", "w1024dp-h696dp-land-xhdpi"),
            arrayOf("tabs2", "w768dp-h952dp-port-xhdpi"),
        )
    }

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val moshi = Moshi.Builder().build()
    private val assets = File("src/main/assets/content")

    private fun items(path: String): List<PracticeItem> {
        val arr = JSONArray(File(assets, path).readText())
        val ad = moshi.adapter(PracticeItem::class.java)
        return (0 until arr.length()).map { ad.fromJson(arr.getJSONObject(it).toString())!! }
    }

    private fun lesson(path: String) = moshi.adapter(ReadingLesson::class.java).fromJson(File(assets, path).readText())!!

    private fun practiceState(item: PracticeItem) = PracticeUiState(items = listOf(item), originalItemCount = 1, fase = "C")

    @Test
    fun render() {
        assumeTrue(System.getenv("HAHO_KEYPAD_CHECK") == "1")
        val out = File(System.getenv("HAHO_KEYPAD_OUT") ?: "/tmp/keypad-check").also { it.mkdirs() }
        RuntimeEnvironment.setQualifiers("+$qualifiers")
        val density = ApplicationProvider.getApplicationContext<android.content.Context>().resources.displayMetrics.density

        val mixed = items("matematika/items/mat-C-bil-04.json").first { it.id == "mat-C-bil-04-q4" }
        val decimal = items("matematika/items/mat-C-bil-05.json").first { it.id == "mat-C-bil-05-q5" }
        val arab = items("barab/items/arb-A-ket-01.json").first { it.type == "mcq" && it.options.any { o -> o.any { c -> c.code > 1500 } } }
        val simak = lesson("bindonesia/items/ind-A-simak-01.json")

        val cases = linkedMapOf<String, @androidx.compose.runtime.Composable () -> Unit>(
            "mixed-fraction" to { Practice(practiceState(mixed)) },
            "decimal-comma" to { Practice(practiceState(decimal)) },
            "arab-mcq" to { Practice(practiceState(arab)) },
            "simak-reading" to {
                ReadingScreen(
                    state = ReadingUiState(lesson = simak, fase = "A"),
                    onExit = {}, onSpeakPassage = {}, onSpeakQuestion = {}, onToggleHint = {},
                    onSelectOption = {}, onSubmit = {}, onContinue = {}, onReplay = {}
                )
            }
        )
        for ((name, content) in cases) {
            val scenario = ActivityScenario.launch(ComponentActivity::class.java)
            scenario.onActivity { act -> act.setContent { HahoLearnTheme { content() } } }
            repeat(4) { shadowOf(android.os.Looper.getMainLooper()).idle(); composeRule.waitForIdle(); Thread.sleep(80) }
            var bmp: android.graphics.Bitmap? = null
            scenario.onActivity { act ->
                val v = act.window.decorView
                val b = android.graphics.Bitmap.createBitmap(v.width, v.height, android.graphics.Bitmap.Config.ARGB_8888)
                v.draw(android.graphics.Canvas(b)); bmp = b
            }
            val png = File(out, "$device-$name.png")
            png.outputStream().use { bmp!!.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
            val root = composeRule.onRoot().fetchSemanticsNode()
            val findings = mutableListOf<String>()
            val rw = root.boundsInRoot.width; val rh = root.boundsInRoot.height
            fun lbl(n: SemanticsNode) = (n.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
                ?: n.config.getOrNull(SemanticsProperties.TestTag) ?: "?").take(40)
            fun walk(n: SemanticsNode) {
                val b = n.boundsInRoot
                if (b.width > 0 && b.height > 0) {
                    val clickable = n.config.contains(SemanticsActions.OnClick)
                    if (clickable && (b.width / density < 47.5f || b.height / density < 47.5f))
                        findings += "small ${lbl(n)} %.0fx%.0fdp".format(b.width / density, b.height / density)
                    if (b.left < -1 || b.right > rw + 1 || b.bottom > rh + 1 || b.top < -1)
                        findings += "offscreen ${lbl(n)} y=%.0f..%.0f x=%.0f..%.0f (root %.0fx%.0f dp)".format(b.top / density, b.bottom / density, b.left / density, b.right / density, rw / density, rh / density)
                    val rs = ArrayList<TextLayoutResult>()
                    n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(rs)
                    rs.firstOrNull()?.let { r ->
                        val cw = (0 until r.lineCount).maxOfOrNull { r.getLineRight(it) - r.getLineLeft(it) } ?: 0f
                        if ((0 until r.lineCount).any { r.isLineEllipsized(it) } || cw - r.size.width > 2f || r.multiParagraph.height - r.size.height > 2f)
                            findings += "text_clipped ${lbl(n)}"
                    }
                }
                n.children.forEach { walk(it) }
            }
            walk(root)
            // primary button visibility
            val btn = Regex("check_answer_button|reading_check|Periksa|Lanjut")
            fun hasBtn(n: SemanticsNode): Boolean =
                (n.config.getOrNull(SemanticsProperties.TestTag)?.let { btn.containsMatchIn(it) } == true) || n.children.any { hasBtn(it) }
            println("KEYPADCHECK $device $name btn=${hasBtn(root)} findings=${findings.distinct()}")
            scenario.close()
        }
    }

    @androidx.compose.runtime.Composable
    private fun Practice(state: PracticeUiState) {
        PracticeScreen(
            state = state, onExit = {}, onSpeakPrompt = {}, onToggleHint = {}, onSelectMcq = {},
            onAppendInput = {}, onBackspaceInput = {}, onClearInput = {}, onToggleOrder = {}, onResetOrder = {},
            onSelectMatchLeft = {}, onSelectMatchRight = {}, onSubmit = {}, onContinue = {}, onReplay = {}
        )
    }
}
