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
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "learner_profile")
data class LearnerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val selectedKelas: Int = 0, // 0 = belum memilih (first run), 1..6 = Kelas 1..6 SD
    val totalStars: Int = 0,
    val totalStickers: Int = 0,
    val parentPinHash: String? = null,
    val paiParentApproved: Boolean = false,
    val autoUpdateEnabled: Boolean = true,
    val updateManifestUrl: String = "",
    val contentVersion: Int = 1,
    val lastUpdateCheckAt: Long = 0L
)

@Entity(tableName = "topic_progress")
data class TopicProgressEntity(
    @PrimaryKey val topicId: String,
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

@Entity(tableName = "skill_mastery")
data class SkillMasteryEntity(
    @PrimaryKey val skillId: String,
    val subject: String,
    val fase: String,
    val totalAttempts: Int = 0,
    val correctAttempts: Int = 0,
    val masteryPercent: Int = 0, // 0..100
    val lastPracticedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "portfolio_entries")
data class PortfolioEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Dao
interface HahoDao {
    @Query("SELECT * FROM learner_profile WHERE id = 1 LIMIT 1")
    fun observeProfile(): Flow<LearnerProfileEntity?>

    @Query("SELECT * FROM learner_profile WHERE id = 1 LIMIT 1")
    suspend fun getProfileOnce(): LearnerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LearnerProfileEntity)

    @Query("SELECT * FROM topic_progress")
    fun observeAllProgress(): Flow<List<TopicProgressEntity>>

    @Query("SELECT * FROM topic_progress WHERE topicId = :topicId LIMIT 1")
    suspend fun getTopicProgressOnce(topicId: String): TopicProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTopicProgress(progress: TopicProgressEntity)

    @Query("SELECT * FROM skill_mastery")
    fun observeAllSkillMastery(): Flow<List<SkillMasteryEntity>>

    @Query("SELECT * FROM skill_mastery WHERE skillId = :skillId LIMIT 1")
    suspend fun getSkillMasteryOnce(skillId: String): SkillMasteryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkillMastery(mastery: SkillMasteryEntity)

    @Query("SELECT * FROM portfolio_entries ORDER BY createdAt DESC")
    fun observePortfolioEntries(): Flow<List<PortfolioEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPortfolioEntry(entry: PortfolioEntryEntity): Long

    @Query("DELETE FROM portfolio_entries WHERE id = :id")
    suspend fun deletePortfolioEntry(id: Long)
}

@Database(
    entities = [
        LearnerProfileEntity::class,
        TopicProgressEntity::class,
        SkillMasteryEntity::class,
        PortfolioEntryEntity::class
    ],
    version = 5,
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

        fun getInstance(context: Context): HahoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HahoDatabase::class.java,
                    "haho_learn.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
