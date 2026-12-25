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
import com.example.games.layangan.LayanganGame
import com.example.games.layangan.LayanganSave
import com.example.games.layangan.LayanganSound
import com.example.ui.components.isReducedMotionEnabled

internal const val LAYANGAN_PREFS = "haho_layangan_prefs"

internal fun layanganSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [LayanganGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [LayanganSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun LayanganHost(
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
        context.applicationContext.getSharedPreferences(LAYANGAN_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = layanganSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(LayanganSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    LayanganGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onGameFinished = {
            // Unlocked motifs and best altitude are persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                LayanganSound.PULL -> ClaySoundEffects.tap()
                LayanganSound.RELEASE -> ClaySoundEffects.cardFlip()
                LayanganSound.HOOP -> ClaySoundEffects.correct()
                LayanganSound.HUM -> ClaySoundEffects.tab()
                LayanganSound.CLOUD -> ClaySoundEffects.sticker()
                LayanganSound.FINISH -> ClaySoundEffects.star()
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
