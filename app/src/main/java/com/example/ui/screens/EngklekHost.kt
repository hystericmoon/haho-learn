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
import com.example.games.engklek.EngklekGame
import com.example.games.engklek.EngklekSave
import com.example.games.engklek.EngklekSound
import com.example.ui.components.isReducedMotionEnabled

internal const val ENGKLEK_PREFS = "haho_engklek_prefs"

internal fun engklekSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [EngklekGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [EngklekSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun EngklekHost(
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
        context.applicationContext.getSharedPreferences(ENGKLEK_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = engklekSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(EngklekSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    EngklekGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onGameFinished = {
            // Won houses are already persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                EngklekSound.TOSS -> ClaySoundEffects.cardFlip()
                EngklekSound.LAND -> ClaySoundEffects.sticker()
                EngklekSound.HOP -> ClaySoundEffects.tap()
                EngklekSound.WOBBLE -> ClaySoundEffects.tab()
                EngklekSound.PICKUP -> ClaySoundEffects.correct()
                EngklekSound.ROUND -> ClaySoundEffects.correct()
                EngklekSound.HOUSE -> ClaySoundEffects.star()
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
