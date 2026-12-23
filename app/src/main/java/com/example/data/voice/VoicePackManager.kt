package com.example.data.voice

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.audio.IndonesianTtsSpeaker
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream
import kotlin.coroutines.coroutineContext

/** What the parent screen shows. Sizes are in bytes. */
sealed interface VoicePackState {
    /** Not on the tablet. [bytes] is null until the list has been fetched. */
    data class Missing(val bytes: Long?) : VoicePackState
    data class Downloading(val done: Long, val total: Long) : VoicePackState {
        val percent: Int get() = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
    }
    data object Ready : VoicePackState
    data class UpdateAvailable(val bytes: Long) : VoicePackState
    data class Error(val message: String, val bytes: Long?) : VoicePackState
}

/**
 * Downloads the lesson voice (zip packs from the GitHub release tagged "voice-pack"), checks the
 * hash, unpacks to filesDir/voice/<key>.ogg and removes clips the list no longer names.
 * The player reads the folder directly, so lessons work silently while it is empty.
 */
class VoicePackManager private constructor(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val indexAdapter = Moshi.Builder().build().adapter(VoiceIndex::class.java)

    private val http: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .addNetworkInterceptor(Interceptor { chain ->
            if (!chain.request().url.isHttps) throw IOException("Sambungan tidak aman ditolak.")
            chain.proceed(chain.request())
        })
        .build()

    val voiceDir: File get() = File(appContext.filesDir, "voice")
    private val partDir: File get() = File(appContext.filesDir, "voice_dl")

    @Volatile private var lastIndex: VoiceIndex? = null
    @Volatile private var job: Job? = null

    init {
        enforceMinVersion()
    }

    private val _state = MutableStateFlow<VoicePackState>(initialState())
    val state: StateFlow<VoicePackState> = _state.asStateFlow()

    private val _scope = MutableStateFlow(loadScope())
    val scopeChoice: StateFlow<VoicePackScope> = _scope.asStateFlow()

    private val _k12RemainingBytes = MutableStateFlow<Long?>(null)
    val k12RemainingBytes: StateFlow<Long?> = _k12RemainingBytes.asStateFlow()

    private val _allRemainingBytes = MutableStateFlow<Long?>(null)
    val allRemainingBytes: StateFlow<Long?> = _allRemainingBytes.asStateFlow()

    private val _hasSplitScopes = MutableStateFlow(false)
    val hasSplitScopes: StateFlow<Boolean> = _hasSplitScopes.asStateFlow()

    private fun loadScope(): VoicePackScope {
        val saved = prefs.getString(KEY_SCOPE, null)
        if (saved != null) return VoicePackScope.fromId(saved)
        // Existing installs default to ALL; brand-new empty installs default to K12 when split metadata exists.
        return if (installedIds().isNotEmpty()) VoicePackScope.ALL else VoicePackScope.K12
    }

    fun selectScope(next: VoicePackScope) {
        if (_scope.value == next || busy()) return
        prefs.edit().putString(KEY_SCOPE, next.id).apply()
        _scope.value = next
        updateScopeMetrics(lastIndex)
        _state.value = stateFor(lastIndex)
    }

    private fun updateScopeMetrics(index: VoiceIndex?) {
        val installed = installedIds()
        _hasSplitScopes.value = VoicePackPlanner.hasSplitScopes(index)
        _k12RemainingBytes.value = index?.let { VoicePackPlanner.bytesNeeded(it, installed, VoicePackScope.K12) }
        _allRemainingBytes.value = index?.let { VoicePackPlanner.bytesNeeded(it, installed, VoicePackScope.ALL) }
    }

    /** Wipes outdated voice packs (< MIN_COMPATIBLE_VOICE_VERSION) so stale clips never play. */
    private fun enforceMinVersion() {
        val installedVer = prefs.getInt(KEY_VERSION, 0)
        val inProgressVer = prefs.getInt(KEY_IN_PROGRESS_VERSION, 0)
        if (VoicePackPlanner.isVersionCompatible(installedVer, MIN_COMPATIBLE_VOICE_VERSION)) return
        if (VoicePackPlanner.isVersionCompatible(inProgressVer, MIN_COMPATIBLE_VOICE_VERSION)) return
        val hasOldPacks = installedIds().isNotEmpty()
        val oldFiles = voiceDir.listFiles()?.filter { it.name.endsWith(".ogg") || it.name.endsWith(".tmp") }.orEmpty()
        if (installedVer > 0 || hasOldPacks || oldFiles.isNotEmpty()) {
            Log.i(TAG, "Clearing incompatible voice pack (v$installedVer < v$MIN_COMPATIBLE_VOICE_VERSION)")
            oldFiles.forEach { it.delete() }
            partDir.listFiles()?.forEach { it.delete() }
            prefs.edit()
                .remove(KEY_PACKS)
                .putInt(KEY_VERSION, 0)
                .putInt(KEY_IN_PROGRESS_VERSION, 0)
                .putBoolean(KEY_PROMPT, false)
                .apply()
        }
    }

    private fun installedIds(): Set<String> = prefs.getStringSet(KEY_PACKS, emptySet()).orEmpty().toSet()

    private fun hasBundled(): Boolean = try {
        appContext.assets.list("voice").orEmpty().any { it.endsWith(".ogg") }
    } catch (_: Exception) {
        false
    }

    private fun initialState(): VoicePackState =
        if (VoicePackPlanner.status(null, installedIds(), hasBundled()) == VoicePackPlanner.Status.READY) {
            VoicePackState.Ready
        } else {
            VoicePackState.Missing(null)
        }

    private fun stateFor(index: VoiceIndex?): VoicePackState {
        val installed = installedIds()
        val chosen = _scope.value
        val bytes = index?.let { VoicePackPlanner.bytesNeeded(it, installed, chosen) }
        return when (VoicePackPlanner.status(index, installed, hasBundled(), chosen)) {
            VoicePackPlanner.Status.READY -> VoicePackState.Ready
            VoicePackPlanner.Status.UPDATE -> VoicePackState.UpdateAvailable(bytes ?: 0L)
            VoicePackPlanner.Status.MISSING -> VoicePackState.Missing(bytes)
        }
    }

    private fun busy(): Boolean = job?.isActive == true

    fun isMetered(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        return cm.isActiveNetworkMetered
    }

    fun isOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val net = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(net)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    fun promptShown(): Boolean = prefs.getBoolean(KEY_PROMPT, false)

    fun markPromptShown() {
        prefs.edit().putBoolean(KEY_PROMPT, true).apply()
    }

    /** Fetches the list (small file). Never throws. Safe to call often. */
    suspend fun refresh() = withContext(Dispatchers.IO) {
        if (!IndonesianTtsSpeaker.VOICE_ENABLED || busy() || !isOnline()) return@withContext
        try {
            val index = fetchIndex()
            lastIndex = index
            if (!busy()) {
                updateScopeMetrics(index)
                if (stateFor(index) is VoicePackState.Ready) cleanup(index)
                _state.value = stateFor(index)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Voice list not reachable", e)
        }
    }

    /** Starts (or resumes) the download in the background. The caller asks about mobile data first. */
    fun download(targetScope: VoicePackScope = _scope.value) {
        if (!IndonesianTtsSpeaker.VOICE_ENABLED || busy()) return
        if (targetScope != _scope.value) {
            prefs.edit().putString(KEY_SCOPE, targetScope.id).apply()
            _scope.value = targetScope
        }
        job = scope.launch {
            try {
                runDownload(targetScope)
            } catch (e: CancellationException) {
                updateScopeMetrics(lastIndex)
                _state.value = stateFor(lastIndex)
            } catch (e: Exception) {
                Log.w(TAG, "Voice download failed", e)
                updateScopeMetrics(lastIndex)
                _state.value = VoicePackState.Error(
                    "Suara belum selesai diunduh. Coba lagi nanti; unduhan dilanjutkan dari bagian yang sudah ada.",
                    lastIndex?.let { VoicePackPlanner.bytesNeeded(it, installedIds(), targetScope) }
                )
            }
        }
    }

    fun cancel() {
        job?.cancel()
    }

    private fun fetchIndex(): VoiceIndex {
        val req = Request.Builder().url(BASE_URL + INDEX_NAME)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .build()
        val body = http.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val respBody = r.body ?: throw IOException("Daftar suara kosong")
            if (respBody.contentLength() > MAX_INDEX_BYTES) {
                throw IOException("Daftar suara terlalu besar")
            }
            val out = java.io.ByteArrayOutputStream()
            respBody.byteStream().use { input ->
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_INDEX_BYTES) throw IOException("Daftar suara terlalu besar")
                    out.write(buf, 0, n)
                }
            }
            out.toString(Charsets.UTF_8.name())
        }
        return indexAdapter.fromJson(body) ?: throw IOException("Daftar suara tidak terbaca")
    }

    private suspend fun runDownload(targetScope: VoicePackScope) {
        val index = lastIndex ?: withContext(Dispatchers.IO) { fetchIndex() }.also { lastIndex = it }
        updateScopeMetrics(index)
        if (!VoicePackPlanner.isVersionCompatible(index.version, MIN_COMPATIBLE_VOICE_VERSION)) {
            Log.w(TAG, "Ignoring outdated remote voice index v${index.version} (< v$MIN_COMPATIBLE_VOICE_VERSION)")
            _state.value = VoicePackState.Missing(null)
            return
        }
        if (prefs.getInt(KEY_IN_PROGRESS_VERSION, 0) != index.version) {
            prefs.edit().putInt(KEY_IN_PROGRESS_VERSION, index.version).apply()
        }
        val needed = VoicePackPlanner.packsNeeded(index, installedIds(), targetScope)
        val total = needed.sumOf { it.bytes }
        if (needed.isNotEmpty()) {
            voiceDir.mkdirs()
            partDir.mkdirs()
            if (appContext.filesDir.usableSpace < total + MIN_FREE) {
                _state.value = VoicePackState.Error("Ruang penyimpanan tablet kurang. Hapus beberapa berkas lalu coba lagi.", total)
                return
            }
        }
        var doneBefore = 0L
        _state.value = VoicePackState.Downloading(0, total)
        for (pack in needed) {
            coroutineContext.ensureActive()
            val zip = File(partDir, pack.name + ".part")
            downloadFile(pack, zip) { got -> _state.value = VoicePackState.Downloading(doneBefore + got, total) }
            if (sha256(zip) != pack.sha256) {
                zip.delete()
                throw IOException("Hash tidak cocok untuk ${pack.name}")
            }
            unpack(zip, pack.keys.toHashSet())
            zip.delete()
            val ids = installedIds().toMutableSet().also { it.add(pack.installId) }
            prefs.edit().putStringSet(KEY_PACKS, ids).apply()
            doneBefore += pack.bytes
        }
        // Forget packs the list dropped, then delete clips the list no longer names.
        val current = VoicePackPlanner.validPacks(index).map { it.installId }.toSet()
        prefs.edit()
            .putStringSet(KEY_PACKS, installedIds().filterTo(HashSet()) { it in current })
            .putInt(KEY_VERSION, index.version)
            .putInt(KEY_IN_PROGRESS_VERSION, 0)
            .apply()
        cleanup(index)
        updateScopeMetrics(index)
        _state.value = stateFor(index)
    }

    private suspend fun downloadFile(pack: VoicePackFile, dest: File, onBytes: (Long) -> Unit) {
        var have = if (dest.exists()) dest.length() else 0L
        if (have > pack.bytes) {
            dest.delete()
            have = 0L
        }
        if (have == pack.bytes) {
            onBytes(have)
            return
        }
        val b = Request.Builder().url(BASE_URL + pack.name)
        if (have > 0) b.header("Range", "bytes=$have-")
        http.newCall(b.build()).execute().use { r ->
            if (r.code == 416) { // our partial file is bad
                dest.delete()
                throw IOException("Unduhan sebagian tidak valid")
            }
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            val resumed = r.code == 206 && have > 0
            if (!resumed) have = 0L
            val body = r.body ?: throw IOException("Isi kosong")
            FileOutputStream(dest, resumed).use { out ->
                body.byteStream().use { input ->
                    val buf = ByteArray(64 * 1024)
                    var got = have
                    var lastReport = 0L
                    while (true) {
                        coroutineContext.ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        got += n
                        if (got > pack.bytes) {
                            dest.delete()
                            throw IOException("Ukuran berkas suara melebihi perkiraan")
                        }
                        out.write(buf, 0, n)
                        if (got - lastReport >= 256 * 1024) {
                            lastReport = got
                            onBytes(got)
                        }
                    }
                    onBytes(got)
                }
            }
        }
    }

    private fun sha256(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private suspend fun unpack(zip: File, wanted: Set<String>) {
        val voiceCanonical = voiceDir.canonicalPath
        ZipInputStream(zip.inputStream().buffered()).use { zin ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                coroutineContext.ensureActive()
                val entry = zin.nextEntry ?: break
                val key = if (entry.isDirectory) null else VoicePackPlanner.keyOfEntry(entry.name)
                if (key == null || key !in wanted) continue
                val tmp = File(voiceDir, "$key.ogg.tmp")
                val target = File(voiceDir, "$key.ogg")
                if (!tmp.canonicalPath.startsWith(voiceCanonical + File.separator) ||
                    !target.canonicalPath.startsWith(voiceCanonical + File.separator)
                ) {
                    throw IOException("Lokasi berkas suara tidak valid")
                }
                var written = 0L
                FileOutputStream(tmp).use { out ->
                    while (true) {
                        val n = zin.read(buf)
                        if (n < 0) break
                        written += n
                        if (written > MAX_CLIP_BYTES) {
                            tmp.delete()
                            throw IOException("Ukuran klip suara melebihi batas aman")
                        }
                        out.write(buf, 0, n)
                    }
                }
                if (!tmp.renameTo(target)) {
                    target.delete()
                    if (!tmp.renameTo(target)) throw IOException("Tidak bisa menyimpan $key")
                }
            }
        }
    }

    private fun cleanup(index: VoiceIndex) {
        val files = voiceDir.listFiles() ?: return
        val onDisk = files.filter { it.name.endsWith(".ogg") }.map { it.name.removeSuffix(".ogg") }
        for (key in VoicePackPlanner.clipsToDelete(onDisk, index)) File(voiceDir, "$key.ogg").delete()
        files.filter { it.name.endsWith(".tmp") }.forEach { it.delete() }
    }

    companion object {
        private const val TAG = "VoicePack"
        private const val PREFS = "haho_voice_pack"
        private const val KEY_PACKS = "installed_packs"
        private const val KEY_VERSION = "installed_version"
        private const val KEY_IN_PROGRESS_VERSION = "in_progress_version"
        private const val KEY_SCOPE = "selected_scope"
        private const val KEY_PROMPT = "prompt_shown"
        const val MIN_COMPATIBLE_VOICE_VERSION = 8
        private const val MIN_FREE = 50L * 1024 * 1024
        const val INDEX_NAME = "voice-index.json"
        const val BASE_URL = "https://github.com/hystericmoon/haho-learn/releases/download/voice-pack/"

        private const val MAX_INDEX_BYTES = 10L * 1024L * 1024L
        private const val MAX_CLIP_BYTES = 2L * 1024L * 1024L

        fun isCompatibleInstalled(context: Context): Boolean {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return VoicePackPlanner.isVersionCompatible(
                prefs.getInt(KEY_VERSION, 0),
                MIN_COMPATIBLE_VOICE_VERSION
            )
        }

        @Volatile private var instance: VoicePackManager? = null

        fun get(context: Context): VoicePackManager =
            instance ?: synchronized(this) {
                instance ?: VoicePackManager(context.applicationContext).also { instance = it }
            }
    }
}
