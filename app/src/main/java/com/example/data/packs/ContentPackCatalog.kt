package com.example.data.packs

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import java.util.Locale

enum class ContentPackId(val id: String) {
    VOICE_K12("voice_k12"),
    VOICE_ALL("voice_all"),
    STORIES_PILOT("stories_pilot"),
    QURAN_JUZ30_AUDIO("quran_juz30_audio")
}

data class ContentPackSpec(
    val id: ContentPackId,
    val title: String,
    val subtitle: String,
    val approxSizeLabel: String,
    val approxBytes: Long,
    val isRecommendedByDefault: Boolean
)

data class ContentPackStatus(
    val spec: ContentPackSpec,
    val selectedInOnboarding: Boolean,
    val isInstalledOrCached: Boolean,
    val localBytes: Long
)

/**
 * Modular optional content packs shown during Onboarding and in Area Orang Tua -> Pengaturan.
 * Keeps the base app light on old tablets while showing honest file sizes for every optional module.
 */
object ContentPackCatalog {
    val specs: List<ContentPackSpec> = listOf(
        ContentPackSpec(
            id = ContentPackId.VOICE_K12,
            title = "Suara Pelajaran (Kelas 1–2)",
            subtitle = "Bacakan soal dan cerita untuk kelas awal",
            approxSizeLabel = "124 MB",
            approxBytes = 124L * 1024L * 1024L,
            isRecommendedByDefault = true
        ),
        ContentPackSpec(
            id = ContentPackId.VOICE_ALL,
            title = "Suara Pelajaran Lengkap (Kelas 1–6)",
            subtitle = "Semua suara bahasa Indonesia, Inggris, Arab & Jepang",
            approxSizeLabel = "332 MB",
            approxBytes = 332L * 1024L * 1024L,
            isRecommendedByDefault = false
        ),
        ContentPackSpec(
            id = ContentPackId.STORIES_PILOT,
            title = "Cerita Teladan (12 Kisah Interaktif)",
            subtitle = "Kisah Sirah, Sahabat & Ulama dengan ilustrasi interaktif",
            approxSizeLabel = "1,5 MB",
            approxBytes = 1_572_864L,
            isRecommendedByDefault = true
        ),
        ContentPackSpec(
            id = ContentPackId.QURAN_JUZ30_AUDIO,
            title = "Audio Al-Qur'an Juz 30 (Offline)",
            subtitle = "Simpan murattal Qari agar bisa diputar tanpa internet",
            approxSizeLabel = "18 MB",
            approxBytes = 18L * 1024L * 1024L,
            isRecommendedByDefault = false
        )
    )

    fun defaultSelectedIds(): Set<String> =
        specs.filter { it.isRecommendedByDefault }.map { it.id.id }.toSet()

    private fun selectedPrefKey(cloudKey: Long): String = "selected_modules_$cloudKey"

    fun selectedModuleIds(prefs: SharedPreferences, cloudKey: Long): Set<String> {
        val raw = prefs.getStringSet(selectedPrefKey(cloudKey), null)
        return raw?.toSet() ?: defaultSelectedIds()
    }

    fun saveSelectedModuleIds(prefs: SharedPreferences, cloudKey: Long, ids: Set<String>) {
        prefs.edit().putStringSet(selectedPrefKey(cloudKey), ids.toSet()).apply()
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    /** Safe path confinement helper for future downloadable ZIP content packs. */
    fun isSafeEntryPath(destDir: File, entryName: String): Boolean {
        if (entryName.isBlank() || entryName.contains("..") || entryName.startsWith("/")) return false
        val canonicalBase = destDir.canonicalPath + File.separator
        val target = File(destDir, entryName).canonicalPath
        return target.startsWith(canonicalBase)
    }

    fun directorySizeBytes(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun inspectStatuses(
        context: Context,
        prefs: SharedPreferences,
        cloudKey: Long,
        voiceInstalledBytes: Long = 0L
    ): List<ContentPackStatus> {
        val selected = selectedModuleIds(prefs, cloudKey)
        val juz30Dir = File(context.filesDir, "juz30_audio")
        val juz30Bytes = directorySizeBytes(juz30Dir)
        val storiesDir = File(context.filesDir, "content_packs/stories")
        val storiesBytes = directorySizeBytes(storiesDir)

        return specs.map { spec ->
            val (installed, localBytes) = when (spec.id) {
                ContentPackId.VOICE_K12 -> (voiceInstalledBytes > 0L) to voiceInstalledBytes
                ContentPackId.VOICE_ALL -> (voiceInstalledBytes > 200L * 1024L * 1024L) to voiceInstalledBytes
                ContentPackId.STORIES_PILOT -> true to storiesBytes
                ContentPackId.QURAN_JUZ30_AUDIO -> (juz30Bytes > 0L) to juz30Bytes
            }
            ContentPackStatus(
                spec = spec,
                selectedInOnboarding = spec.id.id in selected,
                isInstalledOrCached = installed,
                localBytes = localBytes
            )
        }
    }

    fun clearJuz30AudioCache(context: Context): Long {
        val dir = File(context.filesDir, "juz30_audio")
        val size = directorySizeBytes(dir)
        if (dir.exists()) dir.deleteRecursively()
        return size
    }
}
