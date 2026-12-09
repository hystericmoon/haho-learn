package com.example.data.update

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Play-policy compliant release & curriculum-pack manifest schema.
 *
 * Strictly handles non-executable JSON curriculum content overlays and safe
 * Play Store / release-page redirects for app binary updates (zero DCL, zero APK sideloading).
 */
@JsonClass(generateAdapter = true)
data class UpdateManifest(
    @Json(name = "latest_version_code") val latestVersionCode: Int,
    @Json(name = "latest_version_name") val latestVersionName: String,
    @Json(name = "store_url") val storeUrl: String = "",
    @Json(name = "release_notes") val releaseNotes: String = "",
    @Json(name = "content_version") val contentVersion: Int = 1,
    @Json(name = "content_files") val contentFiles: List<RemoteContentFile> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RemoteContentFile(
    @Json(name = "relative_path") val relativePath: String, // e.g., "matematika/fase_a.json"
    val url: String
)

sealed interface UpdateCheckResult {
    data object Idle : UpdateCheckResult
    data object Checking : UpdateCheckResult
    data class UpToDate(
        val appVersionName: String,
        val contentVersion: Int,
        val message: String
    ) : UpdateCheckResult

    data class OfflineMode(
        val appVersionName: String,
        val contentVersion: Int
    ) : UpdateCheckResult

    data class ContentUpdated(
        val newContentVersion: Int,
        val filesUpdated: Int,
        val releaseNotes: String
    ) : UpdateCheckResult

    data class AppUpdateAvailable(
        val currentVersionName: String,
        val latestVersionName: String,
        val storeUrl: String,
        val releaseNotes: String,
        val contentUpdatedCount: Int = 0
    ) : UpdateCheckResult

    data class Error(val message: String) : UpdateCheckResult
}

object UpdateValidator {
    fun isSafeHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://") && trimmed.length > 10 && !trimmed.contains(" ")
    }

    fun isSafeRelativeContentPath(path: String): Boolean {
        val clean = path.trim()
        if (clean.isEmpty()) return false
        if (clean.startsWith("/") || clean.contains("..") || clean.contains("\\")) return false
        return clean.endsWith(".json")
    }

    fun isAppUpdateNeeded(currentVersionCode: Int, manifest: UpdateManifest): Boolean =
        manifest.latestVersionCode > currentVersionCode

    fun isContentUpdateNeeded(localContentVersion: Int, manifest: UpdateManifest): Boolean =
        manifest.contentVersion > localContentVersion && manifest.contentFiles.isNotEmpty()
}

class AppUpdateManager(
    private val context: Context
) {
    companion object {
        const val DEFAULT_MANIFEST_URL =
            "https://raw.githubusercontent.com/hystericmoon/haho-learn/main/manifest.json"
        const val DEFAULT_RELEASES_URL =
            "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
    }

    private val moshi: Moshi = Moshi.Builder().build()
    private val manifestAdapter = moshi.adapter(UpdateManifest::class.java)
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    val contentOverlayRoot: File
        get() = File(context.filesDir, "content_updates")

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Checks for app release notifications and optional JSON curriculum pack updates.
     * Safe to invoke automatically at app startup: never throws, never blocks offline study.
     */
    suspend fun checkForUpdates(
        manifestUrl: String,
        localContentVersion: Int
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentName = BuildConfig.VERSION_NAME
        val currentCode = BuildConfig.VERSION_CODE

        if (!isNetworkConnected()) {
            return@withContext UpdateCheckResult.OfflineMode(
                appVersionName = currentName,
                contentVersion = localContentVersion
            )
        }

        val cleanUrl = manifestUrl.trim().ifEmpty { DEFAULT_MANIFEST_URL }

        if (!UpdateValidator.isSafeHttpsUrl(cleanUrl)) {
            return@withContext UpdateCheckResult.Error(
                "Tautan pembaruan harus diawali https:// yang valid."
            )
        }

        try {
            val sep = if (cleanUrl.contains("?")) "&" else "?"
            val cacheBustedUrl = "$cleanUrl${sep}t=${System.currentTimeMillis()}"
            val request = Request.Builder()
                .url(cacheBustedUrl)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache")
                .build()

            val bodyJson = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val hint = if (response.code == 404 && cleanUrl.contains("githubusercontent.com")) {
                        "Daftar pembaruan belum ditemukan (HTTP 404). Pastikan repositori GitHub bersifat publik dan sudah diunggah ke cabang main."
                    } else {
                        "Layanan pembaruan belum merespons (HTTP ${response.code}). Semua materi bawaan tetap dapat digunakan."
                    }
                    return@withContext UpdateCheckResult.Error(hint)
                }
                response.body?.string().orEmpty()
            }

            val manifest = manifestAdapter.fromJson(bodyJson)
                ?: return@withContext UpdateCheckResult.Error("Format data pembaruan belum sesuai.")

            var updatedJsonFiles = 0
            if (UpdateValidator.isContentUpdateNeeded(localContentVersion, manifest)) {
                updatedJsonFiles = downloadCurriculumOverlay(manifest.contentFiles)
            }

            when {
                UpdateValidator.isAppUpdateNeeded(currentCode, manifest) -> {
                    val safeStoreUrl = manifest.storeUrl.takeIf {
                        UpdateValidator.isSafeHttpsUrl(it) || it.startsWith("market://")
                    }.orEmpty().ifBlank {
                        DEFAULT_RELEASES_URL
                    }
                    UpdateCheckResult.AppUpdateAvailable(
                        currentVersionName = currentName,
                        latestVersionName = manifest.latestVersionName,
                        storeUrl = safeStoreUrl,
                        releaseNotes = manifest.releaseNotes.ifBlank {
                            "Tersedia versi terbaru Haho Learn dengan penyempurnaan belajar."
                        },
                        contentUpdatedCount = updatedJsonFiles
                    )
                }
                updatedJsonFiles > 0 -> {
                    UpdateCheckResult.ContentUpdated(
                        newContentVersion = manifest.contentVersion,
                        filesUpdated = updatedJsonFiles,
                        releaseNotes = manifest.releaseNotes.ifBlank {
                            "$updatedJsonFiles paket materi Kurikulum Merdeka berhasil diperbarui."
                        }
                    )
                }
                else -> {
                    UpdateCheckResult.UpToDate(
                        appVersionName = currentName,
                        contentVersion = maxOf(localContentVersion, manifest.contentVersion),
                        message = "Haho Learn v$currentName dan seluruh materi sudah versi terbaru."
                    )
                }
            }
        } catch (_: Exception) {
            UpdateCheckResult.Error(
                "Belum dapat terhubung ke layanan pembaruan saat ini. Belajar tanpa internet tetap berjalan lancar."
            )
        }
    }

    /**
     * Downloads validated non-executable JSON curriculum files into app-private overlay storage.
     * Never executes or downloads code binaries.
     */
    private fun downloadCurriculumOverlay(files: List<RemoteContentFile>): Int {
        var count = 0
        val rootCanonical = contentOverlayRoot.canonicalFile
        for (entry in files) {
            if (!UpdateValidator.isSafeRelativeContentPath(entry.relativePath)) continue
            if (!UpdateValidator.isSafeHttpsUrl(entry.url)) continue
            try {
                val req = Request.Builder().url(entry.url.trim()).build()
                val text = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    resp.body?.string()
                } ?: continue

                // Basic JSON sanity check before persisting
                val trimmed = text.trim()
                if (!(trimmed.startsWith("{") || trimmed.startsWith("["))) continue

                val target = File(rootCanonical, entry.relativePath).canonicalFile
                if (!target.path.startsWith(rootCanonical.path)) continue
                target.parentFile?.mkdirs()
                target.writeText(text)
                count++
            } catch (_: Exception) {
                // Skip individual failed files gracefully; bundled assets remain intact
            }
        }
        return count
    }

    fun clearContentOverlays() {
        try {
            contentOverlayRoot.deleteRecursively()
        } catch (_: Exception) {
        }
    }
}
