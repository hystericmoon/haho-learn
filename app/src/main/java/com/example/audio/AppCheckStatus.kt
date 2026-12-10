package com.example.audio

import android.util.Log
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface AppCheckState {
    data object Unknown : AppCheckState
    data object Ready : AppCheckState
    data class Failed(val reason: String, val atMillis: Long) : AppCheckState
}

/**
 * Process-wide App Check health plus the Gemini circuit breaker: after a failure, Gemini counts
 * as unavailable for [UNAVAILABLE_WINDOW_MS]; afterwards one forced token refresh decides.
 */
object AppCheckStatus {
    private const val TAG = "AppCheckStatus"
    const val UNAVAILABLE_WINDOW_MS = 10 * 60 * 1000L

    private val _state = MutableStateFlow<AppCheckState>(AppCheckState.Unknown)
    val state: StateFlow<AppCheckState> = _state

    /** True while the circuit breaker is open: callers must not try Gemini. */
    fun isGeminiBlocked(now: Long = System.currentTimeMillis()): Boolean {
        val s = _state.value
        return s is AppCheckState.Failed && now - s.atMillis < UNAVAILABLE_WINDOW_MS
    }

    /** True when the window has passed and a forced refresh should run before retrying. */
    fun needsRetryRefresh(): Boolean = _state.value is AppCheckState.Failed && !isGeminiBlocked()

    fun markFailed(reason: String) {
        _state.value = AppCheckState.Failed(reason, System.currentTimeMillis())
    }

    fun markReady() {
        _state.value = AppCheckState.Ready
    }

    /** Marks failure when [error] (or a cause) mentions App Check. Returns true if it did. */
    fun reportError(error: Throwable?): Boolean {
        var t = error
        var depth = 0
        while (t != null && depth < 5) {
            if (t.message?.contains("App Check", ignoreCase = true) == true) {
                markFailed(t.message ?: t.javaClass.simpleName)
                return true
            }
            t = t.cause
            depth++
        }
        return false
    }

    /** Fetches a token (forced refresh if [forceRefresh]) and updates [state]. */
    fun refresh(forceRefresh: Boolean) {
        try {
            FirebaseAppCheck.getInstance().getAppCheckToken(forceRefresh)
                .addOnSuccessListener { markReady() }
                .addOnFailureListener { e ->
                    Log.w(TAG, "App Check token fetch failed", e)
                    markFailed(e.message ?: e.javaClass.simpleName)
                }
        } catch (e: Exception) {
            Log.w(TAG, "App Check token fetch failed", e)
            markFailed(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Parent "Coba lagi": reset the breaker and force a new token. */
    fun retry() {
        _state.value = AppCheckState.Unknown
        refresh(forceRefresh = true)
    }

    /** Suspending forced refresh used before the single retry after the window. */
    suspend fun refreshAndAwait(): Boolean = suspendCancellableCoroutine { cont ->
        try {
            FirebaseAppCheck.getInstance().getAppCheckToken(true)
                .addOnSuccessListener {
                    markReady()
                    if (cont.isActive) cont.resume(true)
                }
                .addOnFailureListener { e ->
                    Log.w(TAG, "App Check token refresh failed", e)
                    markFailed(e.message ?: e.javaClass.simpleName)
                    if (cont.isActive) cont.resume(false)
                }
        } catch (e: Exception) {
            Log.w(TAG, "App Check token refresh failed", e)
            markFailed(e.message ?: e.javaClass.simpleName)
            if (cont.isActive) cont.resume(false)
        }
    }
}
