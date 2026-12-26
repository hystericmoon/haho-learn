package com.example.data.update

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.example.data.CurriculumRepository
import com.example.data.model.CreateLesson
import com.example.data.model.FaseCurriculum
import com.example.data.model.PracticeItem
import com.example.data.model.ReadingLesson
import com.example.data.model.ScenarioLesson
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import android.content.pm.PackageManager
import android.content.pm.Signature
import okhttp3.CacheControl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.ResponseBody
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.FileOutputStream
import java.net.InetAddress
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Release & curriculum-pack manifest schema for direct in-app updates.
 */
@JsonClass(generateAdapter = true)
data class UpdateManifest(
    @Json(name = "latest_version_code") val latestVersionCode: Int,
    @Json(name = "latest_version_name") val latestVersionName: String,
    @Json(name = "apk_url") val apkUrl: String = "",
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
        val apkUrl: String,
        val storeUrl: String,
        val releaseNotes: String,
        val contentUpdatedCount: Int = 0,
        val latestVersionCode: Int = 0,
        /** Content version fully applied during this check, or null when none was (or it failed). */
        val appliedContentVersion: Int? = null
    ) : UpdateCheckResult

    data class Error(val message: String) : UpdateCheckResult
}

sealed interface ApkDownloadState {
    data object Idle : ApkDownloadState
    data class Downloading(
        val versionName: String,
        val bytesDownloaded: Long,
        val totalBytes: Long
    ) : ApkDownloadState {
        val progressFraction: Float
            get() = if (totalBytes > 0L) {
                (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data class ReadyToInstall(
        val apkFilePath: String,
        val versionName: String
    ) : ApkDownloadState

    data class NeedsInstallPermission(
        val apkFilePath: String,
        val versionName: String
    ) : ApkDownloadState

    data class Error(val message: String) : ApkDownloadState
}

object UpdateValidator {
    fun isSafeHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
        val parsed = trimmed.toHttpUrlOrNull() ?: return false
        if (!parsed.isHttps) return false
        if (parsed.username.isNotEmpty() || parsed.password.isNotEmpty()) return false
        return isSafePublicHost(parsed.host)
    }

    internal fun isSafePublicHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase().removePrefix("[").removeSuffix("]")
        if (host.isEmpty()) return false
        if (host == "localhost" || host.endsWith(".localhost") || host.endsWith(".local")) return false
        // Reject raw IPv4 / IPv6 literals pointing to loopback, private, link-local, or unspecified ranges.
        val isIpv4Literal = host.all { it.isDigit() || it == '.' } && host.count { it == '.' } == 3
        val isIpv6Literal = host.contains(':')
        if (isIpv4Literal || isIpv6Literal) {
            val addr = runCatching { InetAddress.getByName(host) }.getOrNull() ?: return false
            if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress || addr.isMulticastAddress
            ) {
                return false
            }
            val bytes = addr.address
            if (bytes.size == 4) {
                val b0 = bytes[0].toInt() and 0xFF
                val b1 = bytes[1].toInt() and 0xFF
                // Block 0.0.0.0/8, 100.64.0.0/10 (CGNAT), 169.254.0.0/16, 127.0.0.0/8, 10/8, 172.16/12, 192.168/16
                if (b0 == 0 || b0 == 10 || b0 == 127) return false
                if (b0 == 100 && b1 in 64..127) return false
                if (b0 == 169 && b1 == 254) return false
                if (b0 == 172 && b1 in 16..31) return false
                if (b0 == 192 && b1 == 168) return false
            } else if (bytes.size == 16) {
                val b0 = bytes[0].toInt() and 0xFF
                // Block IPv6 unique local fc00::/7 and link-local fe80::/10
                if ((b0 and 0xFE) == 0xFC) return false
                if (b0 == 0xFE && ((bytes[1].toInt() and 0xC0) == 0x80)) return false
            }
        }
        return true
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

enum class UpdateChannel {
    STABLE,
    BETA
}

class AppUpdateManager(
    private val context: Context
) {
    companion object {
        const val DEFAULT_MANIFEST_URL =
            "https://raw.githubusercontent.com/hystericmoon/haho-learn/main/manifest.json"
        const val BETA_MANIFEST_URL =
            "https://raw.githubusercontent.com/hystericmoon/haho-learn/beta/manifest-beta.json"
        const val DEFAULT_RELEASES_URL =
            "https://github.com/hystericmoon/haho-learn/releases/latest"
        const val DEFAULT_LATEST_APK_URL =
            "https://github.com/hystericmoon/haho-learn/releases/latest/download/haho-learn-latest.apk"

        fun channelForManifestUrl(url: String?): UpdateChannel =
            if (url?.trim() == BETA_MANIFEST_URL) UpdateChannel.BETA else UpdateChannel.STABLE

        private const val MAX_MANIFEST_BYTES = 512L * 1024L
        private const val MAX_OVERLAY_JSON_BYTES = 4L * 1024L * 1024L
        private const val MAX_APK_BYTES = 150L * 1024L * 1024L

        /** Rejects any hop (including redirects) that is not HTTPS or targets a private/loopback host. */
        private object HttpsOnlyInterceptor : okhttp3.Interceptor {
            override fun intercept(chain: okhttp3.Interceptor.Chain): okhttp3.Response {
                val url = chain.request().url
                if (!url.isHttps || !UpdateValidator.isSafePublicHost(url.host)) {
                    throw IOException("Sambungan tidak aman ditolak.")
                }
                return chain.proceed(chain.request())
            }
        }

        private fun readBoundedUtf8(body: ResponseBody?, maxBytes: Long): String {
            if (body == null) return ""
            val declared = body.contentLength()
            if (declared > maxBytes) {
                throw IOException("Ukuran data pembaruan terlalu besar.")
            }
            val out = ByteArrayOutputStream()
            body.byteStream().use { input ->
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        throw IOException("Ukuran data pembaruan terlalu besar.")
                    }
                    out.write(buf, 0, read)
                }
            }
            return out.toString(Charsets.UTF_8.name())
        }

        fun versionedReleaseApkUrl(versionName: String): String {
            val clean = versionName.trim().removePrefix("v")
            return if (clean.isNotEmpty()) {
                "https://github.com/hystericmoon/haho-learn/releases/download/v$clean/haho-learn-v$clean.apk"
            } else {
                DEFAULT_LATEST_APK_URL
            }
        }
    }

    private val moshi: Moshi = Moshi.Builder().build()
    private val manifestAdapter = moshi.adapter(UpdateManifest::class.java)
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addNetworkInterceptor(HttpsOnlyInterceptor)
        .build()

    private val downloadClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addNetworkInterceptor(HttpsOnlyInterceptor)
        .build()

    private val faseAdapter = moshi.adapter(FaseCurriculum::class.java)
    private val itemsAdapter = moshi.adapter<List<PracticeItem>>(
        Types.newParameterizedType(List::class.java, PracticeItem::class.java)
    )
    private val readingAdapter = moshi.adapter(ReadingLesson::class.java)
    private val scenarioAdapter = moshi.adapter(ScenarioLesson::class.java)
    private val createAdapter = moshi.adapter(CreateLesson::class.java)

    val contentOverlayRoot: File
        get() = File(context.filesDir, "content_updates")

    private val apkCacheDir: File
        get() = File(context.cacheDir, "apk_updates")

    fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Checks for app updates and optional JSON curriculum pack updates.
     * Safe to invoke automatically at app startup: never throws, never blocks offline study.
     */
    suspend fun checkForUpdates(
        manifestUrl: String,
        recordedContentVersion: Int
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val currentName = BuildConfig.VERSION_NAME
        val currentCode = BuildConfig.VERSION_CODE

        if (!isNetworkConnected()) {
            return@withContext UpdateCheckResult.OfflineMode(
                appVersionName = currentName,
                contentVersion = recordedContentVersion
            )
        }

        // Without overlay files on disk the bundled content (v1) is what is actually in use.
        val localContentVersion = if (hasContentOverlays()) recordedContentVersion else 1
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
                        "Daftar pembaruan belum ditemukan. Semua materi bawaan tetap dapat digunakan."
                    } else {
                        "Layanan pembaruan belum merespons. Semua materi bawaan tetap dapat digunakan."
                    }
                    return@withContext UpdateCheckResult.Error(hint)
                }
                readBoundedUtf8(response.body, MAX_MANIFEST_BYTES)
            }

            val manifest = manifestAdapter.fromJson(bodyJson)
                ?: return@withContext UpdateCheckResult.Error("Format data pembaruan belum sesuai.")

            var updatedJsonFiles = 0
            var contentFailed = false
            if (UpdateValidator.isContentUpdateNeeded(localContentVersion, manifest)) {
                val downloaded = downloadCurriculumOverlay(manifest.contentFiles)
                if (downloaded == null) contentFailed = true else updatedJsonFiles = downloaded
            }

            when {
                UpdateValidator.isAppUpdateNeeded(currentCode, manifest) -> {
                    val resolvedApkUrl = manifest.apkUrl.trim().takeIf {
                        UpdateValidator.isSafeHttpsUrl(it)
                    } ?: versionedReleaseApkUrl(manifest.latestVersionName)

                    val safeStoreUrl = manifest.storeUrl.takeIf {
                        UpdateValidator.isSafeHttpsUrl(it)
                    }.orEmpty().ifBlank {
                        DEFAULT_RELEASES_URL
                    }
                    UpdateCheckResult.AppUpdateAvailable(
                        currentVersionName = currentName,
                        latestVersionName = manifest.latestVersionName,
                        apkUrl = resolvedApkUrl,
                        storeUrl = safeStoreUrl,
                        releaseNotes = manifest.releaseNotes.ifBlank {
                            "Tersedia versi terbaru Haho Learn dengan penyempurnaan belajar."
                        },
                        contentUpdatedCount = updatedJsonFiles,
                        latestVersionCode = manifest.latestVersionCode,
                        appliedContentVersion = manifest.contentVersion.takeIf { updatedJsonFiles > 0 }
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
                contentFailed -> {
                    UpdateCheckResult.Error(
                        "Materi terbaru belum berhasil diunduh. Akan dicoba lagi nanti. Materi yang ada tetap bisa dipakai."
                    )
                }
                else -> {
                    UpdateCheckResult.UpToDate(
                        appVersionName = currentName,
                        contentVersion = maxOf(recordedContentVersion, manifest.contentVersion),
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
     * Downloads the release APK directly into app-private cache storage with live progress updates.
     * Validates HTTPS and APK/ZIP magic bytes before handing off to Android's system PackageInstaller.
     */
    suspend fun downloadApk(
        primaryApkUrl: String,
        versionName: String,
        expectedVersionCode: Int,
        onProgress: (bytesDownloaded: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        if (!isNetworkConnected()) {
            return@withContext Result.failure(
                IllegalStateException("Tidak ada sambungan internet untuk mengunduh pembaruan.")
            )
        }

        val candidates = buildList {
            if (UpdateValidator.isSafeHttpsUrl(primaryApkUrl)) {
                add(primaryApkUrl.trim())
            }
            val versioned = versionedReleaseApkUrl(versionName)
            if (versioned !in this) add(versioned)
            if (DEFAULT_LATEST_APK_URL !in this) add(DEFAULT_LATEST_APK_URL)
        }

        if (candidates.isEmpty()) {
            return@withContext Result.failure(
                IllegalArgumentException("Tautan unduhan tidak valid.")
            )
        }

        apkCacheDir.mkdirs()
        // Remove previous cached APKs so cache stays small
        apkCacheDir.listFiles()?.forEach { oldFile ->
            runCatching { oldFile.delete() }
        }

        val safeVersion = versionName.replace(Regex("[^0-9A-Za-z._-]"), "").ifBlank { "latest" }
        val finalFile = File(apkCacheDir, "haho-learn-v$safeVersion.apk")
        val tempFile = File(apkCacheDir, "haho-learn-v$safeVersion.apk.tmp")

        var lastError: Throwable? = null
        for (url in candidates) {
            coroutineContext.ensureActive()
            runCatching { tempFile.delete() }
            try {
                val request = Request.Builder()
                    .url(url)
                    .cacheControl(CacheControl.FORCE_NETWORK)
                    .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                    .build()

                downloadClient.newCall(request).execute().use { response ->
                    if (!response.request.url.isHttps) {
                        lastError = IllegalStateException("Sambungan unduhan tidak aman, dibatalkan.")
                        return@use
                    }
                    if (response.code == 404) {
                        lastError = IllegalStateException(
                            "Pembaruan belum siap diunduh. Coba lagi beberapa menit lagi."
                        )
                        return@use
                    }
                    if (!response.isSuccessful) {
                        lastError = IllegalStateException("Gagal mengunduh pembaruan. Coba lagi nanti.")
                        return@use
                    }

                    val body = response.body
                        ?: throw IllegalStateException("Respons unduhan kosong.")
                    val totalBytes = body.contentLength()
                    if (totalBytes > MAX_APK_BYTES) {
                        lastError = IllegalStateException("Ukuran berkas pembaruan melebihi batas aman.")
                        return@use
                    }
                    onProgress(0L, totalBytes)

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var downloaded = 0L
                            var lastReportAt = 0L
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buffer)
                                if (read == -1) break
                                downloaded += read
                                if (downloaded > MAX_APK_BYTES) {
                                    throw IOException("Ukuran berkas pembaruan melebihi batas aman.")
                                }
                                output.write(buffer, 0, read)
                                val now = System.currentTimeMillis()
                                if (now - lastReportAt >= 120L) {
                                    lastReportAt = now
                                    onProgress(downloaded, totalBytes)
                                }
                            }
                            output.flush()
                            onProgress(downloaded, if (totalBytes > 0L) totalBytes else downloaded)
                        }
                    }

                    if (!isValidApkZipFile(tempFile)) {
                        tempFile.delete()
                        lastError = IllegalStateException("Berkas yang diunduh bukan paket pembaruan yang valid.")
                        return@use
                    }

                    if (!isExpectedPackage(tempFile, expectedVersionCode)) {
                        tempFile.delete()
                        lastError = IllegalStateException(
                            "Berkas pembaruan tidak cocok dengan aplikasi ini, jadi dibatalkan."
                        )
                        return@use
                    }

                    if (finalFile.exists()) finalFile.delete()
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }
                    return@withContext Result.success(finalFile)
                }
            } catch (e: CancellationException) {
                runCatching { tempFile.delete() }
                throw e
            } catch (e: Exception) {
                runCatching { tempFile.delete() }
                lastError = e
            }
        }

        Result.failure(
            lastError ?: IllegalStateException("Gagal mengunduh pembaruan aplikasi.")
        )
    }

    @Suppress("DEPRECATION")
    private fun isExpectedPackage(file: File, expectedVersionCode: Int): Boolean {
        if (expectedVersionCode <= 0) return false
        val pm = context.packageManager
        val sigFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val info = pm.getPackageArchiveInfo(file.absolutePath, sigFlags)
            ?: pm.getPackageArchiveInfo(file.absolutePath, 0)
            ?: return false
        if (info.packageName != context.packageName) return false
        if (androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(info) !=
            expectedVersionCode.toLong()
        ) {
            return false
        }
        // Verify signing certificate matches installed APK whenever both expose signing info.
        val installedInfo = runCatching { pm.getPackageInfo(context.packageName, sigFlags) }.getOrNull()
        val installedDigests = extractCertDigests(installedInfo)
        val archiveDigests = extractCertDigests(info)
        if (installedDigests.isNotEmpty() && archiveDigests.isNotEmpty() && installedDigests != archiveDigests) {
            return false
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun extractCertDigests(info: android.content.pm.PackageInfo?): Set<String> {
        if (info == null) return emptySet()
        val sigs: Array<Signature> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners ?: emptyArray()
        } else {
            info.signatures ?: emptyArray()
        }
        if (sigs.isEmpty()) return emptySet()
        val md = MessageDigest.getInstance("SHA-256")
        return sigs.mapTo(HashSet()) { sig ->
            md.reset()
            md.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    }

    private fun isValidApkZipFile(file: File): Boolean {
        if (!file.exists() || file.length() < 1024L) return false
        val header = ByteArray(4)
        file.inputStream().use { stream ->
            if (stream.read(header) != 4) return false
        }
        // APK files are ZIP archives starting with PK\x03\x04
        return header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesSettingsIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun createInstallApkIntent(apkFile: File): Intent {
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun hasContentOverlays(): Boolean =
        contentOverlayRoot.walkTopDown().any { it.isFile }

    /** True when [text] parses with the same adapter the loader uses for [relativePath]. */
    internal fun isValidOverlayContent(relativePath: String, text: String): Boolean = try {
        val name = relativePath.substringAfterLast('/')
        if (name.startsWith("fase_")) {
            faseAdapter.fromJson(text) != null
        } else if (text.trimStart().startsWith("[")) {
            !itemsAdapter.fromJson(text).isNullOrEmpty()
        } else {
            readingAdapter.fromJson(text) != null ||
                scenarioAdapter.fromJson(text) != null ||
                createAdapter.fromJson(text) != null
        }
    } catch (_: Exception) {
        false
    }

    /**
     * Downloads and validates ALL listed JSON files first, then writes them into overlay storage.
     * Returns the number of files written, or null if any file failed (nothing is written then).
     */
    private fun downloadCurriculumOverlay(files: List<RemoteContentFile>): Int? {
        val rootCanonical = contentOverlayRoot.canonicalFile
        val pending = LinkedHashMap<File, String>()
        for (entry in files) {
            if (!UpdateValidator.isSafeRelativeContentPath(entry.relativePath)) return null
            if (!UpdateValidator.isSafeHttpsUrl(entry.url)) return null
            try {
                val req = Request.Builder().url(entry.url.trim()).build()
                val text = httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful || !resp.request.url.isHttps) return@use null
                    readBoundedUtf8(resp.body, MAX_OVERLAY_JSON_BYTES)
                } ?: return null

                if (!isValidOverlayContent(entry.relativePath, text)) return null
                val target = File(rootCanonical, entry.relativePath).canonicalFile
                if (!target.path.startsWith(rootCanonical.path + File.separator)) return null
                pending[target] = text
            } catch (_: Exception) {
                return null
            }
        }
        if (pending.isEmpty()) return null
        return try {
            for ((target, text) in pending) {
                target.parentFile?.mkdirs()
                target.writeText(text)
            }
            context.getSharedPreferences(CurriculumRepository.OVERLAY_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(CurriculumRepository.OVERLAY_APP_VERSION_KEY, BuildConfig.VERSION_CODE)
                .apply()
            pending.size
        } catch (_: Exception) {
            null
        }
    }

    fun clearContentOverlays() {
        try {
            contentOverlayRoot.deleteRecursively()
        } catch (_: Exception) {
        }
    }
}
