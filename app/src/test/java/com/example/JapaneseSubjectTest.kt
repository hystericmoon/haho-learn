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
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JapaneseSubjectTest {

    @Test
    fun `migration 10 to 11 adds japaneseEnabled defaulting to off while preserving data`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(10) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE child_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "name TEXT NOT NULL, selectedKelas INTEGER NOT NULL, avatarColor TEXT NOT NULL, " +
                            "totalStars INTEGER NOT NULL, totalStickers INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                            "cloudKey INTEGER NOT NULL, arabicEnabled INTEGER NOT NULL DEFAULT 0, " +
                            "schoolType TEXT NOT NULL DEFAULT 'sd_umum', " +
                            "bainaYadaikEnabled INTEGER NOT NULL DEFAULT 0)"
                    )
                    db.execSQL(
                        "INSERT INTO child_profiles VALUES " +
                            "(1, 'Hamid', 2, 'mint', 12, 3, 1000, 999888, 1, 'sd_umum', 0)"
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
        HahoDatabase.MIGRATION_10_11.migrate(db)
        db.query("SELECT japaneseEnabled, name, arabicEnabled, bainaYadaikEnabled, cloudKey FROM child_profiles").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
            assertEquals("Hamid", c.getString(1))
            assertEquals(1, c.getInt(2))
            assertEquals(0, c.getInt(3))
            assertEquals(999888L, c.getLong(4))
        }
        db.close()
    }

    @Test
    fun `bjepang defaults off and toggles on per child without affecting other children`() {
        for (fase in listOf("A", "B", "C")) {
            assertFalse(SubjectKey.BJEPANG in SubjectKey.availableFor(fase, paiApproved = true))
            assertFalse(
                SubjectKey.BJEPANG in SubjectKey.availableFor(
                    fase = fase,
                    paiApproved = true,
                    arabicEnabled = true,
                    bainaYadaikEnabled = true,
                    japaneseEnabled = false
                )
            )
            assertTrue(
                SubjectKey.BJEPANG in SubjectKey.availableFor(
                    fase = fase,
                    paiApproved = false,
                    arabicEnabled = false,
                    bainaYadaikEnabled = false,
                    japaneseEnabled = true
                )
            )
        }
        assertFalse(SubjectKey.BJEPANG.isAvailableIn("A", paiApproved = true, japaneseEnabled = false))
        assertTrue(SubjectKey.BJEPANG.isAvailableIn("C", paiApproved = false, japaneseEnabled = true))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HahoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val repo = CurriculumRepository(context, db.hahoDao())
        runBlocking {
            val childAId = repo.createChildProfile("Aisyah", 2, "mint")
            val childBId = repo.createChildProfile("Umar", 4, "sky")
            assertFalse(repo.getChildProfileOnce(childAId)!!.japaneseEnabled)
            assertFalse(repo.getChildProfileOnce(childBId)!!.japaneseEnabled)

            repo.setJapaneseEnabled(childAId, true)
            val refreshedA = repo.getChildProfileOnce(childAId)!!
            val refreshedB = repo.getChildProfileOnce(childBId)!!
            assertTrue(refreshedA.japaneseEnabled)
            assertFalse(refreshedB.japaneseEnabled)

            val offCurricula = repo.loadAllCurriculaForFase("A", includePai = true, includeJapanese = false)
            assertFalse(SubjectKey.BJEPANG in offCurricula)

            val onCurricula = repo.loadAllCurriculaForFase("A", includePai = true, includeJapanese = true)
            assertTrue(SubjectKey.BJEPANG in onCurricula)
            assertEquals("bjepang", onCurricula[SubjectKey.BJEPANG]?.subject)
        }
        db.close()
    }

    @Test
    fun `all bjepang curriculum files load cleanly with 14 topics and 20 items each`() {
        val moshi = Moshi.Builder().build()
        val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
        val itemsAdapter = moshi.adapter<List<PracticeItem>>(
            Types.newParameterizedType(List::class.java, PracticeItem::class.java)
        )
        val dir = File("src/main/assets/content/bjepang")
        assertTrue("Missing bjepang content directory", dir.isDirectory)

        val expectedTopicsByFase = mapOf("a" to 5, "b" to 5, "c" to 4)
        var totalTopics = 0
        var totalItems = 0
        val seenIds = HashSet<String>()

        for ((fase, expectedCount) in expectedTopicsByFase) {
            val faseFile = File(dir, "fase_$fase.json")
            assertTrue("Missing ${faseFile.path}", faseFile.isFile)
            val curriculum = faseAdapter.fromJson(faseFile.readText())
            assertNotNull("Failed to parse ${faseFile.path}", curriculum)
            assertEquals("bjepang", curriculum!!.subject)

            val topics = curriculum.elements.flatMap { it.topics }
            assertEquals("Unexpected topic count in fase_$fase.json", expectedCount, topics.size)
            totalTopics += topics.size

            for (topic in topics) {
                val itemsFile = File(dir, topic.itemsFile)
                assertTrue("Missing ${itemsFile.path}", itemsFile.isFile)
                val items = itemsAdapter.fromJson(itemsFile.readText()).orEmpty()
                assertEquals("Expected 20 items in ${topic.id}", 20, items.size)
                totalItems += items.size

                for (item in items) {
                    assertTrue("Duplicate id ${item.id}", seenIds.add(item.id))
                    assertTrue("Blank prompt in ${item.id}", item.prompt.isNotBlank())
                    assertTrue("Blank answer in ${item.id}", item.answer.isNotBlank())
                    assertTrue("Blank hint in ${item.id}", item.hint.isNotBlank())
                    if (item.type == "mcq") {
                        assertTrue("Answer missing in options for ${item.id}", item.answer in item.options)
                        assertEquals("Duplicate options in ${item.id}", item.options.size, item.options.distinct().size)
                    }
                    if (item.type == "order") {
                        assertEquals(item.options.toSet(), item.answer.split(",").map { it.trim() }.toSet())
                    }
                    if (item.type == "match") {
                        assertEquals(item.options.toSet(), item.answer.split("|").map { it.trim() }.toSet())
                    }
                }
            }
        }
        assertEquals(14, totalTopics)
        assertEquals(280, totalItems)
    }

    @Test
    fun `dynamic question engine supports configurable session size 10 15 20 and preserves spread`() {
        val moshi = Moshi.Builder().build()
        val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
        val itemsAdapter = moshi.adapter<List<PracticeItem>>(
            Types.newParameterizedType(List::class.java, PracticeItem::class.java)
        )
        val dir = File("src/main/assets/content/bjepang")
        val curriculum = faseAdapter.fromJson(File(dir, "fase_a.json").readText())!!
        val topic = curriculum.elements.first().topics.first()
        val bank = itemsAdapter.fromJson(File(dir, topic.itemsFile).readText())!!
        assertEquals(20, bank.size)

        // Default session size is 15 with 6 easy / 6 medium / 3 hard spread
        assertEquals(15, DynamicQuestionEngine.DEFAULT_SESSION_SIZE)
        val defaultSession = DynamicQuestionEngine.prepareSessionItems(
            subject = SubjectKey.BJEPANG,
            topic = topic,
            bundledItems = bank,
            random = kotlin.random.Random(42)
        )
        assertEquals(15, defaultSession.size)
        assertEquals(6, defaultSession.count { it.difficulty == 1 })
        assertEquals(6, defaultSession.count { it.difficulty == 2 })
        assertEquals(3, defaultSession.count { it.difficulty == 3 })

        // Session size 10 -> 4 easy / 4 medium / 2 hard
        val session10 = DynamicQuestionEngine.prepareSessionItems(
            subject = SubjectKey.BJEPANG,
            topic = topic,
            bundledItems = bank,
            random = kotlin.random.Random(42),
            sessionSize = 10
        )
        assertEquals(10, session10.size)
        assertEquals(4, session10.count { it.difficulty == 1 })
        assertEquals(4, session10.count { it.difficulty == 2 })
        assertEquals(2, session10.count { it.difficulty == 3 })

        // Session size 20 -> returns all 20 items cleanly without duplicates
        val session20 = DynamicQuestionEngine.prepareSessionItems(
            subject = SubjectKey.BJEPANG,
            topic = topic,
            bundledItems = bank,
            random = kotlin.random.Random(42),
            sessionSize = 20
        )
        assertEquals(20, session20.size)
        assertEquals(20, session20.map { it.id }.distinct().size)

        // Bank smaller than sessionSize returns all bank items
        val smallBank = bank.take(7)
        val smallSession = DynamicQuestionEngine.prepareSessionItems(
            subject = SubjectKey.BJEPANG,
            topic = topic,
            bundledItems = smallBank,
            random = kotlin.random.Random(42),
            sessionSize = 15
        )
        assertEquals(7, smallSession.size)
    }
}
