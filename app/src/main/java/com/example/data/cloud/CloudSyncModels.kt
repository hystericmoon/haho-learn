package com.example.data.cloud

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudHouseholdDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String? = null,
    val paiParentApproved: Boolean = true,
    val activeChildId: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudChildProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val localId: Long = 1L,
    val name: String = "Anak 1",
    val selectedKelas: Long = 0L,
    val avatarColor: String = "mint",
    val totalStars: Long = 0L,
    val totalStickers: Long = 0L,
    val arabicEnabled: Boolean = false,
    val schoolType: String = "umum",
    val japaneseEnabled: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudTopicProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val childId: Long = 1L,
    val topicId: String = "",
    val subject: String = "matematika",
    val fase: String = "A",
    val elementId: String = "",
    val bestScore: Long = 0L,
    val totalQuestions: Long = 0L,
    val starsEarned: Long = 0L,
    val completedCount: Long = 0L,
    val stickerTitle: String? = null,
    val lastPlayedAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudSkillMasteryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val childId: Long = 1L,
    val skillId: String = "",
    val subject: String = "matematika",
    val fase: String = "A",
    val totalAttempts: Long = 0L,
    val correctAttempts: Long = 0L,
    val masteryPercent: Long = 0L,
    val lastPracticedAt: Long = 0L,
    val reviewBox: Long = 0L,
    val nextReviewAt: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface CloudSyncStatus {
    data object Idle : CloudSyncStatus
    data object Syncing : CloudSyncStatus
    data class Synced(val syncedAtMillis: Long) : CloudSyncStatus
    data class Error(val message: String) : CloudSyncStatus
}
