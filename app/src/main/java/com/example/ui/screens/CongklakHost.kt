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
import com.example.games.congklak.CongklakGame
import com.example.games.congklak.CongklakSave
import com.example.games.congklak.CongklakSound
import com.example.ui.components.isReducedMotionEnabled

internal const val CONGKLAK_PREFS = "haho_congklak_prefs"

internal fun congklakSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [CongklakGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [CongklakSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun CongklakHost(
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
        context.applicationContext.getSharedPreferences(CONGKLAK_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = congklakSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(CongklakSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    CongklakGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onGameFinished = {
            // Finished game counts and unlocked seed sets are already persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                CongklakSound.SCOOP -> ClaySoundEffects.cardFlip()
                CongklakSound.DROP -> ClaySoundEffects.tap()
                CongklakSound.STORE -> ClaySoundEffects.sticker()
                CongklakSound.CAPTURE -> ClaySoundEffects.correct()
                CongklakSound.FINISH -> ClaySoundEffects.star()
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
