package com.example.data.voice

import com.squareup.moshi.JsonClass

/** voice-index.json, published next to the pack zips. See docs/voice-pack.md. */
@JsonClass(generateAdapter = true)
data class VoiceIndex(
    val version: Int = 0,
    val packs: List<VoicePackFile> = emptyList()
)

@JsonClass(generateAdapter = true)
data class VoicePackFile(
    val name: String,
    val sha256: String,
    val bytes: Long,
    val keys: List<String> = emptyList()
) {
    /** Stored once the pack is fully unpacked. A rebuilt pack (new hash) counts as new. */
    val installId: String get() = "$name:$sha256"
}

/** Pure decisions (no Android): which packs to fetch, what to delete, which names are safe. */
object VoicePackPlanner {
    private val keyRe = Regex("^[0-9a-f]{16}$")
    private val packRe = Regex("^voice-\\d{3,}\\.zip$")
    private val shaRe = Regex("^[0-9a-f]{64}$")

    fun isSafeKey(key: String): Boolean = keyRe.matches(key)

    fun isSafePackName(name: String): Boolean = packRe.matches(name)

    /** Zip entry name must be exactly "<key>.ogg": no folders, no "..", nothing else. */
    fun keyOfEntry(entryName: String): String? {
        if (!entryName.endsWith(".ogg")) return null
        val key = entryName.removeSuffix(".ogg")
        return key.takeIf { isSafeKey(it) }
    }

    /** Index entries that cannot be trusted are ignored. */
    fun validPacks(index: VoiceIndex): List<VoicePackFile> =
        index.packs.filter { isSafePackName(it.name) && shaRe.matches(it.sha256) && it.bytes > 0 }

    fun packsNeeded(index: VoiceIndex, installedIds: Set<String>): List<VoicePackFile> =
        validPacks(index).filter { it.installId !in installedIds }

    fun bytesNeeded(index: VoiceIndex, installedIds: Set<String>): Long =
        packsNeeded(index, installedIds).sumOf { it.bytes }

    fun allKeys(index: VoiceIndex): Set<String> =
        validPacks(index).flatMapTo(HashSet()) { p -> p.keys.filter(::isSafeKey) }

    /** File keys on disk that the index no longer lists. */
    fun clipsToDelete(onDiskKeys: Collection<String>, index: VoiceIndex): List<String> {
        val keep = allKeys(index)
        return onDiskKeys.filter { it !in keep }
    }

    enum class Status { MISSING, UPDATE, READY }

    /**
     * [index] is null when it could not be fetched (offline): then only what is stored counts.
     * [hasBundled] is true when clips are still inside the app (old builds).
     */
    fun status(index: VoiceIndex?, installedIds: Set<String>, hasBundled: Boolean): Status {
        if (index == null) {
            return if (installedIds.isNotEmpty() || hasBundled) Status.READY else Status.MISSING
        }
        val needed = packsNeeded(index, installedIds)
        return when {
            needed.isEmpty() -> Status.READY
            installedIds.isEmpty() && !hasBundled -> Status.MISSING
            else -> Status.UPDATE
        }
    }

    fun isVersionCompatible(installedVersion: Int, minVersion: Int): Boolean =
        installedVersion >= minVersion

    /** Size for the screen, in whole MB, at least 1. */
    fun megabytes(bytes: Long): Int = maxOf(1L, (bytes + 500_000L) / 1_000_000L).toInt()
}
