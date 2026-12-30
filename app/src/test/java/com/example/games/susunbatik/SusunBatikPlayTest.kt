package com.example.games.susunbatik

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import com.example.ui.theme.HahoLearnTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class SusunBatikPlayTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val renderDir: File by lazy {
        File("build/susun_batik_renders").apply { mkdirs() }
    }

    /**
     * Delivers anything posted while the activity was torn down. Robolectric drops pending
     * messages between tests, which would leave Compose's global snapshot sender stuck.
     */
    @After
    fun drainMainLooper() {
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** What the game told its host. */
    private class Host(initial: SusunBatikSave) {
        var save by mutableStateOf(initial)
        var started = 0
        val finished = mutableListOf<String>()
        var exits = 0

        val round: SusunBatikRoundState? get() = save.activeRound
    }

    private val size = SusunBatikEngine.BOARD_SIZE_PHONE

    private fun round(
        movesPlayed: Int = 0,
        linesCleared: Int = 0,
        clothId: String = "kawung_klasik",
        cells: List<BatikMotif?> = List(size * size) { null }
    ) = SusunBatikRoundState(
        clothId = clothId,
        boardSize = size,
        roundMotifs = listOf(BatikMotif.KAWUNG, BatikMotif.PARANG, BatikMotif.TRUNTUM, BatikMotif.CEPLOK),
        cells = cells,
        tray = listOf(
            BatikTrayBlock(1L, BatikShape.DOT_1, BatikMotif.KAWUNG),
            BatikTrayBlock(2L, BatikShape.DOT_1, BatikMotif.PARANG),
            BatikTrayBlock(3L, BatikShape.DOT_1, BatikMotif.TRUNTUM)
        ),
        linesCleared = linesCleared,
        movesPlayed = movesPlayed,
        seed = 5L,
        nextBlockUid = 10L
    )

    /** Tenth line: row 0 is missing only its first cell. */
    private fun nearFinishRound() = round(
        movesPlayed = 12,
        linesCleared = 9,
        cells = List(size * size) { if (it in 1 until size) BatikMotif.KAWUNG else null }
    )

    private fun save(activeRound: SusunBatikRoundState?, played: Boolean = true) =
        SusunBatikSave(activeRound = activeRound, hasPlayedOnce = played)

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    /** Moves the paused test clock, delivering state changes to the recomposer on the way. */
    private fun advance(millis: Long) {
        repeat((millis / 50L).toInt()) {
            shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeBy(50L)
        }
    }

    @Composable
    private fun Game(
        host: Host,
        reducedMotion: Boolean = true,
        canStartRound: Boolean = true,
        startInCollection: Boolean = false,
        dailyLimitReached: Boolean = false,
        touchExploration: Boolean = false,
        fontScale: Float = 1f
    ) {
        val current = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(current.density, fontScale)) {
            HahoLearnTheme {
                SusunBatikGameContent(
                    save = host.save,
                    onSave = { host.save = it },
                    onRoundFinished = { host.finished += it },
                    onExit = { host.exits++ },
                    onSound = {},
                    reducedMotion = reducedMotion,
                    touchExploration = touchExploration,
                    canStartRound = canStartRound,
                    onRoundStarted = { host.started++ },
                    startInCollection = startInCollection,
                    dailyLimitReached = dailyLimitReached
                )
            }
        }
    }

    private fun show(scenario: ActivityScenario<ComponentActivity>, content: @Composable () -> Unit) {
        scenario.onActivity { it.setContent { content() } }
        idle()
    }

    private fun play(
        qualifiers: String = "w360dp-h780dp-xhdpi",
        content: @Composable () -> Unit,
        test: (ActivityScenario<ComponentActivity>) -> Unit
    ) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            show(scenario, content)
            test(scenario)
        }
    }

    private fun boundsInRoot(tag: String): Rect =
        composeRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun trayCenter(index: Int): Offset = boundsInRoot("susun_batik_tray_$index").center

    /** Where the finger must be so that a 1-cell block floating 72dp above it is over the cell. */
    private fun fingerFor(row: Int, col: Int): Offset {
        val board = boundsInRoot("susun_batik_board")
        val density = composeRule.onNodeWithTag("susun_batik_board").fetchSemanticsNode().layoutInfo.density.density
        return Offset(
            board.left + board.width * (col + 0.5f) / size,
            board.top + board.width * (row + 0.5f) / size + 72f * density
        )
    }

    private fun dragToCell(tray: Int, row: Int, col: Int) {
        val from = trayCenter(tray)
        val to = fingerFor(row, col)
        composeRule.onNodeWithTag("susun_batik_root").performTouchInput {
            down(from)
            moveTo(to)
            up()
        }
        idle()
    }

    private fun pressBack(scenario: ActivityScenario<ComponentActivity>) {
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        idle()
    }

    private fun exists(tag: String) =
        composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun capturePng(scenario: ActivityScenario<ComponentActivity>, fileName: String) {
        scenario.onActivity { activity ->
            val root = activity.window.decorView
            if (root.width > 0 && root.height > 0) {
                val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(bmp))
                File(renderDir, fileName).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
            }
        }
    }

    // --- Dragging ---

    @Test
    fun drag_placesBlock_andStartsTheClothOnce() {
        val host = Host(save(round()))
        play(content = { Game(host) }) {
            dragToCell(0, 3, 3)
            assertEquals(BatikMotif.KAWUNG, host.round!!.cellAt(3, 3))
            dragToCell(1, 4, 4)
            assertEquals(BatikMotif.PARANG, host.round!!.cellAt(4, 4))
            assertEquals(1, host.started)
        }
    }

    @Test
    fun secondFinger_cannotStealTheDragOrPlaceAnything() {
        val host = Host(save(round()))
        play(content = { Game(host) }) {
            val first = trayCenter(0)
            val second = trayCenter(1)
            val third = trayCenter(2)
            val a = fingerFor(1, 1)
            val b = fingerFor(5, 5)
            composeRule.onNodeWithTag("susun_batik_root").performTouchInput {
                down(0, first)
                moveTo(0, a)
                down(1, second)
                moveTo(1, b)
                down(2, third)
                up(2) // a tray tap during a drag is ignored
                up(1)
                up(0)
            }
            idle()

            val after = host.round!!
            assertEquals(1, after.movesPlayed)
            assertEquals(BatikMotif.KAWUNG, after.cellAt(1, 1))
            assertNull(after.cellAt(5, 5))
            assertNotNull(after.tray[1])
            assertFalse(exists("susun_batik_status_pill"))
        }
    }

    @Test
    fun cancelledDrag_isCleared_soTheNextDragWorks() {
        val host = Host(save(round()))
        play(content = { Game(host) }) {
            val from = trayCenter(0)
            val to = fingerFor(2, 2)
            composeRule.onNodeWithTag("susun_batik_root").performTouchInput {
                down(from)
                moveTo(to)
                cancel()
            }
            idle()
            assertEquals(0, host.round!!.movesPlayed)

            dragToCell(1, 3, 3)
            assertEquals(BatikMotif.PARANG, host.round!!.cellAt(3, 3))
            assertNull(host.round!!.cellAt(2, 2))
        }
    }

    @Test
    fun drag_doesNotSurviveLeavingThePlayScreen() {
        val host = Host(save(round()))
        play(content = { Game(host) }) { scenario ->
            val from = trayCenter(0)
            val to = fingerFor(2, 2)
            val strip = boundsInRoot("susun_batik_cloth_strip").center
            composeRule.onNodeWithTag("susun_batik_root").performTouchInput {
                down(0, from)
                moveTo(0, to)
                down(1, strip)
                up(1)
            }
            idle()
            composeRule.onNodeWithTag("susun_batik_collection_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_collection_screen").performTouchInput { up(0) }
            pressBack(scenario)

            assertEquals(0, host.round?.movesPlayed ?: 0)
            dragToCell(1, 3, 3)
            assertEquals(1, host.round!!.movesPlayed)
        }
    }

    @Test
    fun heldBlock_needsNoFramesAfterItHasGrown() {
        val controller = SusunBatikMotionController()
        val block = BatikTrayBlock(1L, BatikShape.DOT_1, BatikMotif.KAWUNG)
        assertTrue(controller.startDrag(0, block, Offset.Zero, isTouch = true))
        assertFalse("only one drag at a time", controller.startDrag(1, block, Offset.Zero, isTouch = true))
        assertTrue(controller.hasRunningFrameLoop())
        controller.stepAnimations(1_000_000_000L)
        controller.stepAnimations(1_200_000_000L)
        assertFalse(controller.hasRunningFrameLoop())

        controller.cancelDrag(1) // not the owner
        assertTrue(controller.isDragging)
        controller.cancelDrag(0)
        assertFalse(controller.isDragging)

        controller.startHint(0, GridCell(0, 0))
        controller.stepAnimations(2_000_000_000L)
        controller.stepAnimations(4_100_000_000L)
        assertTrue(controller.isHintResting)
        assertFalse("the idle gap must not run frames", controller.hasRunningFrameLoop())
    }

    // --- Finishing ---

    @Test
    fun finishingACloth_savesAtOnce_thenCelebratesAfterTheFlight() {
        val host = Host(save(nearFinishRound()))
        play(content = { Game(host, reducedMotion = false) }) {
            composeRule.onNodeWithTag("susun_batik_tray_0").performClick()
            idle()
            composeRule.mainClock.autoAdvance = false
            val target = fingerFor(0, 0)
            val board = boundsInRoot("susun_batik_board")
            val cell = Offset(board.width * 0.5f / size, target.y - fingerFor(0, 0).y + board.width * 0.5f / size)
            composeRule.onNodeWithTag("susun_batik_board").performTouchInput { click(cell) }
            advance(300L)

            assertEquals(listOf("kawung_klasik"), host.finished)
            assertNull(host.round)
            assertTrue("kawung_klasik" in host.save.finishedClothIds)
            assertFalse(exists("susun_batik_finished_screen"))
            // Input is ignored while the last line flies.
            composeRule.onNodeWithTag("susun_batik_tray_1").performClick()
            composeRule.onNodeWithTag("susun_batik_cloth_strip").performClick()
            advance(100L)
            assertFalse(exists("susun_batik_collection_screen"))

            advance(600L)
            composeRule.mainClock.autoAdvance = true
            idle()
            composeRule.onNodeWithTag("susun_batik_finished_screen").assertIsDisplayed()
            assertEquals(1, host.finished.size)
            assertEquals(0, host.started)
        }
    }

    @Test
    fun backDuringTheFlight_keepsTheClothAndSavesNoFinishedRound() {
        val host = Host(save(nearFinishRound()))
        play(content = { Game(host, reducedMotion = false) }) { scenario ->
            composeRule.onNodeWithTag("susun_batik_tray_0").performClick()
            idle()
            composeRule.mainClock.autoAdvance = false
            val board = boundsInRoot("susun_batik_board")
            val cell = board.width * 0.5f / size
            composeRule.onNodeWithTag("susun_batik_board").performTouchInput { click(Offset(cell, cell)) }
            advance(200L)
            scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            composeRule.mainClock.autoAdvance = true
            idle()

            assertEquals(1, host.exits)
            assertNull(host.round)
            assertTrue("kawung_klasik" in host.save.finishedClothIds)
        }
    }

    // --- First hint ---

    @Test
    fun firstHint_isShownInThePill_untilTheFirstTouch() {
        val host = Host(SusunBatikSave())
        play(content = { Game(host) }) {
            composeRule.mainClock.advanceTimeBy(600L)
            idle()
            composeRule.onNodeWithText(SusunBatikStrings.FIRST_HINT).assertIsDisplayed()
            composeRule.mainClock.advanceTimeBy(5_000L)
            composeRule.onNodeWithText(SusunBatikStrings.FIRST_HINT).assertIsDisplayed()

            composeRule.onNodeWithTag("susun_batik_tray_0").performClick()
            idle()
            composeRule.onNodeWithText(SusunBatikStrings.BLOCK_SELECTED).assertIsDisplayed()
        }
    }

    // --- Collection rules ---

    @Test
    fun clothInProgress_canOnlyBeContinued() {
        val host = Host(save(round(movesPlayed = 4)))
        play(content = { Game(host, startInCollection = true, canStartRound = false) }) { scenario ->
            composeRule.onNodeWithTag("susun_batik_cloth_parang_klasik").performClick()
            idle()
            composeRule.onNodeWithText(SusunBatikStrings.FINISH_CURRENT_FIRST).assertIsDisplayed()
            assertFalse(exists("susun_batik_inspect_play_btn"))

            // Back closes the large cloth first.
            pressBack(scenario)
            assertFalse(exists("susun_batik_inspect_close_btn"))
            composeRule.onNodeWithTag("susun_batik_collection_screen").assertIsDisplayed()
            assertEquals(0, host.exits)

            composeRule.onNodeWithTag("susun_batik_cloth_kawung_klasik").performClick()
            idle()
            composeRule.onNodeWithTag("susun_batik_inspect_play_btn").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("susun_batik_board").assertIsDisplayed()
            assertEquals(round(movesPlayed = 4), host.round)
            assertEquals(0, host.started)
        }
    }

    @Test
    fun withoutATicket_collectionOffersNoMain_andBackExits() {
        val host = Host(save(null))
        play(content = { Game(host, startInCollection = true, canStartRound = false) }) { scenario ->
            composeRule.onNodeWithTag("susun_batik_cloth_kawung_klasik").performClick()
            idle()
            composeRule.onNodeWithText(SusunBatikStrings.NEED_TICKET).assertIsDisplayed()
            assertFalse(exists("susun_batik_inspect_play_btn"))
            pressBack(scenario)
            assertEquals(0, host.exits)
            pressBack(scenario)
            assertEquals(1, host.exits)
            assertFalse(exists("susun_batik_board"))
        }
    }

    @Test
    fun withoutATicket_placingABlockStartsNoRound() {
        val host = Host(save(round()))
        play(content = { Game(host, canStartRound = false) }) {
            dragToCell(0, 3, 3)
            assertEquals(0, host.round!!.movesPlayed)
            assertEquals(0, host.started)
            composeRule.onNodeWithText(SusunBatikStrings.NEED_TICKET).assertIsDisplayed()
        }
    }

    @Test
    fun dailyLimitReached_saysTomorrowInsteadOfAskingForTickets() {
        val host = Host(save(round()))
        play(content = { Game(host, canStartRound = false, dailyLimitReached = true) }) {
            dragToCell(0, 3, 3)
            assertEquals(0, host.started)
            composeRule.onNodeWithText(SusunBatikStrings.PLAY_AGAIN_TOMORROW).assertIsDisplayed()
            assertFalse(composeRule.onAllNodesWithText(SusunBatikStrings.NEED_TICKET).fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun ticketTakenAwayWhilePlaying_isRespectedByTheNextDrag() {
        val host = Host(save(round()))
        var allowed by mutableStateOf(true)
        play(content = { Game(host, canStartRound = allowed) }) {
            allowed = false
            idle()
            dragToCell(0, 3, 3)
            assertEquals(0, host.round!!.movesPlayed)
            assertEquals(0, host.started)
        }
    }

    // --- Rotation ---

    /** Sets its content in onCreate like a real activity, so saved state comes back. */
    class RecreatableActivity : ComponentActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setContent { content() }
        }

        companion object {
            var content: @Composable () -> Unit = {}
        }
    }

    @Test
    fun recreatedActivity_keepsTheScreenAndTheInspectedCloth() {
        RuntimeEnvironment.setQualifiers("w360dp-h780dp-xhdpi")
        val host = Host(save(round(movesPlayed = 2)))
        RecreatableActivity.content = { Game(host) }
        Robolectric.buildActivity(RecreatableActivity::class.java).use { activity ->
            activity.setup()
            idle()
            composeRule.onNodeWithTag("susun_batik_cloth_strip").performClick()
            idle()
            composeRule.onNodeWithTag("susun_batik_cloth_parang_klasik").performClick()
            idle()

            activity.recreate()
            idle()
            composeRule.onNodeWithTag("susun_batik_inspect_close_btn").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText(SusunBatikStrings.FINISH_CURRENT_FIRST).assertIsDisplayed()
            assertEquals(0, host.started)
        }
        RecreatableActivity.content = {}
    }

    // --- TalkBack ---

    @Test
    fun forcedTouchExploration_cellsDescribeThemselves_andPlaceABlock() {
        val host = Host(save(round()))
        play(content = { Game(host, touchExploration = true) }) {
            composeRule.onNodeWithContentDescription("Baris 2, kolom 3, kosong").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_0").performClick()
            idle()
            composeRule.onNodeWithTag("susun_batik_cell_1_2").performSemanticsAction(SemanticsActions.OnClick)
            idle()
            assertEquals(BatikMotif.KAWUNG, host.round!!.cellAt(1, 2))
            composeRule.onNodeWithContentDescription("Baris 2, kolom 3, ubin Kawung").assertIsDisplayed()
        }
    }

    @Test
    fun withoutTouchExploration_thereAreNoCellNodes() {
        val host = Host(save(round()))
        play(content = { Game(host) }) {
            assertFalse(exists("susun_batik_cell_0_0"))
        }
    }

    // --- Phone landscape ---

    private fun assertPhoneLandscapeLayout(fontScale: Float, png: String) {
        val host = Host(save(round(movesPlayed = 3, linesCleared = 6, clothId = "megamendung_biru_pesisir")))
        play("w780dp-h360dp-land-xhdpi", { Game(host, touchExploration = true, fontScale = fontScale) }) { scenario ->
            val cell = composeRule.onNodeWithTag("susun_batik_cell_0_0").getUnclippedBoundsInRoot()
            val cellDp = cell.right.value - cell.left.value
            assertTrue("Expected cell >= 44dp, got $cellDp", cellDp >= 44f)

            val tags = listOf(
                "susun_batik_back_btn", "susun_batik_title", "susun_batik_cloth_strip", "susun_batik_board",
                "susun_batik_tray_0", "susun_batik_tray_1", "susun_batik_tray_2"
            )
            val root = boundsInRoot("susun_batik_root")
            val bounds = tags.associateWith { boundsInRoot(it) }
            for ((i, a) in tags.withIndex()) {
                val r = bounds.getValue(a)
                composeRule.onNodeWithTag(a).assertIsDisplayed()
                assertTrue(
                    "$a is cut off: $r in $root",
                    r.left >= 0f && r.top >= 0f && r.right <= root.right && r.bottom <= root.bottom
                )
                for (b in tags.drop(i + 1)) {
                    assertFalse("$a overlaps $b", r.overlaps(bounds.getValue(b)))
                }
            }
            capturePng(scenario, png)
        }
    }

    @Test
    fun phoneLandscape_hasLargeCellsAndNoOverlap() {
        assertPhoneLandscapeLayout(1f, "phone_land_columns_780x360.png")
    }

    @Test
    fun phoneLandscape_fontScale130_hasNoOverlap() {
        assertPhoneLandscapeLayout(1.3f, "phone_land_font130_780x360.png")
    }

    // --- Art cache ---

    @Test
    fun artCache_isBoundedAndKeepsSizesApart() = runBlocking {
        val limit = 1_000_000
        val cache = SusunBatikArtCache(RuntimeEnvironment.getApplication().resources, limit)
        for (cloth in BatikClothCatalog.allCloths.take(10)) {
            assertNotNull(cache.getOrLoadCloth(cloth, maxEdgePx = 440))
            assertTrue("cache holds ${cache.clothBytesInUse()}", cache.clothBytesInUse() <= limit)
        }
        assertNull("the oldest cloth is evicted", cache.peekCloth(BatikClothCatalog.allCloths[0].id, 440))

        val large = SusunBatikArtCache(
            RuntimeEnvironment.getApplication().resources,
            SusunBatikArtCache.DEFAULT_CLOTH_CACHE_BYTES
        )
        val cloth = BatikClothCatalog.allCloths.first()
        val thumb = large.getOrLoadCloth(cloth, maxEdgePx = 440)!!.asAndroidBitmap()
        assertNull("a thumbnail must not serve a large view", large.peekCloth(cloth.id, 896))
        val full = large.getOrLoadCloth(cloth, maxEdgePx = 896)!!.asAndroidBitmap()
        // batik_cloth_*.webp are now 2560x1600: maxEdge 440 -> sample 4 (640x400), maxEdge 896 -> sample 2 (1280x800).
        assertEquals(640, thumb.width)
        assertEquals(1280, full.width)
        assertEquals(Bitmap.Config.RGB_565, full.config)
    }
}
