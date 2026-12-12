package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import com.example.data.SchoolType
import com.example.data.SubjectKey
import com.example.data.local.HahoDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SchoolTypeTest {

    @Test
    fun `migration 8 to 9 adds schoolType defaulting to umum`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE child_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "name TEXT NOT NULL, selectedKelas INTEGER NOT NULL, avatarColor TEXT NOT NULL, " +
                            "totalStars INTEGER NOT NULL, totalStickers INTEGER NOT NULL, createdAt INTEGER NOT NULL, " +
                            "cloudKey INTEGER NOT NULL, arabicEnabled INTEGER NOT NULL DEFAULT 0)"
                    )
                    db.execSQL("INSERT INTO child_profiles VALUES (1, 'Aisyah', 1, 'mint', 3, 1, 0, 777111, 0)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
        HahoDatabase.MIGRATION_8_9.migrate(db)
        db.query("SELECT schoolType, name, arabicEnabled FROM child_profiles").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("umum", c.getString(0))
            assertEquals("Aisyah", c.getString(1))
            assertEquals(0, c.getInt(2))
        }
        db.close()
    }

    @Test
    fun `sd swasta islam unlocks Sains Dini in Fase A while sd umum keeps IPAS for Fase B and C`() {
        val umumFaseA = SubjectKey.availableFor("A", paiApproved = false, arabicEnabled = false, schoolType = SchoolType.UMUM.id)
        assertFalse(SubjectKey.IPAS in umumFaseA)

        val swastaFaseA = SubjectKey.availableFor("A", paiApproved = false, arabicEnabled = false, schoolType = SchoolType.SWASTA_ISLAM.id)
        assertTrue(SubjectKey.IPAS in swastaFaseA)
        assertEquals("Sains Dini", SubjectKey.IPAS.displayLabelFor("A"))
        assertEquals("IPAS", SubjectKey.IPAS.displayLabelFor("B"))

        // Fase B & C always include IPAS regardless of school type.
        assertTrue(SubjectKey.IPAS.isAvailableIn("B", paiApproved = false, schoolType = SchoolType.UMUM.id))
        assertTrue(SubjectKey.IPAS.isAvailableIn("C", paiApproved = false, schoolType = SchoolType.SWASTA_ISLAM.id))
    }

    @Test
    fun `switching school type updates child profile and loads Sains Dini curriculum`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HahoDatabase::class.java)
            .allowMainThreadQueries().build()
        val repo = CurriculumRepository(context, db.hahoDao())
        runBlocking {
            val childId = repo.createChildProfile("Zaid", kelas = 1, avatarColor = "sky", schoolType = SchoolType.UMUM.id)
            val before = repo.getChildProfileOnce(childId)!!
            assertEquals(SchoolType.UMUM.id, before.schoolType)
            assertFalse(before.arabicEnabled)

            val umumCurricula = repo.loadAllCurriculaForFase("A", includePai = true, includeArabic = false, schoolType = SchoolType.UMUM.id)
            assertFalse(SubjectKey.IPAS in umumCurricula)

            repo.setSchoolType(childId, SchoolType.SWASTA_ISLAM)
            val after = repo.getChildProfileOnce(childId)!!
            assertEquals(SchoolType.SWASTA_ISLAM.id, after.schoolType)
            assertTrue(after.arabicEnabled)

            val swastaCurricula = repo.loadAllCurriculaForFase(
                "A",
                includePai = true,
                includeArabic = after.arabicEnabled,
                schoolType = after.schoolType
            )
            assertTrue(SubjectKey.IPAS in swastaCurricula)
            assertTrue(SubjectKey.BARAB in swastaCurricula)
            val sainsTopics = swastaCurricula[SubjectKey.IPAS]!!.elements.flatMap { it.topics }
            assertTrue("Expected >= 4 Kelas 1 Sains Dini topics", sainsTopics.count { it.kelas == 1 } >= 4)

            // Switching back to SD Umum hides Sains Dini and turns off Arabic preset.
            repo.setSchoolType(childId, SchoolType.UMUM)
            val reverted = repo.getChildProfileOnce(childId)!!
            assertEquals(SchoolType.UMUM.id, reverted.schoolType)
            assertFalse(reverted.arabicEnabled)
        }
        db.close()
    }
}
