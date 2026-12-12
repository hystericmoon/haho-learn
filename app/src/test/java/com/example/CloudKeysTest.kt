package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.CurriculumRepository
import com.example.data.SchoolType
import com.example.data.cloud.CloudChildProfileDoc
import com.example.data.cloud.CloudKeys
import com.example.data.cloud.CloudKeys.ChildIdentity
import com.example.data.cloud.CloudKeys.ChildRef
import com.example.data.cloud.CloudKeys.ImportMode
import com.example.data.cloud.CloudTopicProgressDoc
import com.example.data.local.ChildProfileEntity
import com.example.data.local.HahoDatabase
import com.example.data.local.TopicProgressEntity
import kotlinx.coroutines.runBlocking
import java.util.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CloudKeysTest {

    @Test
    fun `generated keys stay in the range the Firestore rules allow`() {
        val random = Random(42)
        repeat(5_000) {
            val key = CloudKeys.generate(random = random)
            assertTrue(key in 100_000L..1_000_000L)
            assertTrue(CloudKeys.isValid(key))
            assertFalse(CloudKeys.isLegacy(key))
        }
    }

    @Test
    fun `generate avoids taken keys`() {
        val taken = (CloudKeys.MIN_KEY..CloudKeys.MAX_KEY).filter { it != 777_777L }.toSet()
        assertEquals(777_777L, CloudKeys.generate(taken))
    }

    @Test
    fun `legacy detection uses the threshold`() {
        assertTrue(CloudKeys.isLegacy(1))
        assertTrue(CloudKeys.isLegacy(99_999))
        assertFalse(CloudKeys.isLegacy(100_000))
    }

    @Test
    fun `two devices with local id 1 stay separate`() {
        val keyA = 345_678L
        val keyB = 912_345L
        // Device A already has its child (local id 1); the cloud holds A's and B's children.
        val plan = CloudKeys.planPull(
            remoteKeys = listOf(keyA, keyB),
            local = listOf(ChildRef(localId = 1, cloudKey = keyA)),
            localIsBlank = false
        )
        assertEquals(ImportMode.NEW_FORMAT, plan.mode)
        assertEquals(mapOf(keyA to 1L), plan.existing)
        assertEquals(listOf(keyB), plan.toCreate)
        assertFalse(plan.existing.containsKey(keyB))
    }

    @Test
    fun `legacy docs are ignored when new-format children exist`() {
        val plan = CloudKeys.planPull(
            remoteKeys = listOf(1L, 2L, 500_000L),
            local = emptyList(),
            localIsBlank = true
        )
        assertEquals(ImportMode.NEW_FORMAT, plan.mode)
        assertEquals(listOf(500_000L), plan.toCreate)
        assertTrue(plan.legacyToNewKey.isEmpty())
    }

    @Test
    fun `legacy docs are ignored when device already has children`() {
        val plan = CloudKeys.planPull(
            remoteKeys = listOf(1L, 2L),
            local = listOf(ChildRef(1, 400_000L)),
            localIsBlank = false
        )
        assertEquals(ImportMode.NONE, plan.mode)
    }

    @Test
    fun `fresh install imports legacy children under new unique keys`() {
        val plan = CloudKeys.planPull(
            remoteKeys = listOf(1L, 2L, 3L),
            local = emptyList(),
            localIsBlank = true,
            random = Random(7)
        )
        assertEquals(ImportMode.LEGACY, plan.mode)
        assertEquals(setOf(1L, 2L, 3L), plan.legacyToNewKey.keys)
        assertEquals(3, plan.legacyToNewKey.values.toSet().size)
        assertTrue(plan.legacyToNewKey.values.all { CloudKeys.isValid(it) })
    }

    @Test
    fun `empty cloud imports nothing so local children are kept and pushed`() {
        val local = listOf(ChildRef(1, 400_000L), ChildRef(2, 500_000L))
        val plan = CloudKeys.planPull(emptyList(), local, localIsBlank = false)
        assertEquals(ImportMode.NONE, plan.mode)
        assertTrue(plan.toCreate.isEmpty() && plan.existing.isEmpty() && plan.legacyToNewKey.isEmpty())
        assertEquals(ImportMode.NONE, CloudKeys.planPull(emptyList(), emptyList(), true).mode)
    }

    @Test
    fun `assignKeys gives unique valid keys`() {
        val keys = CloudKeys.assignKeys(listOf(1L, 2L, 3L, 4L), Random(1))
        assertEquals(4, keys.values.toSet().size)
        assertTrue(keys.values.all { CloudKeys.isValid(it) })
    }

    @Test
    fun `migration 6 to 7 adds cloudKey and backfills every existing child`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val migration = HahoDatabase.MIGRATION_6_7
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(null)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE child_profiles (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "name TEXT NOT NULL, selectedKelas INTEGER NOT NULL, avatarColor TEXT NOT NULL, " +
                            "totalStars INTEGER NOT NULL, totalStickers INTEGER NOT NULL, createdAt INTEGER NOT NULL)"
                    )
                    db.execSQL("INSERT INTO child_profiles VALUES (1, 'Anak 1', 1, 'mint', 5, 0, 0)")
                    db.execSQL("INSERT INTO child_profiles VALUES (2, 'Budi', 2, 'sky', 9, 1, 0)")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val db = FrameworkSQLiteOpenHelperFactory().create(config).writableDatabase
        migration.migrate(db)
        val keys = mutableListOf<Long>()
        db.query("SELECT cloudKey, name FROM child_profiles ORDER BY id").use { c ->
            while (c.moveToNext()) keys += c.getLong(0)
        }
        assertEquals(2, keys.size)
        assertEquals(2, keys.toSet().size)
        assertTrue(keys.all { CloudKeys.isValid(it) })
        db.close()
    }

    @Test
    fun withoutKeys_emptyRemovedReturnsSameList() {
        val items = listOf(1L, 2L, 3L)
        assertSame(items, CloudKeys.withoutKeys(items, emptySet()) { it })
    }

    @Test
    fun withoutKeys_removesMatchingKeysOnly() {
        val items = listOf(100_001L, 100_002L, 100_003L)
        assertEquals(listOf(100_001L, 100_003L), CloudKeys.withoutKeys(items, setOf(100_002L, 999L)) { it })
    }

    @Test
    fun withoutKeys_keepsOrder() {
        val items = listOf("c" to 3L, "a" to 1L, "d" to 4L, "b" to 2L)
        assertEquals(listOf("c", "b"), CloudKeys.withoutKeys(items, setOf(1L, 4L)) { it.second }.map { it.first })
    }

    @Test
    fun `planDeduplication collapses same-name same-grade duplicates into smallest cloudKey`() {
        val groups = CloudKeys.planDeduplication(
            listOf(
                ChildIdentity(localId = 1, cloudKey = 876_543L, name = "Aisyah", selectedKelas = 1),
                ChildIdentity(localId = 2, cloudKey = 412_345L, name = " aisyah ", selectedKelas = 1),
                ChildIdentity(localId = 3, cloudKey = 500_000L, name = "Zaid", selectedKelas = 3)
            )
        )
        assertEquals(1, groups.size)
        assertEquals(412_345L, groups.single().winner.cloudKey)
        assertEquals(listOf(876_543L), groups.single().losers.map { it.cloudKey })
    }

    @Test
    fun `planDeduplication never merges distinct siblings or different grades`() {
        val groups = CloudKeys.planDeduplication(
            listOf(
                ChildIdentity(localId = 1, cloudKey = 200_001L, name = "Anak 1", selectedKelas = 1),
                ChildIdentity(localId = 2, cloudKey = 200_002L, name = "Anak 2", selectedKelas = 1),
                ChildIdentity(localId = 3, cloudKey = 200_003L, name = "Aisyah", selectedKelas = 1),
                ChildIdentity(localId = 4, cloudKey = 200_004L, name = "Aisyah", selectedKelas = 4)
            )
        )
        assertTrue(groups.isEmpty())
    }

    @Test
    fun `mergeRemoteSnapshot deduplicates two-device duplicate child without losing progress`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HahoDatabase::class.java)
            .allowMainThreadQueries().build()
        val repo = CurriculumRepository(context, db.hahoDao())
        runBlocking {
            // Device A (this device) upgraded with cloudKey 876_543 and completed topic 1.
            val localId = db.hahoDao().upsertChildProfile(
                ChildProfileEntity(
                    name = "Aisyah",
                    selectedKelas = 1,
                    totalStars = 3,
                    totalStickers = 1,
                    cloudKey = 876_543L,
                    schoolType = SchoolType.SWASTA_ISLAM.id
                )
            )
            db.hahoDao().upsertTopicProgress(
                TopicProgressEntity(
                    childId = localId,
                    topicId = "mat-A-bil-01",
                    subject = "matematika",
                    fase = "A",
                    elementId = "mat-A-bilangan",
                    bestScore = 10,
                    totalQuestions = 10,
                    starsEarned = 3,
                    completedCount = 1
                )
            )

            // Cloud has Device B's copy of Aisyah (cloudKey 412_345) who completed topic 2.
            val mergeResult = repo.mergeRemoteSnapshot(
                children = listOf(
                    CloudChildProfileDoc(
                        localId = 412_345L,
                        name = "Aisyah",
                        selectedKelas = 1L,
                        totalStars = 6L,
                        totalStickers = 2L,
                        arabicEnabled = true
                    )
                ),
                progress = listOf(
                    CloudTopicProgressDoc(
                        childId = 412_345L,
                        topicId = "pan-A-simbol-01",
                        subject = "pancasila",
                        fase = "A",
                        elementId = "pan-A-pancasila",
                        bestScore = 8L,
                        totalQuestions = 10L,
                        starsEarned = 2L,
                        completedCount = 1L
                    )
                ),
                mastery = emptyList()
            )

            // Smaller key (412_345) wins deterministically; larger key (876_543) queued for cloud delete.
            assertEquals(listOf(876_543L), mergeResult.deduplicatedCloudKeys)
            val remaining = db.hahoDao().getChildProfilesOnce()
            assertEquals(1, remaining.size)
            val winner = remaining.single()
            assertEquals(412_345L, winner.cloudKey)
            assertEquals(6, winner.totalStars)
            assertTrue(winner.arabicEnabled)
            assertEquals(SchoolType.SWASTA_ISLAM.id, winner.schoolType)

            // Both topics' progress were preserved on the single surviving child.
            val progress = db.hahoDao().getAllTopicProgressOnce().filter { it.childId == winner.id }
            assertEquals(setOf("mat-A-bil-01", "pan-A-simbol-01"), progress.map { it.topicId }.toSet())
            assertTrue(876_543L in repo.pendingCloudDeleteKeys())
        }
        db.close()
    }
}
