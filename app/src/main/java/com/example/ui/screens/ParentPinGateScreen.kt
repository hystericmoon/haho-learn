package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ParentPinMode
import com.example.ui.ParentUiState
import com.example.ui.components.ClayGlassButton
import com.example.ui.components.ClayGlassCard
import com.example.ui.components.ClayGlassPill
import com.example.ui.components.HahoIconButton
import com.example.ui.components.clayGlassSurface
import com.example.ui.theme.ClayCardLip
import com.example.ui.theme.ClayCocoa
import com.example.ui.theme.ClayCoralTint
import com.example.ui.theme.ClayCoralTintLip
import com.example.ui.theme.ClayCreamCanvas
import com.example.ui.theme.ClayGlassWhite
import com.example.ui.theme.ClayMintGreen
import com.example.ui.theme.ClayMintLip
import com.example.ui.theme.ClaySkyTint
import com.example.ui.theme.ClaySkyTintLip
import com.example.ui.theme.ClaySunnyLip
import com.example.ui.theme.ClaySunnyTint
import com.example.ui.theme.ClaySunnyTintLip
import com.example.ui.theme.ClaySunnyYellow
import com.example.ui.theme.HahoTokens
import com.example.ui.theme.InkMuted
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
            .background(ClayCreamCanvas)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 680.dp
        // Short phones (360x640): compact lock halo and keys so all four keypad rows fit without scrolling.
        val shortScreen = maxHeight < 680.dp

        ClayGlassCard(
            fillColor = ClayGlassWhite,
            lipColor = ClayCardLip,
            cornerRadius = 28.dp,
            lipHeight = 6.dp,
            contentPadding = PaddingValues(if (shortScreen) 16.dp else 22.dp),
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
                        modifier = Modifier
                            .weight(0.52f)
                            .alpha(if (pinLocked) 0.4f else 1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (shortScreen) 8.dp else 16.dp),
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
                        illustrationSize = if (shortScreen) 48.dp else 76.dp,
                        compact = shortScreen,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PinNumericPadPane(
                        state = state,
                        onAppendDigit = { if (!pinLocked) onAppendDigit(it) },
                        onBackspace = { if (!pinLocked) onBackspace() },
                        onClear = { if (!pinLocked) onClear() },
                        onSubmitRecoveryAnswer = onSubmitRecoveryAnswer,
                        keyVerticalPadding = if (shortScreen) 8.dp else 14.dp,
                        rowSpacing = if (shortScreen) 8.dp else 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (pinLocked) 0.4f else 1f)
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
    illustrationSize: Dp = 76.dp,
    compact: Boolean = false
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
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
                fillColor = ClaySunnyTint,
                iconTint = ClayCocoa,
                modifier = Modifier.testTag("parent_pin_back")
            )
            ClayGlassPill(
                text = "Area Orang Tua",
                fillColor = ClaySkyTint,
                lipColor = ClaySkyTintLip,
                textColor = ClayCocoa
            )
        }

        // Soft circular clay halo with 3D clay padlock
        Box(
            modifier = Modifier
                .size(illustrationSize + 14.dp)
                .clayGlassSurface(
                    fillColor = ClaySunnyTint,
                    lipColor = ClaySunnyTintLip,
                    cornerRadius = 999.dp,
                    lipHeight = 4.dp
                )
                .padding(bottom = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.clay_ic_lock),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(illustrationSize * 0.72f)
            )
        }

        Text(
            text = titleText,
            style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall)
                .copy(fontWeight = FontWeight.ExtraBold),
            color = ClayCocoa,
            textAlign = TextAlign.Center
        )

        Text(
            text = subtitleText,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            textAlign = TextAlign.Center
        )

        if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) {
            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 20.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                modifier = Modifier.testTag("recovery_answer_box")
            ) {
                Text(
                    text = state.pinInput.ifEmpty { "?" },
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ClayCocoa
                )
            }
        } else {
            // Soft clay 4-dot PIN indicator
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .testTag("pin_dots_row")
            ) {
                for (i in 0 until 4) {
                    val filled = i < state.pinInput.length
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clayGlassSurface(
                                fillColor = if (filled) ClaySunnyYellow else ClayCreamCanvas,
                                lipColor = if (filled) ClaySunnyLip else ClayCardLip,
                                cornerRadius = 999.dp,
                                lipHeight = 3.dp
                            )
                    )
                }
            }
        }

        if (state.pinError != null) {
            ClayGlassCard(
                fillColor = ClayCoralTint,
                lipColor = ClayCoralTintLip,
                cornerRadius = 16.dp,
                lipHeight = 3.dp,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.pinError,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = ClayCocoa,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (state.pinMode == ParentPinMode.UNLOCK) {
            ClayGlassButton(
                text = "Lupa PIN?",
                onClick = onOpenForgotChallenge,
                fillColor = ClayCoralTint,
                lipColor = ClayCoralTintLip,
                textColor = ClayCocoa,
                leadingIcon = Icons.Rounded.LockReset,
                height = 48.dp,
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
    keyVerticalPadding: Dp = 14.dp,
    rowSpacing: Dp = 10.dp
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(rowSpacing)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { digit ->
                    ClayGlassCard(
                        fillColor = SurfaceWhite,
                        lipColor = ClayCardLip,
                        cornerRadius = 18.dp,
                        lipHeight = 4.dp,
                        contentPadding = PaddingValues(vertical = keyVerticalPadding),
                        onClick = { onAppendDigit(digit) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = HahoTokens.TouchTargetMin)
                            .testTag("pin_key_$digit")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = digit,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ClayCocoa,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ClayGlassCard(
                fillColor = ClayCoralTint,
                lipColor = ClayCoralTintLip,
                cornerRadius = 18.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(vertical = keyVerticalPadding),
                onClick = onClear,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .testTag("pin_key_clear")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ulang",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        textAlign = TextAlign.Center
                    )
                }
            }
            ClayGlassCard(
                fillColor = SurfaceWhite,
                lipColor = ClayCardLip,
                cornerRadius = 18.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(vertical = keyVerticalPadding),
                onClick = { onAppendDigit("0") },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .testTag("pin_key_0")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ClayCocoa,
                        textAlign = TextAlign.Center
                    )
                }
            }
            ClayGlassCard(
                fillColor = ClaySunnyTint,
                lipColor = ClaySunnyTintLip,
                cornerRadius = 18.dp,
                lipHeight = 4.dp,
                contentPadding = PaddingValues(vertical = keyVerticalPadding),
                onClick = onBackspace,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = HahoTokens.TouchTargetMin)
                    .testTag("pin_key_backspace")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = stringResource(R.string.cd_backspace),
                        tint = ClayCocoa
                    )
                }
            }
        }

        if (state.pinMode == ParentPinMode.FORGOT_CHALLENGE) {
            Spacer(Modifier.height(2.dp))
            ClayGlassButton(
                text = "Atur Ulang PIN",
                onClick = onSubmitRecoveryAnswer,
                enabled = state.pinInput.isNotEmpty(),
                fillColor = ClayMintGreen,
                lipColor = ClayMintLip,
                textColor = ClayCocoa,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("recovery_submit_button")
            )
        }
    }
}
