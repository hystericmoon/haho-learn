package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.local.ChildProfileEntity
import com.example.data.local.LearnerProfileEntity
import com.example.data.local.SkillMasteryEntity
import com.example.data.local.TopicProgressEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Real-time cross-device Firestore synchronization repository.
 * Strictly scopes all reads and writes to the authenticated Google account under /users/{uid}/...
 * and always binds to the provisioned named database ID from R.string.firestore_database_id.
 */
class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Pengguna harus masuk dengan Google sebelum sinkronisasi cloud.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.ifBlank { "doc" }.take(120)
    }

    private fun safeAvatarColor(raw: String): String =
        if (raw in ALLOWED_AVATAR_COLORS) raw else "mint"

    private fun safeFase(raw: String): String {
        val upper = raw.uppercase()
        return if (upper in ALLOWED_FASES) upper else "A"
    }

    // --- Real-Time Observation Flows (First-Party snapshots() + ServerTimestampBehavior.ESTIMATE) ---

    fun observeHousehold(userId: String): Flow<CloudHouseholdDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi pengguna berubah; menolak pembacaan lintas akun." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            CloudHouseholdDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeChildren(userId: String): Flow<List<CloudChildProfileDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi pengguna berubah; menolak pembacaan lintas akun." }
        val path = "users/$uid/children"
        emitAll(
            db.collection("users").document(uid).collection("children")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudChildProfileDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProgress(userId: String): Flow<List<CloudTopicProgressDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi pengguna berubah; menolak pembacaan lintas akun." }
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudTopicProgressDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMastery(userId: String): Flow<List<CloudSkillMasteryDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Sesi pengguna berubah; menolak pembacaan lintas akun." }
        val path = "users/$uid/mastery"
        emitAll(
            db.collection("users").document(uid).collection("mastery")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudSkillMasteryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Safe Result<Unit> Upsert & Delete Mutations ---

    suspend fun pushHousehold(
        userId: String,
        displayName: String?,
        paiParentApproved: Boolean,
        activeChildKey: Long
    ): Result<Unit> {
        var docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengguna berubah; menolak penulisan lintas akun." }
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeActiveId = activeChildKey.coerceIn(CloudKeys.MIN_KEY, CloudKeys.MAX_KEY)
            val safeDisplay = displayName?.trim()?.take(80)?.ifBlank { null }

            val exists = docRef.get().await().exists()
            if (exists) {
                val updateMap = mutableMapOf<String, Any>(
                    "paiParentApproved" to paiParentApproved,
                    "activeChildId" to safeActiveId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeDisplay != null) {
                    updateMap["displayName"] = safeDisplay
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "paiParentApproved" to paiParentApproved,
                    "activeChildId" to safeActiveId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeDisplay != null) {
                    createMap["displayName"] = safeDisplay
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushChildProfile(userId: String, child: ChildProfileEntity): Result<Unit> {
        val docId = sanitizeDocId("child_${child.cloudKey}")
        var docPath = "users/$userId/children/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengguna berubah; menolak penulisan lintas akun." }
            val docRef = db.collection("users").document(uid)
                .collection("children").document(docId)
            docPath = docRef.path

            val safeLocalId = child.cloudKey.coerceIn(CloudKeys.MIN_KEY, CloudKeys.MAX_KEY)
            val safeName = child.name.trim().ifBlank { "Anak" }.take(40)
            val safeKelas = child.selectedKelas.coerceIn(0, 6).toLong()
            val safeColor = safeAvatarColor(child.avatarColor)
            val safeStars = child.totalStars.coerceIn(0, 1_000_000).toLong()
            val safeStickers = child.totalStickers.coerceIn(0, 10_000).toLong()
            val safeSchoolType = if (child.schoolType == "swasta_islam") "swasta_islam" else "umum"

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "name" to safeName,
                        "selectedKelas" to safeKelas,
                        "avatarColor" to safeColor,
                        "totalStars" to safeStars,
                        "totalStickers" to safeStickers,
                        "arabicEnabled" to child.arabicEnabled,
                        "schoolType" to safeSchoolType,
                        "japaneseEnabled" to child.japaneseEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "localId" to safeLocalId,
                        "name" to safeName,
                        "selectedKelas" to safeKelas,
                        "avatarColor" to safeColor,
                        "totalStars" to safeStars,
                        "totalStickers" to safeStickers,
                        "arabicEnabled" to child.arabicEnabled,
                        "schoolType" to safeSchoolType,
                        "japaneseEnabled" to child.japaneseEnabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteChildProfileCloud(userId: String, cloudKey: Long): Result<Unit> {
        val docId = sanitizeDocId("child_$cloudKey")
        var docPath = "users/$userId/children/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengguna berubah; menolak penghapusan lintas akun." }
            val docRef = db.collection("users").document(uid)
                .collection("children").document(docId)
            val userDoc = db.collection("users").document(uid)

            docPath = "users/$uid/progress"
            val progressSnap = userDoc.collection("progress")
                .whereEqualTo("childId", cloudKey)
                .get()
                .await()
            for (doc in progressSnap.documents) {
                docPath = doc.reference.path
                doc.reference.delete().await()
            }

            docPath = "users/$uid/mastery"
            val masterySnap = userDoc.collection("mastery")
                .whereEqualTo("childId", cloudKey)
                .get()
                .await()
            for (doc in masterySnap.documents) {
                docPath = doc.reference.path
                doc.reference.delete().await()
            }

            // Child doc last: if anything above fails, the delete can be retried.
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resetChildProgressCloud(
        userId: String,
        resetChild: ChildProfileEntity
    ): Result<Unit> {
        var docPath = "users/$userId/progress"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengguna berubah; menolak pengaturan ulang lintas akun." }
            val userDoc = db.collection("users").document(uid)

            val progressSnap = userDoc.collection("progress")
                .whereEqualTo("childId", resetChild.cloudKey)
                .get()
                .await()
            for (doc in progressSnap.documents) {
                docPath = doc.reference.path
                doc.reference.delete().await()
            }

            docPath = "users/$uid/mastery"
            val masterySnap = userDoc.collection("mastery")
                .whereEqualTo("childId", resetChild.cloudKey)
                .get()
                .await()
            for (doc in masterySnap.documents) {
                docPath = doc.reference.path
                doc.reference.delete().await()
            }

            pushChildProfile(uid, resetChild)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushTopicProgress(userId: String, childKey: Long, progress: TopicProgressEntity): Result<Unit> {
        val docId = sanitizeDocId("c${childKey}_${progress.topicId}")
        var docPath = "users/$userId/progress/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengguna berubah; menolak penulisan lintas akun." }
            val docRef = db.collection("users").document(uid)
                .collection("progress").document(docId)
            docPath = docRef.path

            val safeChildId = childKey.coerceIn(CloudKeys.MIN_KEY, CloudKeys.MAX_KEY)
            val safeTopicId = progress.topicId.trim().ifBlank { "topic" }.take(80)
            val safeSubject = progress.subject.trim().ifBlank { "matematika" }.take(30)
            val safeFase = safeFase(progress.fase)
            val safeElement = progress.elementId.trim().ifBlank { "umum" }.take(60)
            val safeBest = progress.bestScore.coerceIn(0, 1000).toLong()
            val safeTotal = progress.totalQuestions.coerceIn(0, 1000).toLong()
            val safeStars = progress.starsEarned.coerceIn(0, 3).toLong()
            val safeCompleted = progress.completedCount.coerceIn(0, 100_000).toLong()
            val safeSticker = progress.stickerTitle?.trim()?.take(80)?.ifBlank { null }
            val safeLastPlayed = progress.lastPlayedAt.coerceAtLeast(0L)

            val exists = docRef.get().await().exists()
            if (exists) {
                val updateMap = mutableMapOf<String, Any>(
                    "subject" to safeSubject,
                    "fase" to safeFase,
                    "elementId" to safeElement,
                    "bestScore" to safeBest,
                    "totalQuestions" to safeTotal,
                    "starsEarned" to safeStars,
                    "completedCount" to safeCompleted,
                    "lastPlayedAt" to safeLastPlayed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeSticker != null) {
                    updateMap["stickerTitle"] = safeSticker
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "childId" to safeChildId,
                    "topicId" to safeTopicId,
                    "subject" to safeSubject,
                    "fase" to safeFase,
                    "elementId" to safeElement,
                    "bestScore" to safeBest,
                    "totalQuestions" to safeTotal,
                    "starsEarned" to safeStars,
                    "completedCount" to safeCompleted,
                    "lastPlayedAt" to safeLastPlayed,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeSticker != null) {
                    createMap["stickerTitle"] = safeSticker
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushSkillMastery(userId: String, childKey: Long, mastery: SkillMasteryEntity): Result<Unit> {
        val docId = sanitizeDocId("c${childKey}_${mastery.skillId}")
        var docPath = "users/$userId/mastery/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesi pengguna berubah; menolak penulisan lintas akun." }
            val docRef = db.collection("users").document(uid)
                .collection("mastery").document(docId)
            docPath = docRef.path

            val safeChildId = childKey.coerceIn(CloudKeys.MIN_KEY, CloudKeys.MAX_KEY)
            val safeSkillId = mastery.skillId.trim().ifBlank { "skill" }.take(100)
            val safeSubject = mastery.subject.trim().ifBlank { "matematika" }.take(30)
            val safeFase = safeFase(mastery.fase)
            val safeTotal = mastery.totalAttempts.coerceIn(0, 1_000_000).toLong()
            val safeCorrect = mastery.correctAttempts.coerceIn(0, 1_000_000).toLong()
            val safePercent = mastery.masteryPercent.coerceIn(0, 100).toLong()
            val safeLastPracticed = mastery.lastPracticedAt.coerceAtLeast(0L)
            val safeBox = mastery.reviewBox.coerceIn(0, 5).toLong()
            val safeNextReview = mastery.nextReviewAt.coerceAtLeast(0L)

            val exists = docRef.get().await().exists()
            if (exists) {
                docRef.update(
                    mapOf(
                        "subject" to safeSubject,
                        "fase" to safeFase,
                        "totalAttempts" to safeTotal,
                        "correctAttempts" to safeCorrect,
                        "masteryPercent" to safePercent,
                        "lastPracticedAt" to safeLastPracticed,
                        "reviewBox" to safeBox,
                        "nextReviewAt" to safeNextReview,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "childId" to safeChildId,
                        "skillId" to safeSkillId,
                        "subject" to safeSubject,
                        "fase" to safeFase,
                        "totalAttempts" to safeTotal,
                        "correctAttempts" to safeCorrect,
                        "masteryPercent" to safePercent,
                        "lastPracticedAt" to safeLastPracticed,
                        "reviewBox" to safeBox,
                        "nextReviewAt" to safeNextReview,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun pushFullSnapshot(
        userId: String,
        displayName: String?,
        household: LearnerProfileEntity?,
        children: List<ChildProfileEntity>,
        progressList: List<TopicProgressEntity>,
        masteryList: List<SkillMasteryEntity>
    ): Result<Unit> {
        val householdResult = pushHousehold(
            userId = userId,
            displayName = displayName,
            paiParentApproved = household?.paiParentApproved ?: true,
            activeChildKey = children.firstOrNull { it.id == household?.activeChildId }?.cloudKey
                ?: children.firstOrNull()?.cloudKey
                ?: return Result.success(Unit)
        )
        if (householdResult.isFailure) return householdResult

        for (child in children) {
            val res = pushChildProfile(userId, child)
            if (res.isFailure) return res
        }
        val keyByLocalId = children.associate { it.id to it.cloudKey }
        for (progress in progressList) {
            val key = keyByLocalId[progress.childId] ?: continue
            val res = pushTopicProgress(userId, key, progress)
            if (res.isFailure) return res
        }
        for (mastery in masteryList) {
            val key = keyByLocalId[mastery.childId] ?: continue
            val res = pushSkillMastery(userId, key, mastery)
            if (res.isFailure) return res
        }
        return Result.success(Unit)
    }

    private companion object {
        val ALLOWED_AVATAR_COLORS = setOf("mint", "sky", "peach", "lilac", "butter", "pink")
        val ALLOWED_FASES = setOf("A", "B", "C")
    }
}
