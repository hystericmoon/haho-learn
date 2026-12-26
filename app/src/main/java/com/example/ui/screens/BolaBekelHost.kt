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
import com.example.games.bolabekel.BolaBekelGame
import com.example.games.bolabekel.BolaBekelSave
import com.example.games.bolabekel.BolaBekelSound
import com.example.games.bolabekel.fromJsonString
import com.example.games.bolabekel.toJsonString
import com.example.ui.components.isReducedMotionEnabled

internal const val BOLA_BEKEL_PREFS = "haho_bola_bekel_prefs"

internal fun bolaBekelSaveKey(childCloudKey: Long): String = "save_$childCloudKey"

/**
 * Thin host connecting [BolaBekelGame] to Haho Learn:
 * - persists per-child save JSON in SharedPreferences keyed by `childCloudKey`
 * - maps [BolaBekelSound] events to [ClaySoundEffects]
 * - passes [isReducedMotionEnabled]
 */
@Composable
internal fun BolaBekelHost(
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
        context.applicationContext.getSharedPreferences(BOLA_BEKEL_PREFS, Context.MODE_PRIVATE)
    }
    val prefKey = bolaBekelSaveKey(childCloudKey)
    var save by remember(childCloudKey) {
        mutableStateOf(BolaBekelSave.fromJsonString(prefs.getString(prefKey, null)))
    }
    val reducedMotion = isReducedMotionEnabled()

    BolaBekelGame(
        save = save,
        onSave = { updated ->
            save = updated
            prefs.edit().putString(prefKey, updated.toJsonString()).apply()
        },
        onGameFinished = {
            // Unlocked ball/seed sets and finished counts are persisted inside onSave.
        },
        onExit = onExit,
        onSound = { sound ->
            when (sound) {
                BolaBekelSound.TOSS -> ClaySoundEffects.cardFlip()
                BolaBekelSound.BOUNCE -> ClaySoundEffects.tap()
                BolaBekelSound.PICK -> ClaySoundEffects.sticker()
                BolaBekelSound.CATCH -> ClaySoundEffects.correct()
                BolaBekelSound.STAGE_UP -> ClaySoundEffects.correct()
                BolaBekelSound.DROP -> ClaySoundEffects.tap()
                BolaBekelSound.FINISH -> ClaySoundEffects.star()
                BolaBekelSound.INVALID -> ClaySoundEffects.tap()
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
