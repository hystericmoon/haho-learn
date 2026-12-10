package com.example.data.cloud

import java.security.SecureRandom
import java.util.Random

/**
 * Pure (no Android) helper for the per-child cloud key.
 *
 * Local Room ids start at 1 on every device, so they cannot identify a child across devices.
 * Each child gets a random key once; the cloud uses it in doc ids and in the `localId`,
 * `childId` and `activeChildId` fields.
 *
 * Firestore rules bound those fields to 1..1_000_000, so keys are drawn from
 * [MIN_KEY]..[MAX_KEY]. Legacy rule: a key below [MIN_KEY] was written by an old version
 * (it was a small local Room id) and is never produced by [generate].
 */
object CloudKeys {
    const val MIN_KEY = 100_000L
    const val MAX_KEY = 1_000_000L

    private val secureRandom by lazy { SecureRandom() }

    /** Items whose key is not in [removed]; same list when [removed] is empty. Order is kept. */
    fun <T> withoutKeys(items: List<T>, removed: Set<Long>, key: (T) -> Long): List<T> =
        if (removed.isEmpty()) items else items.filter { key(it) !in removed }

    fun isLegacy(key: Long): Boolean = key < MIN_KEY

    fun isValid(key: Long): Boolean = key in MIN_KEY..MAX_KEY

    /** Random key in [MIN_KEY]..[MAX_KEY] that is not in [taken]. */
    fun generate(taken: Set<Long> = emptySet(), random: Random = secureRandom): Long {
        val span = (MAX_KEY - MIN_KEY + 1).toInt()
        require(taken.size < span) { "No free cloud keys left" }
        while (true) {
            val key = MIN_KEY + random.nextInt(span)
            if (key !in taken) return key
        }
    }

    /** Fresh unique keys for existing rows (used by the DB migration). */
    fun assignKeys(rowIds: List<Long>, random: Random = secureRandom): Map<Long, Long> {
        val used = HashSet<Long>()
        val result = LinkedHashMap<Long, Long>()
        for (id in rowIds) {
            val key = generate(used, random)
            used += key
            result[id] = key
        }
        return result
    }

    enum class ImportMode { NEW_FORMAT, LEGACY, NONE }

    data class ChildRef(val localId: Long, val cloudKey: Long)

    data class PullPlan(
        val mode: ImportMode,
        /** remote key -> local id for children that already exist locally. */
        val existing: Map<Long, Long>,
        /** remote keys (new-format mode) that need a new local child with the same cloudKey. */
        val toCreate: List<Long>,
        /** legacy remote key -> freshly generated cloudKey (legacy mode only). */
        val legacyToNewKey: Map<Long, Long>
    )

    /**
     * Decides which remote children are used.
     * - Any new-format child in the cloud: only new-format ones are used, legacy docs ignored.
     * - Else, all legacy and the device is blank (no children, or only an untouched placeholder):
     *   import the legacy children under new keys.
     * - Otherwise nothing is imported.
     * Two different keys are never mapped to the same local child.
     */
    fun planPull(
        remoteKeys: Collection<Long>,
        local: List<ChildRef>,
        localIsBlank: Boolean,
        random: Random = secureRandom
    ): PullPlan {
        val distinct = remoteKeys.distinct()
        val newKeys = distinct.filter { !isLegacy(it) }
        val localByKey = local.associate { it.cloudKey to it.localId }
        if (newKeys.isNotEmpty()) {
            return PullPlan(
                ImportMode.NEW_FORMAT,
                existing = newKeys.filter { it in localByKey }.associateWith { localByKey.getValue(it) },
                toCreate = newKeys.filter { it !in localByKey },
                legacyToNewKey = emptyMap()
            )
        }
        if (distinct.isNotEmpty() && localIsBlank) {
            val taken = HashSet(localByKey.keys)
            val mapping = LinkedHashMap<Long, Long>()
            for (legacy in distinct) {
                val fresh = generate(taken, random)
                taken += fresh
                mapping[legacy] = fresh
            }
            return PullPlan(ImportMode.LEGACY, emptyMap(), emptyList(), mapping)
        }
        return PullPlan(ImportMode.NONE, emptyMap(), emptyList(), emptyMap())
    }
}
