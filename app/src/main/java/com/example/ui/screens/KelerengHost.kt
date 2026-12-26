package com.example.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.audio.ClaySoundEffects
import com.example.games.kelereng.KelerengGame
import com.example.games.kelereng.KelerengSave
import com.example.games.kelereng.KelerengSound
import com.example.games.kelereng.fromJsonString
import com.example.games.kelereng.toJsonString
import com.example.ui.components.isReducedMotionEnabled

internal const val KELERENG_PREFS = "haho_kelereng_prefs"

internal fun kelerengSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [KelerengGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [KelerengSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun KelerengHost(
    childCloudKey: Long,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    canStartRound: Boolean = true,
    onRoundStarted: () -> Unit = {},
    startInCollection: Boolean = false,
    dailyLimitReached: Boolean = false
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(KELERENG_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = kelerengSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(KelerengSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    KelerengGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onGameFinished = {
            // Unlocked marble sets and finished counts are persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                KelerengSound.AIM -> ClaySoundEffects.tap()
                KelerengSound.FLICK -> ClaySoundEffects.cardFlip()
                KelerengSound.CLACK -> ClaySoundEffects.tap()
                KelerengSound.WALL -> ClaySoundEffects.tap()
                KelerengSound.KNOCK_OUT -> ClaySoundEffects.correct()
                KelerengSound.TURN -> ClaySoundEffects.sticker()
                KelerengSound.FINISH -> ClaySoundEffects.star()
                KelerengSound.INVALID -> ClaySoundEffects.tap()
            }
        },
        reducedMotion = reducedMotion,
        modifier = modifier,
        canStartRound = canStartRound,
        onRoundStarted = onRoundStarted,
        startInCollection = startInCollection,
        dailyLimitReached = dailyLimitReached
    )
}
