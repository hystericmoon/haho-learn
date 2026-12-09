package com.example.data.update

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.ActivityResult
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface PlayUpdateUiState {
    data object Idle : PlayUpdateUiState
    data object Checking : PlayUpdateUiState
    data object UpToDate : PlayUpdateUiState
    data class Available(
        val availableVersionCode: Int,
        val supportsFlexible: Boolean,
        val supportsImmediate: Boolean
    ) : PlayUpdateUiState

    data class Downloading(
        val bytesDownloaded: Long,
        val totalBytesToDownload: Long
    ) : PlayUpdateUiState {
        val progressFraction: Float
            get() = if (totalBytesToDownload > 0L) {
                (bytesDownloaded.toFloat() / totalBytesToDownload.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
    }

    data object DownloadedReadyToInstall : PlayUpdateUiState
    data object Installing : PlayUpdateUiState
    data class Message(val text: String, val isWarning: Boolean = false) : PlayUpdateUiState
}

/**
 * Official Google Play In-App Updates controller using Play Core (`app-update-ktx`).
 * Handles Flexible (background download + one-tap restart) and Immediate updates directly
 * inside the app without opening a browser or external website.
 */
class PlayInAppUpdateController(context: Context) {
    private val appContext = context.applicationContext
    private val playUpdateManager = AppUpdateManagerFactory.create(appContext)

    private val _state = MutableStateFlow<PlayUpdateUiState>(PlayUpdateUiState.Idle)
    val state: StateFlow<PlayUpdateUiState> = _state.asStateFlow()

    @Volatile
    private var cachedUpdateInfo: AppUpdateInfo? = null

    private val installStateListener = InstallStateUpdatedListener { installState ->
        when (installState.installStatus()) {
            InstallStatus.PENDING -> {
                _state.value = PlayUpdateUiState.Downloading(0L, 0L)
            }
            InstallStatus.DOWNLOADING -> {
                _state.value = PlayUpdateUiState.Downloading(
                    bytesDownloaded = installState.bytesDownloaded(),
                    totalBytesToDownload = installState.totalBytesToDownload()
                )
            }
            InstallStatus.DOWNLOADED -> {
                _state.value = PlayUpdateUiState.DownloadedReadyToInstall
            }
            InstallStatus.INSTALLING -> {
                _state.value = PlayUpdateUiState.Installing
            }
            InstallStatus.INSTALLED -> {
                cachedUpdateInfo = null
                _state.value = PlayUpdateUiState.UpToDate
            }
            InstallStatus.CANCELED -> {
                _state.value = PlayUpdateUiState.Message(
                    text = "Pembaruan dibatalkan. Kamu bisa memperbarui kapan saja dari sini.",
                    isWarning = false
                )
            }
            InstallStatus.FAILED -> {
                _state.value = PlayUpdateUiState.Message(
                    text = "Pembaruan Google Play belum berhasil (kode ${installState.installErrorCode()}). Coba lagi nanti.",
                    isWarning = true
                )
            }
            else -> Unit
        }
    }

    init {
        try {
            playUpdateManager.registerListener(installStateListener)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register Play In-App Update listener", e)
        }
    }

    fun checkForUpdate(silent: Boolean = false) {
        if (!silent) {
            _state.value = PlayUpdateUiState.Checking
        }
        try {
            playUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    handleAppUpdateInfo(info, launcher = null, autoStart = false, silent = silent)
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "Play In-App Update check unavailable", error)
                    if (!silent) {
                        _state.value = PlayUpdateUiState.Message(
                            text = "Pembaruan langsung di dalam aplikasi aktif otomatis saat aplikasi dipasang melalui Google Play Store.",
                            isWarning = false
                        )
                    }
                }
        } catch (e: Exception) {
            Log.w(TAG, "Play In-App Update check failed", e)
            if (!silent) {
                _state.value = PlayUpdateUiState.Message(
                    text = "Layanan pembaruan Google Play belum tersedia di perangkat ini.",
                    isWarning = true
                )
            }
        }
    }

    fun startInAppUpdate(
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        preferImmediate: Boolean = false
    ) {
        val existing = cachedUpdateInfo
        if (existing != null) {
            launchFlow(existing, launcher, preferImmediate)
            return
        }

        _state.value = PlayUpdateUiState.Checking
        try {
            playUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    handleAppUpdateInfo(
                        info = info,
                        launcher = launcher,
                        autoStart = true,
                        silent = false,
                        preferImmediate = preferImmediate
                    )
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "Could not start Play In-App Update", error)
                    _state.value = PlayUpdateUiState.Message(
                        text = "Pembaruan langsung di dalam aplikasi aktif otomatis setelah aplikasi dipasang dari Google Play Store.",
                        isWarning = false
                    )
                }
        } catch (e: Exception) {
            Log.w(TAG, "Error launching Play In-App Update", e)
            _state.value = PlayUpdateUiState.Message(
                text = "Gagal memulai pembaruan Google Play saat ini.",
                isWarning = true
            )
        }
    }

    fun resumeStalledUpdateIfNeeded(launcher: ActivityResultLauncher<IntentSenderRequest>) {
        try {
            playUpdateManager.appUpdateInfo
                .addOnSuccessListener { info ->
                    when {
                        info.installStatus() == InstallStatus.DOWNLOADED -> {
                            cachedUpdateInfo = info
                            _state.value = PlayUpdateUiState.DownloadedReadyToInstall
                        }
                        info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS -> {
                            cachedUpdateInfo = info
                            launchFlow(info, launcher, preferImmediate = true)
                        }
                    }
                }
                .addOnFailureListener {
                    // Expected on sideloaded / non-Play builds; stay silent.
                }
        } catch (_: Exception) {
        }
    }

    fun completeFlexibleUpdate() {
        try {
            _state.value = PlayUpdateUiState.Installing
            playUpdateManager.completeUpdate()
                .addOnFailureListener { error ->
                    Log.e(TAG, "completeUpdate() failed", error)
                    _state.value = PlayUpdateUiState.Message(
                        text = "Gagal menyelesaikan pemasangan pembaruan. Coba ketuk lagi.",
                        isWarning = true
                    )
                }
        } catch (e: Exception) {
            Log.e(TAG, "completeUpdate() threw", e)
            _state.value = PlayUpdateUiState.Message(
                text = "Gagal memulai ulang aplikasi untuk pembaruan.",
                isWarning = true
            )
        }
    }

    fun onUpdateFlowResult(resultCode: Int) {
        when (resultCode) {
            Activity.RESULT_OK -> {
                // User accepted; InstallStateUpdatedListener will emit download progress.
                Log.d(TAG, "In-app update flow accepted by user.")
            }
            Activity.RESULT_CANCELED -> {
                _state.value = PlayUpdateUiState.Message(
                    text = "Pembaruan ditunda. Kamu bisa memperbarui kapan saja di menu Orang Tua.",
                    isWarning = false
                )
            }
            ActivityResult.RESULT_IN_APP_UPDATE_FAILED -> {
                _state.value = PlayUpdateUiState.Message(
                    text = "Pembaruan Google Play gagal dijalankan. Pastikan sambungan internet stabil lalu coba lagi.",
                    isWarning = true
                )
            }
        }
    }

    fun release() {
        try {
            playUpdateManager.unregisterListener(installStateListener)
        } catch (_: Exception) {
        }
    }

    private fun handleAppUpdateInfo(
        info: AppUpdateInfo,
        launcher: ActivityResultLauncher<IntentSenderRequest>?,
        autoStart: Boolean,
        silent: Boolean,
        preferImmediate: Boolean = false
    ) {
        if (info.installStatus() == InstallStatus.DOWNLOADED) {
            cachedUpdateInfo = info
            _state.value = PlayUpdateUiState.DownloadedReadyToInstall
            return
        }

        val availability = info.updateAvailability()
        if (availability == UpdateAvailability.UPDATE_AVAILABLE ||
            availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS
        ) {
            cachedUpdateInfo = info
            val supportsFlexible = info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            val supportsImmediate = info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)

            if (autoStart && launcher != null && (supportsFlexible || supportsImmediate)) {
                launchFlow(info, launcher, preferImmediate)
            } else if (supportsFlexible || supportsImmediate) {
                _state.value = PlayUpdateUiState.Available(
                    availableVersionCode = info.availableVersionCode(),
                    supportsFlexible = supportsFlexible,
                    supportsImmediate = supportsImmediate
                )
            } else if (!silent) {
                _state.value = PlayUpdateUiState.UpToDate
            }
        } else if (!silent) {
            cachedUpdateInfo = null
            _state.value = PlayUpdateUiState.UpToDate
        }
    }

    private fun launchFlow(
        info: AppUpdateInfo,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        preferImmediate: Boolean
    ) {
        val updateType = when {
            preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> {
                _state.value = PlayUpdateUiState.UpToDate
                return
            }
        }

        try {
            val started = playUpdateManager.startUpdateFlowForResult(
                info,
                launcher,
                AppUpdateOptions.newBuilder(updateType).build()
            )
            if (!started) {
                _state.value = PlayUpdateUiState.Message(
                    text = "Dialog pembaruan Google Play belum dapat dibuka saat ini.",
                    isWarning = true
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "startUpdateFlowForResult failed", e)
            _state.value = PlayUpdateUiState.Message(
                text = "Gagal membuka pembaruan di dalam aplikasi.",
                isWarning = true
            )
        }
    }

    companion object {
        private const val TAG = "PlayInAppUpdate"
    }
}
