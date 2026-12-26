package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.CurriculumTopic
import com.example.data.model.PracticeItem
import com.example.data.packs.ContentPackCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class NewFeaturesUnitTest {
    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun scrapbookPlacementsAreIsolatedPerSceneAndMigrateLegacyKey() {
        val prefs = context.getSharedPreferences("test_scrapbook_${System.nanoTime()}", Context.MODE_PRIVATE)
        val sawahStamp = ScrapbookPlacement("perahu_origami", 0.3f, 0.4f)
        val pantaiStamp = ScrapbookPlacement("pohon_zaitun", 0.7f, 0.5f)

        // Legacy single-key migration into active scene ("kebun")
        prefs.edit()
            .putString("scrapbook_scene_10", "kebun")
            .putString("scrapbook_items_10", ScrapbookCatalog.encodePlacements(listOf(sawahStamp)))
            .apply()

        val migratedSawah = ScrapbookPrefsStore.placementsFor(prefs, 10L, "kebun")
        assertEquals(listOf(sawahStamp), migratedSawah)
        assertFalse(prefs.contains("scrapbook_items_10"))

        // Pantai starts empty (no sticky stickers from Sawah)
        val initialPantai = ScrapbookPrefsStore.placementsFor(prefs, 10L, "pantai")
        assertTrue(initialPantai.isEmpty())

        // Saving in Pantai keeps Sawah intact
        ScrapbookPrefsStore.savePlacements(prefs, 10L, "pantai", listOf(pantaiStamp))
        assertEquals(listOf(sawahStamp), ScrapbookPrefsStore.placementsFor(prefs, 10L, "kebun"))
        assertEquals(listOf(pantaiStamp), ScrapbookPrefsStore.placementsFor(prefs, 10L, "pantai"))
    }

    @Test
    fun screenTimeEngineTracksLimitBonusUnlockAndDailyReset() {
        val today = "2026-12-26"
        val tomorrow = "2026-12-27"
        var state = ScreenTimeState(dailyLimitMinutes = 20, dateKey = today)
        assertFalse(state.isLimitReached)

        state = ScreenTimeEngine.addElapsedSeconds(state, 19 * 60 + 59, today)
        assertFalse(state.isLimitReached)

        state = ScreenTimeEngine.addElapsedSeconds(state, 1, today)
        assertTrue(state.isLimitReached)

        state = ScreenTimeEngine.grantBonusMinutes(state, 15, today)
        assertFalse(state.isLimitReached)
        assertEquals(15 * 60, state.remainingSeconds)

        state = ScreenTimeEngine.addElapsedSeconds(state, 20 * 60, today)
        assertTrue(state.isLimitReached)

        state = ScreenTimeEngine.unlockForToday(state, today)
        assertFalse(state.isLimitReached)

        val nextDay = ScreenTimeEngine.normalizeForDate(state, tomorrow)
        assertEquals(0, nextDay.usedSecondsToday)
        assertEquals(0, nextDay.bonusMinutesToday)
        assertFalse(nextDay.unlockedForToday)
        assertEquals(20, nextDay.dailyLimitMinutes)
    }

    @Test
    fun dailyMixIsDeterministicAndCoversMultipleSubjects() {
        fun sample(subj: SubjectKey, id: String, kelas: Int = 2) = DailyMixEntry(
            subject = subj,
            topic = CurriculumTopic(id = "t_$id", title = "Topik $id", kelas = kelas, order = 1, skills = emptyList(), itemsFile = "x.json"),
            item = PracticeItem(id = id, skillId = "s_$id", cpRef = "CP", type = "mcq", prompt = "Q $id", audioText = "Q $id", options = listOf("A", "B"), answer = "A", hint = "H", explanation = "E")
        )
        val candidates = listOf(
            sample(SubjectKey.MATEMATIKA, "m1"),
            sample(SubjectKey.MATEMATIKA, "m2"),
            sample(SubjectKey.BINDONESIA, "bi1"),
            sample(SubjectKey.IPAS, "ip1"),
            sample(SubjectKey.PAI, "p1"),
            sample(SubjectKey.PANCASILA, "pn1"),
            sample(SubjectKey.BINGGRIS, "en1", kelas = 4)
        )
        val mix1 = DailyMixEngine.buildDailyMix(candidates, childCloudKey = 7L, dateKey = "2026-12-26", targetKelas = 2, count = 5)
        val mix2 = DailyMixEngine.buildDailyMix(candidates, childCloudKey = 7L, dateKey = "2026-12-26", targetKelas = 2, count = 5)

        assertEquals(5, mix1.entries.size)
        assertEquals(mix1.entries.map { it.item.id }, mix2.entries.map { it.item.id })
        assertTrue(mix1.subjectCount >= 4)
        assertTrue(mix1.entries.all { it.topic.kelas == 2 })
    }

    @Test
    fun contentPackCatalogRejectsPathTraversalAndFormatsSizes() {
        val baseDir = File(context.cacheDir, "pack_test")
        assertTrue(ContentPackCatalog.isSafeEntryPath(baseDir, "stories/kisah_teladan.json"))
        assertFalse(ContentPackCatalog.isSafeEntryPath(baseDir, "../evil.json"))
        assertFalse(ContentPackCatalog.isSafeEntryPath(baseDir, "/etc/passwd"))
        assertEquals("0 KB", ContentPackCatalog.formatBytes(0L))
        assertEquals("1.5 MB", ContentPackCatalog.formatBytes(1_572_864L))
        assertTrue(ContentPackCatalog.defaultSelectedIds().contains("stories_pilot"))
    }

    @Test
    fun storyCatalogLoadsAll12ChildFilteredStories() {
        val stories = StoryCatalog.loadStories(context)
        assertEquals(12, stories.size)
        assertEquals(4, stories.count { it.category == "sirah" })
        assertEquals(4, stories.count { it.category == "sahabat" })
        assertEquals(4, stories.count { it.category == "ulama" })

        for (story in stories) {
            assertTrue("Category invalid for ${story.id}", story.category in StoryCatalog.VALID_CATEGORIES)
            assertTrue("Need >= 4 pages for ${story.id}", story.pages.size >= 4)
            assertTrue("Hikmah empty for ${story.id}", story.hikmah.isNotBlank())
            assertTrue("Source empty for ${story.id}", story.source.isNotBlank())
            for (page in story.pages) {
                assertTrue("Theme invalid for ${story.id}", page.sceneTheme in StoryCatalog.VALID_THEMES)
                assertTrue("Need >= 1 interactive prop for ${story.id}", page.props.isNotEmpty())
            }
        }
    }
}
