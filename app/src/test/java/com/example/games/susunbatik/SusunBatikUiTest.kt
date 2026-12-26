package com.example.games.susunbatik

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ActivityScenario
import com.example.ui.screens.StudioRoom
import com.example.ui.theme.HahoLearnTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class SusunBatikUiTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val renderDir: File by lazy {
        File("build/susun_batik_renders").apply { mkdirs() }
    }

    private fun idle() {
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
        // Allow IO preload coroutine to settle and trigger draw
        Thread.sleep(250)
        shadowOf(Looper.getMainLooper()).idle()
        composeRule.waitForIdle()
    }

    private fun capturePng(scenario: ActivityScenario<ComponentActivity>, fileName: String) {
        scenario.onActivity { activity ->
            val root = activity.window.decorView
            if (root.width > 0 && root.height > 0) {
                val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
                root.draw(Canvas(bmp))
                File(renderDir, fileName).outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            }
        }
    }

    @Test
    fun playScreen_phonePortrait360x780_has7x7BoardWithLargeCells() {
        RuntimeEnvironment.setQualifiers("w360dp-h780dp-xhdpi")
        val initialRound = SusunBatikEngine.createRound(
            cloth = BatikClothCatalog.allCloths.first(),
            boardSize = SusunBatikEngine.BOARD_SIZE_PHONE,
            seed = 77L
        ).copy(linesCleared = 4)
        val save = SusunBatikSave(activeRound = initialRound, hasPlayedOnce = true)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    HahoLearnTheme {
                        SusunBatikGame(
                            save = save,
                            onSave = {},
                            onRoundFinished = {},
                            onExit = {},
                            onSound = {},
                            reducedMotion = true
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("susun_batik_back_btn").assertIsDisplayed()
            composeRule.onNodeWithText("Batik Kawung").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_board").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_cloth_strip").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_0").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_1").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_2").assertIsDisplayed()

            // Verify 7x7 board width keeps every cell >= 48dp on 360dp wide phone
            val boardBounds = composeRule.onNodeWithTag("susun_batik_board").getUnclippedBoundsInRoot()
            val boardWidthDp = boardBounds.right.value - boardBounds.left.value
            val innerGridDp = boardWidthDp - 12f // 6dp teak frame each side
            val approxCellDp = innerGridDp / 7f
            assertTrue(
                "Expected cell >= 47.5dp on 360dp phone, got $approxCellDp (boardWidth=$boardWidthDp)",
                approxCellDp >= 47.5f
            )

            capturePng(scenario, "play_portrait_360x780.png")
        }
    }

    @Test
    fun playScreen_phoneLandscape780x360_rendersCleanlyWithoutOverlap() {
        RuntimeEnvironment.setQualifiers("w780dp-h360dp-land-xhdpi")
        val initialRound = SusunBatikEngine.createRound(
            cloth = BatikClothCatalog.allCloths[1], // Parang
            boardSize = SusunBatikEngine.BOARD_SIZE_PHONE,
            seed = 88L
        ).copy(linesCleared = 6)
        val save = SusunBatikSave(activeRound = initialRound, hasPlayedOnce = true)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    HahoLearnTheme {
                        SusunBatikGame(
                            save = save,
                            onSave = {},
                            onRoundFinished = {},
                            onExit = {},
                            onSound = {},
                            reducedMotion = true
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("susun_batik_board").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_cloth_strip").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_0").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_2").assertIsDisplayed()

            val boardBounds = composeRule.onNodeWithTag("susun_batik_board").getUnclippedBoundsInRoot()
            val trayBounds = composeRule.onNodeWithTag("susun_batik_tray_0").getUnclippedBoundsInRoot()
            assertTrue(
                "Expected tray to the right of board in landscape (boardRight=${boardBounds.right}, trayLeft=${trayBounds.left})",
                trayBounds.left.value >= boardBounds.right.value - 2f
            )

            capturePng(scenario, "play_phone_land_780x360.png")
        }
    }

    @Test
    fun playScreen_tabletLandscape1024x768_andFinishClothAndCollection() {
        RuntimeEnvironment.setQualifiers("w1024dp-h768dp-land-xhdpi")

        // Build an 8x8 board at 9 lines cleared, row 0 missing only cell (0,0), tray[0] = DOT_1
        val n = SusunBatikEngine.BOARD_SIZE_TABLET
        val cells = MutableList<BatikMotif?>(n * n) { null }
        for (c in 1 until n) cells[c] = BatikMotif.KAWUNG
        // Add a few varied motif tiles for rich visual preview
        cells[2 * n + 2] = BatikMotif.PARANG
        cells[2 * n + 3] = BatikMotif.TRUNTUM
        cells[3 * n + 4] = BatikMotif.MEGA_MENDUNG
        cells[4 * n + 1] = BatikMotif.CEPLOK
        cells[5 * n + 5] = BatikMotif.TAMBAL

        val nearFinishRound = SusunBatikRoundState(
            clothId = BatikClothCatalog.allCloths.first().id,
            boardSize = n,
            roundMotifs = listOf(BatikMotif.KAWUNG, BatikMotif.PARANG, BatikMotif.TRUNTUM, BatikMotif.MEGA_MENDUNG),
            cells = cells,
            tray = listOf(
                BatikTrayBlock(1L, BatikShape.DOT_1, BatikMotif.KAWUNG),
                BatikTrayBlock(2L, BatikShape.CORNER_TL, BatikMotif.PARANG),
                BatikTrayBlock(3L, BatikShape.SQUARE_2X2, BatikMotif.TRUNTUM)
            ),
            linesCleared = 9,
            movesPlayed = 20,
            seed = 1234L,
            nextBlockUid = 10L
        )
        val save = SusunBatikSave(
            finishedClothIds = setOf("parang_klasik", "truntum_klasik", "megamendung_biru_pesisir"),
            activeRound = nearFinishRound,
            hasPlayedOnce = true
        )

        val sounds = mutableListOf<SusunBatikSound>()
        var finishedClothId: String? = null

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    HahoLearnTheme {
                        SusunBatikGame(
                            save = save,
                            onSave = {},
                            onRoundFinished = { finishedClothId = it },
                            onExit = {},
                            onSound = { sounds += it },
                            reducedMotion = true
                        )
                    }
                }
            }
            idle()

            composeRule.onNodeWithTag("susun_batik_board").assertIsDisplayed()
            capturePng(scenario, "play_tablet_land_1024x768.png")

            // 1. Tap tray block 0 -> triggers PICK sound & Indonesian prompt
            composeRule.onNodeWithTag("susun_batik_tray_0").performClick()
            idle()
            composeRule.onNodeWithText("Sekarang pilih kotak di papan.").assertIsDisplayed()
            assertTrue(SusunBatikSound.PICK in sounds)

            // 2. Tap top-left cell (0,0) on the board -> finishes 10th line & shows Cloth Finished screen
            composeRule.onNodeWithTag("susun_batik_board").performTouchInput {
                click(Offset(width * 0.08f, height * 0.08f))
            }
            idle()

            composeRule.onNodeWithTag("susun_batik_finished_screen").assertIsDisplayed()
            composeRule.onNodeWithText("Kain batikmu selesai!").assertIsDisplayed()
            composeRule.onNodeWithText("Yogyakarta dan Surakarta").assertIsDisplayed()
            composeRule.onNodeWithText("Lihat Koleksi").assertIsDisplayed()
            composeRule.onNodeWithText("Selesai").assertIsDisplayed()
            assertEquals("kawung_klasik", finishedClothId)
            assertTrue(SusunBatikSound.CLOTH in sounds)
            capturePng(scenario, "cloth_finished_1024x768.png")

            // 3. Open Collection screen ("Koleksi Kain")
            composeRule.onNodeWithTag("susun_batik_view_collection_btn").performClick()
            idle()
            composeRule.onNodeWithTag("susun_batik_collection_screen").assertIsDisplayed()
            composeRule.onNodeWithText("Koleksi Kain").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_cloth_kawung_klasik").assertIsDisplayed()
            capturePng(scenario, "collection_1024x768.png")
        }
    }

    @Test
    fun playScreen_fontScale130_survivesWithoutCrash() {
        RuntimeEnvironment.setQualifiers("w360dp-h780dp-xhdpi")
        val save = SusunBatikSave(hasPlayedOnce = true)

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    val cur = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(cur.density, fontScale = 1.3f)) {
                        HahoLearnTheme {
                            SusunBatikGame(
                                save = save,
                                onSave = {},
                                onRoundFinished = {},
                                onExit = {},
                                onSound = {},
                                reducedMotion = true
                            )
                        }
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("susun_batik_board").assertIsDisplayed()
            composeRule.onNodeWithTag("susun_batik_tray_0").assertIsDisplayed()
        }
    }

    @Test
    fun studioRoom_displaysSusunBatikTileAlongsideExistingFourTiles() {
        RuntimeEnvironment.setQualifiers("w360dp-h780dp-xhdpi")
        var openedSusunBatik = false

        ActivityScenario.launch(ComponentActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.setContent {
                    HahoLearnTheme {
                        StudioRoom(
                            isWide = false,
                            onOpenFlashcards = {},
                            onOpenTracing = {},
                            onOpenVoiceStudio = {},
                            onOpenCoPlay = {},
                            onOpenSusunBatik = { openedSusunBatik = true }
                        )
                    }
                }
            }
            idle()
            composeRule.onNodeWithTag("open_flashcards_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("open_coplay_cta").assertIsDisplayed()
            composeRule.onNodeWithTag("studio_games_folder_cta").performScrollTo().performClick()
            idle()
            composeRule.onNodeWithTag("open_susun_batik_cta").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithText("Susun Batik").assertIsDisplayed()
            composeRule.onNodeWithText("Susun ubin jadi kain").assertIsDisplayed()
            composeRule.onNodeWithTag("open_susun_batik_cta").performClick()
            idle()
            assertTrue("Clicking Susun Batik tile should open game", openedSusunBatik)
        }
    }
}
