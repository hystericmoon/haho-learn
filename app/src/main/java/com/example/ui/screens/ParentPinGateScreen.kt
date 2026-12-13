package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ParentPinMode
import com.example.ui.ParentUiState
import com.example.ui.components.HahoButton
import com.example.ui.components.HahoIconButton
import com.example.ui.components.HahoStickerBadge
import com.example.ui.components.HahoTile
import com.example.ui.components.PadlockKeyIllustration
import com.example.ui.components.notebookDotBackground
import com.example.ui.theme.BorderCool
import com.example.ui.theme.FeedbackRetryBg
import com.example.ui.theme.CanvasParent
import com.example.ui.theme.InkBlack
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkPurple
import com.example.ui.theme.InkPurpleMuted
import com.example.ui.theme.KomoGreen
import com.example.ui.theme.KomoOrange
import com.example.ui.theme.PastelButter
import com.example.ui.theme.PastelMint
import com.example.ui.theme.PastelPeach
import com.example.ui.theme.PastelSky
import com.example.ui.theme.SunYellow
import com.example.ui.theme.SurfaceWhite

@Composable
fun ParentPinGateScreen(
    state: ParentUiState,
    onExit: () -> Unit,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onOpenForgotChallenge: () -> Unit,
    onCancelForgotChallenge: () -> Unit,
    onSubmitRecoveryAnswer: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) {
            onCancelForgotChallenge()
        } else {
            onExit()
        }
    }

    val pinLocked = state.pinLockRemainingSeconds > 0
    val titleText = when (state.pinMode) {
        ParentPinMode.CREATE_FIRST -> "Buat PIN Orang Tua"
        ParentPinMode.CONFIRM_NEW -> "Ulangi PIN Baru"
        ParentPinMode.UNLOCK -> "Masuk Area Orang Tua"
        ParentPinMode.FORGOT_CHALLENGE -> "Verifikasi Orang Tua"
    }

    val subtitleText = when (state.pinMode) {
        ParentPinMode.CREATE_FIRST -> "Buat 4 angka rahasia agar Area Orang Tua tetap terjaga."
        ParentPinMode.CONFIRM_NEW -> "Masukkan sekali lagi 4 angka PIN yang sama untuk menyimpan."
        ParentPinMode.UNLOCK -> "Masukkan 4 angka PIN Orang Tua untuk melihat laporan belajar anak."
        ParentPinMode.FORGOT_CHALLENGE -> "Jawab hitungan berikut untuk mengatur ulang PIN: ${state.recoveryPrompt}"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(CanvasParent)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 680.dp
        // Short phones (360x640): smaller padlock and keys so all four keypad rows fit without scrolling.
        val shortScreen = maxHeight < 680.dp

        HahoTile(
            fillColor = SurfaceWhite,
            borderColor = BorderCool,
            cornerRadius = HahoTokens.RadiusLarge,
            shadowSize = HahoTokens.ShadowSmall,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
        ) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PinGateInfoPane(
                        state = state,
                        titleText = titleText,
                        subtitleText = subtitleText,
                        onBack = {
                            if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) onCancelForgotChallenge()
                            else onExit()
                        },
                        onOpenForgotChallenge = onOpenForgotChallenge,
                        modifier = Modifier.weight(0.48f)
                    )
                    PinNumericPadPane(
                        state = state,
                        onAppendDigit = { if (!pinLocked) onAppendDigit(it) },
                        onBackspace = { if (!pinLocked) onBackspace() },
                        onClear = { if (!pinLocked) onClear() },
                        onSubmitRecoveryAnswer = onSubmitRecoveryAnswer,
                        modifier = Modifier.weight(0.52f).alpha(if (pinLocked) 0.4f else 1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (shortScreen) 10.dp else 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PinGateInfoPane(
                        state = state,
                        titleText = titleText,
                        subtitleText = subtitleText,
                        onBack = {
                            if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) onCancelForgotChallenge()
                            else onExit()
                        },
                        onOpenForgotChallenge = onOpenForgotChallenge,
                        illustrationSize = if (shortScreen) 48.dp else 92.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PinNumericPadPane(
                        state = state,
                        onAppendDigit = { if (!pinLocked) onAppendDigit(it) },
                        onBackspace = { if (!pinLocked) onBackspace() },
                        onClear = { if (!pinLocked) onClear() },
                        onSubmitRecoveryAnswer = onSubmitRecoveryAnswer,
                        keyVerticalPadding = if (shortScreen) 8.dp else 14.dp,
                        modifier = Modifier.fillMaxWidth().alpha(if (pinLocked) 0.4f else 1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PinGateInfoPane(
    state: ParentUiState,
    titleText: String,
    subtitleText: String,
    onBack: () -> Unit,
    onOpenForgotChallenge: () -> Unit,
    modifier: Modifier = Modifier,
    illustrationSize: Dp = 92.dp
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HahoIconButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                fillColor = PastelButter,
                modifier = Modifier.testTag("parent_pin_back")
            )
            HahoStickerBadge(text = "Area Orang Tua", fillColor = PastelSky)
        }

        PadlockKeyIllustration(size = illustrationSize)

        Text(
            text = titleText,
            style = MaterialTheme.typography.headlineMedium,
            color = InkPurple,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodyMedium,
            color = InkPurpleMuted,
            textAlign = TextAlign.Center
        )

        if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) {
            HahoTile(
                fillColor = PastelButter,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                modifier = Modifier.testTag("recovery_answer_box")
            ) {
                Text(
                    text = state.pinInput.ifEmpty { "?" },
                    style = MaterialTheme.typography.displayMedium,
                    color = InkPurple
                )
            }
        } else {
            // 4-dot PIN indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(vertical = 4.dp)
                    .testTag("pin_dots_row")
            ) {
                for (i in 0 until 4) {
                    val filled = i < state.pinInput.length
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(if (filled) SunYellow else SurfaceWhite, CircleShape)
                            .border(3.dp, InkPurple, CircleShape)
                    )
                }
            }
        }

        if (state.pinError != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(FeedbackRetryBg, androidx.compose.foundation.shape.RoundedCornerShape(HahoTokens.RadiusSmall))
                    .border(2.dp, KomoOrange, androidx.compose.foundation.shape.RoundedCornerShape(HahoTokens.RadiusSmall))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = state.pinError,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPurple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (state.pinMode == ParentPinMode.UNLOCK) {
            HahoButton(
                text = "Lupa PIN?",
                onClick = onOpenForgotChallenge,
                fillColor = PastelPeach,
                leadingIcon = Icons.Rounded.LockReset,
                shadowSize = 2.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                modifier = Modifier.testTag("parent_forgot_pin_button")
            )
        }
    }
}

@Composable
private fun PinNumericPadPane(
    state: ParentUiState,
    onAppendDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onSubmitRecoveryAnswer: () -> Unit,
    modifier: Modifier = Modifier,
    keyVerticalPadding: Dp = 14.dp
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { digit ->
                    HahoTile(
                        fillColor = SurfaceWhite,
                        cornerRadius = HahoTokens.RadiusMedium,
                        shadowSize = HahoTokens.ShadowSmall,
                        contentPadding = PaddingValues(vertical = keyVerticalPadding),
                        onClick = { onAppendDigit(digit) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_key_$digit")
                    ) {
                        Text(
                            text = digit,
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkPurple,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HahoTile(
                fillColor = PastelPeach,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(vertical = keyVerticalPadding),
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_clear")
            ) {
                Text(
                    text = "Ulang",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPurple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            HahoTile(
                fillColor = SurfaceWhite,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(vertical = keyVerticalPadding),
                onClick = { onAppendDigit("0") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_0")
            ) {
                Text(
                    text = "0",
                    style = MaterialTheme.typography.headlineSmall,
                    color = InkPurple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            HahoTile(
                fillColor = PastelButter,
                cornerRadius = HahoTokens.RadiusMedium,
                shadowSize = HahoTokens.ShadowSmall,
                contentPadding = PaddingValues(vertical = keyVerticalPadding),
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_backspace")
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = InkPurple
                    )
                }
            }
        }

        if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) {
            Spacer(Modifier.height(2.dp))
            HahoButton(
                text = "Atur Ulang PIN",
                onClick = onSubmitRecoveryAnswer,
                enabled = state.pinInput.isNotEmpty(),
                fillColor = KomoGreen,
                textColor = InkPurple,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recovery_submit_button")
            )
        }
    }
}
