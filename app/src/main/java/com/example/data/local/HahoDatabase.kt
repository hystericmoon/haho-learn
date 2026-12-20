package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import com.example.data.cloud.CloudKeys
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

/**
 * Household settings & active child pointer (singleton row id = 1).
 */
@Entity(tableName = "learner_profile")
data class LearnerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val selectedKelas: Int = 0, // Mirrored from active child for backwards compatibility
    val totalStars: Int = 0,
    val totalStickers: Int = 0,
    val parentPinHash: String? = null,
    val paiParentApproved: Boolean = true,
    val autoUpdateEnabled: Boolean = true,
    val updateManifestUrl: String = "",
    val contentVersion: Int = 1,
    val lastUpdateCheckAt: Long = 0L,
    val activeChildId: Long = 1L
)

/**
 * Individual child learner profile so siblings sharing one device keep
 * separate grades, stars, stickers, mastery, and Seni Rupa portfolios.
 */
@Entity(tableName = "child_profiles")
data class ChildProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "Anak 1",
    val selectedKelas: Int = 0,
    val avatarColor: String = "mint", // "mint" | "sky" | "peach" | "lilac" | "butter" | "pink"
    val totalStars: Int = 0,
    val totalStickers: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    /** Random per-child id used in the cloud (never the local Room id). See CloudKeys. */
    val cloudKey: Long = CloudKeys.generate(),
    /** Parent switch "Pelajaran tambahan: Bahasa Arab". Default off. */
    val arabicEnabled: Boolean = false,
    /** Per-child school track: "umum" (SD Umum) or "swasta_islam" (SD Swasta / Islam). */
    val schoolType: String = "umum",
    /** Parent switch "Pelajaran tambahan: Bahasa Jepang Dasar SD". Default off. */
    val japaneseEnabled: Boolean = false
)

@Entity(
    tableName = "topic_progress",
    primaryKeys = ["childId", "topicId"]
)
data class TopicProgressEntity(
    val childId: Long = 1L,
    val topicId: String,
    val subject: String = "matematika",
    val fase: String,
    val elementId: String,
    val bestScore: Int,
    val totalQuestions: Int,
    val starsEarned: Int, // 0..3
    val completedCount: Int,
    val stickerTitle: String? = null,
    val lastPlayedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "skill_mastery",
    primaryKeys = ["childId", "skillId"]
)
data class SkillMasteryEntity(
    val childId: Long = 1L,
    val skillId: String,
    val subject: String,
    val fase: String,
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0,
    val masteryPercent: Int = 0, // 0..100
    val lastPracticedAt: Long = System.currentTimeMillis(),
    val reviewBox: Int = 0, // Leitner box 0..5 for Spaced-Repetition scheduling
    val nextReviewAt: Long = 0L
)

@Entity(tableName = "portfolio_entries")
data class PortfolioEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val childId: Long = 1L,
    val topicId: String,
    val fase: String,
    val title: String,
    val cpRef: String,
    val guideType: String,
    val strokesJson: String,
    val reflectionTag: String,
    val reflectionNote: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Pocket of recently missed items ("Yuk Coba Lagi") per child.
 * Cleared automatically once the child answers the item correctly.
 */
@Entity(
    tableName = "mistake_items",
    primaryKeys = ["childId", "itemId"]
)
data class MistakeItemEntity(
    val childId: Long = 1L,
    val itemId: String,
    val topicId: String,
    val subject: String,
    val fase: String,
    val missCount: Int = 1,
    val lastMissedAt: Long = System.currentTimeMillis()
)

/**
 * Records completed 5-minute daily missions ("Misi Harian") per child per local calendar day.
 */
@Entity(
    tableName = "daily_mission_log",
    primaryKeys = ["childId", "dateKey"]
)
data class DailyMissionLogEntity(
    val childId: Long = 1L,
    val dateKey: String, // "YYYY-MM-DD"
    val completedAt: Long = System.currentTimeMillis(),
    val starsEarned: Int = 1
)

@Dao
interface HahoDao {
    @Query("SELECT * FROM learner_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<LearnerProfileEntity?>

    @Query("SELECT * FROM learner_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): LearnerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LearnerProfileEntity)

    // --- Multiple Child Profiles ---

    @Query("SELECT * FROM child_profiles ORDER BY id ASC")
    fun observeChildProfiles(): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM child_profiles ORDER BY id ASC")
    suspend fun getChildProfilesOnce(): List<ChildProfileEntity>

    @Query("SELECT * FROM child_profiles WHERE id = :childId LIMIT 1")
    suspend fun getChildProfileOnce(childId: Long): ChildProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChildProfile(child: ChildProfileEntity): Long

    @Query("DELETE FROM child_profiles WHERE id = :childId")
    suspend fun deleteChildProfile(childId: Long)

    @Query("DELETE FROM topic_progress WHERE childId = :childId")
    suspend fun deleteChildProgress(childId: Long)

    @Query("DELETE FROM skill_mastery WHERE childId = :childId")
    suspend fun deleteChildMastery(childId: Long)

    @Query("DELETE FROM portfolio_entries WHERE childId = :childId")
    suspend fun deleteChildPortfolio(childId: Long)

    // --- Per-Child Progress, Mastery, Portfolio ---

    @Query("SELECT * FROM topic_progress")
    suspend fun getAllTopicProgressOnce(): List<TopicProgressEntity>

    @Query("SELECT * FROM topic_progress WHERE childId = :childId")
    fun observeProgressForChild(childId: Long): Flow<List<TopicProgressEntity>>

    @Query("SELECT * FROM topic_progress WHERE childId = :childId AND topicId = :topicId LIMIT 1")
    suspend fun getTopicProgressOnce(childId: Long, topicId: String): TopicProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopicProgress(progress: TopicProgressEntity)

    @Query("SELECT * FROM skill_mastery")
    suspend fun getAllSkillMasteryOnce(): List<SkillMasteryEntity>

    @Query("SELECT * FROM skill_mastery WHERE childId = :childId")
    fun observeSkillMasteryForChild(childId: Long): Flow<List<SkillMasteryEntity>>

    @Query("SELECT * FROM skill_mastery WHERE childId = :childId AND skillId = :skillId LIMIT 1")
    suspend fun getSkillMasteryOnce(childId: Long, skillId: String): SkillMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkillMastery(mastery: SkillMasteryEntity)

    @Query("SELECT * FROM portfolio_entries WHERE childId = :childId ORDER BY createdAt DESC")
    fun observePortfolioForChild(childId: Long): Flow<List<PortfolioEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolioEntry(entry: PortfolioEntryEntity): Long

    @Query("DELETE FROM portfolio_entries WHERE id = :id")
    suspend fun deletePortfolioEntry(id: Long)

    @Query("UPDATE portfolio_entries SET childId = :toChildId WHERE childId = :fromChildId")
    suspend fun reassignPortfolio(fromChildId: Long, toChildId: Long)

    // --- Mistake Pocket ("Yuk Coba Lagi") ---

    @Query("SELECT * FROM mistake_items WHERE childId = :childId ORDER BY lastMissedAt DESC")
    fun observeMistakesForChild(childId: Long): Flow<List<MistakeItemEntity>>

    @Query("SELECT * FROM mistake_items WHERE childId = :childId ORDER BY lastMissedAt DESC")
    suspend fun getMistakesForChildOnce(childId: Long): List<MistakeItemEntity>

    @Query("SELECT * FROM mistake_items WHERE childId = :childId AND itemId = :itemId LIMIT 1")
    suspend fun getMistakeOnce(childId: Long, itemId: String): MistakeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(mistake: MistakeItemEntity)

    @Query("DELETE FROM mistake_items WHERE childId = :childId AND itemId = :itemId")
    suspend fun deleteMistake(childId: Long, itemId: String)

    @Query("DELETE FROM mistake_items WHERE childId = :childId")
    suspend fun deleteChildMistakes(childId: Long)

    // --- Daily Mission ("Misi Harian") ---

    @Query("SELECT * FROM daily_mission_log WHERE childId = :childId ORDER BY dateKey DESC")
    fun observeDailyMissionsForChild(childId: Long): Flow<List<DailyMissionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyMission(log: DailyMissionLogEntity)

    @Query("DELETE FROM daily_mission_log WHERE childId = :childId")
    suspend fun deleteChildDailyMissions(childId: Long)
}

@Database(
    entities = [
        LearnerProfileEntity::class,
        ChildProfileEntity::class,
        TopicProgressEntity::class,
        SkillMasteryEntity::class,
        PortfolioEntryEntity::class,
        MistakeItemEntity::class,
        DailyMissionLogEntity::class
    ],
    version = 11,
    exportSchema = false
)
abstract class HahoDatabase : RoomDatabase() {
    abstract fun hahoDao(): HahoDao

    companion object {
        @Volatile
        private var INSTANCE: HahoDatabase? = null

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE learner_profile ADD COLUMN parentPinHash TEXT")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE learner_profile ADD COLUMN paiParentApproved INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE learner_profile ADD COLUMN autoUpdateEnabled INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE learner_profile ADD COLUMN updateManifestUrl TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE learner_profile ADD COLUMN contentVersion INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE learner_profile ADD COLUMN lastUpdateCheckAt INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 1. Add activeChildId to household learner_profile
                db.execSQL(
                    "ALTER TABLE learner_profile ADD COLUMN activeChildId INTEGER NOT NULL DEFAULT 1"
                )

                // 2. Create child_profiles and seed Child #1 from existing learner_profile
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS child_profiles (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        selectedKelas INTEGER NOT NULL,
                        avatarColor TEXT NOT NULL,
                        totalStars INTEGER NOT NULL,
                        totalStickers INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO child_profiles (id, name, selectedKelas, avatarColor, totalStars, totalStickers, createdAt)
                    SELECT 1, 'Anak 1', selectedKelas, 'mint', totalStars, totalStickers, strftime('%s','now') * 1000
                    FROM learner_profile WHERE id = 1
                    """.trimIndent()
                )

                // 3. Recreate topic_progress with composite PK (childId, topicId)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS topic_progress_new (
                        childId INTEGER NOT NULL,
                        topicId TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        fase TEXT NOT NULL,
                        elementId TEXT NOT NULL,
                        bestScore INTEGER NOT NULL,
                        totalQuestions INTEGER NOT NULL,
                        starsEarned INTEGER NOT NULL,
                        completedCount INTEGER NOT NULL,
                        stickerTitle TEXT,
                        lastPlayedAt INTEGER NOT NULL,
                        PRIMARY KEY(childId, topicId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO topic_progress_new (childId, topicId, subject, fase, elementId, bestScore, totalQuestions, starsEarned, completedCount, stickerTitle, lastPlayedAt)
                    SELECT 1, topicId, subject, fase, elementId, bestScore, totalQuestions, starsEarned, completedCount, stickerTitle, lastPlayedAt
                    FROM topic_progress
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE topic_progress")
                db.execSQL("ALTER TABLE topic_progress_new RENAME TO topic_progress")

                // 4. Recreate skill_mastery with composite PK (childId, skillId) + Spaced-Repetition columns
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS skill_mastery_new (
                        childId INTEGER NOT NULL,
                        skillId TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        fase TEXT NOT NULL,
                        totalAttempts INTEGER NOT NULL,
                        correctAttempts INTEGER NOT NULL,
                        masteryPercent INTEGER NOT NULL,
                        lastPracticedAt INTEGER NOT NULL,
                        reviewBox INTEGER NOT NULL,
                        nextReviewAt INTEGER NOT NULL,
                        PRIMARY KEY(childId, skillId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO skill_mastery_new (childId, skillId, subject, fase, totalAttempts, correctAttempts, masteryPercent, lastPracticedAt, reviewBox, nextReviewAt)
                    SELECT 1, skillId, subject, fase, totalAttempts, correctAttempts, masteryPercent, lastPracticedAt,
                           CASE WHEN masteryPercent >= 80 THEN 2 WHEN masteryPercent >= 50 THEN 1 ELSE 0 END,
                           lastPracticedAt
                    FROM skill_mastery
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE skill_mastery")
                db.execSQL("ALTER TABLE skill_mastery_new RENAME TO skill_mastery")

                // 5. Add childId to portfolio_entries
                db.execSQL(
                    "ALTER TABLE portfolio_entries ADD COLUMN childId INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        /** Adds child_profiles.cloudKey and gives every existing child a random unique key. */
        internal val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN cloudKey INTEGER NOT NULL DEFAULT 0")
                val ids = mutableListOf<Long>()
                db.query("SELECT id FROM child_profiles").use { c ->
                    while (c.moveToNext()) ids += c.getLong(0)
                }
                for ((id, key) in CloudKeys.assignKeys(ids)) {
                    db.execSQL("UPDATE child_profiles SET cloudKey = $key WHERE id = $id")
                }
            }
        }

        /** Adds child_profiles.arabicEnabled (default off) for the optional Bahasa Arab subject. */
        internal val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN arabicEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Adds child_profiles.schoolType ("umum" | "swasta_islam") for SD Umum vs SD Swasta/Islam. */
        internal val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN schoolType TEXT NOT NULL DEFAULT 'umum'")
            }
        }

        /** Adds mistake_items (Yuk Coba Lagi) and daily_mission_log (Misi Harian). */
        internal val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS mistake_items (
                        childId INTEGER NOT NULL,
                        itemId TEXT NOT NULL,
                        topicId TEXT NOT NULL,
                        subject TEXT NOT NULL,
                        fase TEXT NOT NULL,
                        missCount INTEGER NOT NULL,
                        lastMissedAt INTEGER NOT NULL,
                        PRIMARY KEY(childId, itemId)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_mission_log (
                        childId INTEGER NOT NULL,
                        dateKey TEXT NOT NULL,
                        completedAt INTEGER NOT NULL,
                        starsEarned INTEGER NOT NULL,
                        PRIMARY KEY(childId, dateKey)
                    )
                    """.trimIndent()
                )
            }
        }

        /** Adds child_profiles.japaneseEnabled (default off) for the optional Bahasa Jepang Dasar SD subject. */
        internal val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE child_profiles ADD COLUMN japaneseEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): HahoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HahoDatabase::class.java,
                    "haho_learn.db"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
