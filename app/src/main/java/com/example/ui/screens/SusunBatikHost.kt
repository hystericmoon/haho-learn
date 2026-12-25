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
import com.example.games.susunbatik.SusunBatikGame
import com.example.games.susunbatik.SusunBatikSave
import com.example.games.susunbatik.SusunBatikSound
import com.example.ui.components.isReducedMotionEnabled

internal const val SUSUN_BATIK_PREFS = "haho_susun_batik_prefs"

internal fun susunBatikSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [SusunBatikGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [SusunBatikSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun SusunBatikHost(
    childCloudKey: Long,
    onExit: () -> Unit,
    canStartRound: Boolean,
    onRoundStarted: () -> Unit,
    startInCollection: Boolean,
    dailyLimitReached: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences(SUSUN_BATIK_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = susunBatikSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(SusunBatikSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    SusunBatikGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onRoundFinished = { _ ->
            // Finished cloth IDs are already persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                SusunBatikSound.PICK -> ClaySoundEffects.tap()
                SusunBatikSound.PLACE -> ClaySoundEffects.sticker()
                SusunBatikSound.RETURN -> ClaySoundEffects.tab()
                SusunBatikSound.LINE -> ClaySoundEffects.correct()
                SusunBatikSound.CLOTH -> ClaySoundEffects.star()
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
