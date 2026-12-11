package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import com.example.data.DynamicQuestionEngine
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import com.example.data.model.FaseCurriculum
import com.example.data.model.PracticeItem
import com.example.ui.components.ArabicScript
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArabicSubjectTest {

    private fun resource(name: String): String =
        javaClass.classLoader!!.getResourceAsStream(name)!!.bufferedReader().readText()

    @Test
    fun `migration 7 to 8 adds arabicEnabled defaulting to off`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE child_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "name TEXT NOT NULL, selectedKelas INTEGER NOT NULL, avatarColor TEXT NOT NULL, " +
                            "totalStars INTEGER NOT NULL, totalStickers INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                            "cloudKey INTEGER NOT NULL)"
                    )
                    db.execSQL("INSERT INTO child_profiles VALUES (1, 'Anak 1', 1, 'mint', 5, 0, 0, 123456)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
        HahoDatabase.MIGRATION_7_8.migrate(db)
        db.query("SELECT arabicEnabled, name, cloudKey FROM child_profiles").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
            assertEquals("Anak 1", c.getString(1))
            assertEquals(123456L, c.getLong(2))
        }
        db.close()
    }

    @Test
    fun `barab is hidden unless the child setting is on`() {
        for (fase in listOf("A", "B", "C")) {
            assertFalse(SubjectKey.BARAB in SubjectKey.availableFor(fase, paiApproved = true, arabicEnabled = false))
            assertFalse(SubjectKey.BARAB in SubjectKey.availableFor(fase, paiApproved = true))
            assertTrue(SubjectKey.BARAB in SubjectKey.availableFor(fase, paiApproved = false, arabicEnabled = true))
        }
        assertFalse(SubjectKey.BARAB.isAvailableIn("A", paiApproved = true, arabicEnabled = false))
        assertTrue(SubjectKey.BARAB.isAvailableIn("C", paiApproved = false, arabicEnabled = true))
        // The new switch does not change the other subjects.
        assertTrue(SubjectKey.MATEMATIKA in SubjectKey.availableFor("A", false, false))
    }

    @Test
    fun `repository loads barab only when asked and tolerates missing content`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HahoDatabase::class.java)
            .allowMainThreadQueries().build()
        val repo = CurriculumRepository(context, db.hahoDao())
        runBlocking {
            for (fase in listOf("A", "B", "C")) {
                val off = repo.loadAllCurriculaForFase(fase, includePai = true, includeArabic = false)
                assertFalse(SubjectKey.BARAB in off)
                // On: must not throw whether the barab folder is complete, partial, or absent.
                val on = repo.loadAllCurriculaForFase(fase, includePai = true, includeArabic = true)
                assertTrue(SubjectKey.MATEMATIKA in on)
                on[SubjectKey.BARAB]?.let { assertEquals("barab", it.subject) }
            }
        }
        db.close()
    }

    @Test
    fun `fixture curriculum and items parse with the new Arabic fields`() {
        val moshi = Moshi.Builder().build()
        val fase = moshi.adapter(FaseCurriculum::class.java).fromJson(resource("barab_fixture_fase_a.json"))
        assertNotNull(fase)
        assertEquals("barab", fase!!.subject)
        // The cp_ref prefix is the Kemenag decree: nothing may assume 046/H/KR/2025.
        assertFalse(fase.source.cp.startsWith("046"))

        val items = moshi.adapter<List<PracticeItem>>(
            Types.newParameterizedType(List::class.java, PracticeItem::class.java)
        ).fromJson(resource("barab_fixture_items.json"))!!
        assertEquals(2, items.size)
        assertEquals("ar", items[0].audioLang)
        assertEquals("كِتَابٌ", items[0].audioAr)
        assertEquals("kitabun", items[0].latin)
        assertNull(items[1].audioAr)
        assertNull(items[1].latin)

        // Barab items are never regenerated: the session is the bundled items, fields intact.
        val topic = fase.elements.first().topics.first()
        val session = DynamicQuestionEngine.prepareSessionItems(
            SubjectKey.BARAB, topic, items, kotlin.random.Random(3)
        )
        assertEquals(items.map { it.id }.toSet(), session.map { it.id }.toSet())
        assertEquals("كِتَابٌ", session.first { it.id == "arb-fx-001" }.audioAr)
    }

    @Test
    fun `arabic detection covers letters, harakat and mixed text`() {
        assertTrue(ArabicScript.containsArabic("كِتَابٌ"))
        assertTrue(ArabicScript.containsArabic("Apa arti كِتَابٌ?"))
        assertFalse(ArabicScript.containsArabic("Apa arti kata ini?"))
        assertFalse(ArabicScript.containsArabic(""))
        assertTrue(ArabicScript.isMostlyArabic("هَذَا كِتَابٌ"))
        assertFalse(ArabicScript.isMostlyArabic("Apa arti كِتَابٌ dalam bahasa Indonesia?"))
    }

    @Test
    fun `run splitting keeps spaces between Arabic words inside the Arabic run`() {
        val runs = ArabicScript.splitRuns("Arti هَذَا كِتَابٌ itu?")
        assertEquals(listOf("Arti ", "هَذَا كِتَابٌ", " itu?"), runs.map { it.text })
        assertEquals(listOf(false, true, false), runs.map { it.arabic })
        assertEquals("Arti هَذَا كِتَابٌ itu?", runs.joinToString("") { it.text })
        assertTrue(ArabicScript.splitRuns("Biasa saja").none { it.arabic })
        assertTrue(ArabicScript.splitRuns("").isEmpty())
    }
}
