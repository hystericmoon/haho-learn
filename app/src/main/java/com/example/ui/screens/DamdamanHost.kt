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
import com.example.games.damdaman.DamdamanGame
import com.example.games.damdaman.DamdamanSave
import com.example.games.damdaman.DamdamanSound
import com.example.games.damdaman.fromJsonString
import com.example.games.damdaman.toJsonString
import com.example.ui.components.isReducedMotionEnabled

internal const val DAMDAMAN_PREFS = "haho_damdaman_prefs"

internal fun damdamanSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [DamdamanGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [DamdamanSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun DamdamanHost(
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
        context.applicationContext.getSharedPreferences(DAMDAMAN_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = damdamanSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(DamdamanSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    DamdamanGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onGameFinished = {
            // Unlocked piece sets and finished counts are persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                DamdamanSound.SELECT -> ClaySoundEffects.tap()
                DamdamanSound.MOVE -> ClaySoundEffects.cardFlip()
                DamdamanSound.CAPTURE -> ClaySoundEffects.correct()
                DamdamanSound.CHAIN -> ClaySoundEffects.sticker()
                DamdamanSound.FINISH -> ClaySoundEffects.star()
                DamdamanSound.INVALID -> ClaySoundEffects.tap()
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
