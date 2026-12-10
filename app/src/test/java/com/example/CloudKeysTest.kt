package com.example

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.cloud.CloudKeys
import com.example.data.cloud.CloudKeys.ChildRef
import com.example.data.cloud.CloudKeys.ImportMode
import com.example.data.local.HahoDatabase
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
}
