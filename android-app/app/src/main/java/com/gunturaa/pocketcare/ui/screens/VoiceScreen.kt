package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.VoiceMessage
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

private val QUICK_PROMPTS = listOf(
    "Putar lagu lofi",
    "Rekap hari ini",
    "Cek laptop",
    "Timer 10 menit"
)

@Composable
fun VoiceScreen(
    state: PocketUiState,
    onConnectXiaozhi: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onAbortSpeaking: () -> Unit,
    onToggleAutoListen: () -> Unit,
    onOpenXiaozhiConsole: () -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onPinWidget: () -> Unit
) {
    val colors = LocalPocketColors.current
    var draftText by remember { mutableStateOf("") }
    val xzState = state.xiaozhiState

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Ultra-clean Animated Xiaozhi Stage
            item {
                PocketCard(radius = 26.dp, padding = 22.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusTag(
                                label = xzState.label,
                                kind = when (xzState) {
                                    XiaozhiState.READY -> StampKind.SUCCESS
                                    XiaozhiState.LISTENING -> StampKind.DANGER
                                    XiaozhiState.SPEAKING -> StampKind.ACCENT
                                    XiaozhiState.AWAITING_ACTIVATION, XiaozhiState.CHECKING_OTA, XiaozhiState.CONNECTING -> StampKind.WARNING
                                    XiaozhiState.DISCONNECTED -> StampKind.NEUTRAL
                                }
                            )
                            Text(
                                text = "Pasang Widget",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onPinWidget)
                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        XiaozhiMascot(
                            state = xzState,
                            emotion = state.xiaozhiEmotion,
                            size = 136.dp,
                            onClick = {
                                when (xzState) {
                                    XiaozhiState.DISCONNECTED, XiaozhiState.AWAITING_ACTIVATION -> onConnectXiaozhi()
                                    XiaozhiState.READY -> onStartListening()
                                    XiaozhiState.LISTENING -> onStopListening()
                                    XiaozhiState.SPEAKING -> onStartListening()
                                    else -> {}
                                }
                            }
                        )

                        Spacer(Modifier.height(12.dp))

                        val stageTitle = when (xzState) {
                            XiaozhiState.DISCONNECTED -> "Ketuk untuk mulai."
                            XiaozhiState.CHECKING_OTA -> "Menyiapkan..."
                            XiaozhiState.AWAITING_ACTIVATION -> "Masukkan kode 6 digit."
                            XiaozhiState.CONNECTING -> "Menyambung..."
                            XiaozhiState.READY -> "Siap bicara."
                            XiaozhiState.LISTENING -> "Mendengarkan..."
                            XiaozhiState.SPEAKING -> "Menjawab..."
                        }
                        Text(
                            text = stageTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(18.dp))

                        when (xzState) {
                            XiaozhiState.DISCONNECTED, XiaozhiState.AWAITING_ACTIVATION -> {
                                PrimaryActionButton(
                                    text = "Hubungkan Xiaozhi",
                                    onClick = onConnectXiaozhi,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            XiaozhiState.CHECKING_OTA, XiaozhiState.CONNECTING -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PrimaryActionButton(
                                        text = "Menyambung...",
                                        onClick = {},
                                        enabled = false,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    SecondaryActionButton(
                                        text = "Batal",
                                        onClick = onDisconnectXiaozhi,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                }
                            }
                            XiaozhiState.READY -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PrimaryActionButton(
                                        text = "Mulai Bicara",
                                        onClick = onStartListening,
                                        modifier = Modifier.weight(1.35f)
                                    )
                                    SecondaryActionButton(
                                        text = if (state.autoListenEnabled) "Auto ON" else "Auto OFF",
                                        onClick = onToggleAutoListen,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                }
                            }
                            XiaozhiState.LISTENING -> {
                                PrimaryActionButton(
                                    text = "Selesai Bicara",
                                    onClick = onStopListening,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            XiaozhiState.SPEAKING -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SecondaryActionButton(
                                        text = "Potong",
                                        onClick = onAbortSpeaking,
                                        danger = true,
                                        modifier = Modifier.weight(0.85f)
                                    )
                                    PrimaryActionButton(
                                        text = "Bicara Lagi",
                                        onClick = onStartListening,
                                        modifier = Modifier.weight(1.35f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6-Digit Activation Card (only visible on first-time pairing)
            if (state.xiaozhiActivationCode != null) {
                item {
                    PocketCard(radius = 22.dp, padding = 18.dp, inverted = true) {
                        Text(
                            text = "Kode aktivasi xiaozhi.me",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.onInvertedSecondary
                        )
                        Spacer(Modifier.height(6.dp))
                        MonoValueText(
                            text = state.xiaozhiActivationCode,
                            fontSizeSp = 32,
                            color = colors.onInvertedPrimary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryActionButton(
                                text = "xiaozhi.me",
                                onInverted = true,
                                onClick = onOpenXiaozhiConsole,
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryActionButton(
                                text = "Sambung",
                                onInverted = true,
                                onClick = onConnectXiaozhi,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (state.xiaozhiError != null) {
                item {
                    StateNoticeCard(
                        title = "Koneksi terputus",
                        description = state.xiaozhiError,
                        isError = true,
                        actionLabel = "Sambung Lagi",
                        onAction = onConnectXiaozhi
                    )
                }
            }

            // 4 Clean Quick Prompts
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (prompt in QUICK_PROMPTS) {
                        QuickVoicePill(
                            label = prompt,
                            enabled = !state.isVoiceProcessing,
                            onClick = { onSubmitPrompt(prompt) }
                        )
                    }
                }
            }

            if (state.isVoiceProcessing) {
                item {
                    StateNoticeCard(
                        title = "Memproses perintah",
                        description = "Mohon tunggu sebentar.",
                        isLoading = true
                    )
                }
            }

            if (state.voiceMessages.isNotEmpty()) {
                items(state.voiceMessages, key = { it.id }) { msg ->
                    VoiceMessageBubble(msg = msg)
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionButton(
                            text = "Hapus Chat",
                            onClick = onClearHistory,
                            modifier = Modifier.weight(1f)
                        )
                        if (xzState != XiaozhiState.DISCONNECTED) {
                            SecondaryActionButton(
                                text = "Putuskan",
                                onClick = onDisconnectXiaozhi,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else if (xzState != XiaozhiState.DISCONNECTED) {
                item {
                    SecondaryActionButton(
                        text = "Putuskan Sesi",
                        onClick = onDisconnectXiaozhi,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Clean Pill Input Bar
        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
            HorizontalDivider(color = colors.border, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Tulis pesan ke Xiaozhi...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draftText.isNotBlank() && !state.isVoiceProcessing) {
                                onSubmitPrompt(draftText)
                                draftText = ""
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )
                PrimaryActionButton(
                    text = "Kirim",
                    enabled = draftText.isNotBlank() && !state.isVoiceProcessing,
                    onClick = {
                        onSubmitPrompt(draftText)
                        draftText = ""
                    }
                )
            }
        }
    }
}

@Composable
private fun QuickVoicePill(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceVariant)
            .border(1.dp, colors.border, RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun VoiceMessageBubble(msg: VoiceMessage) {
    val colors = LocalPocketColors.current
    PocketCard(
        radius = 20.dp,
        padding = 16.dp,
        inverted = !msg.isUser
    ) {
        val fg = if (msg.isUser) colors.textPrimary else colors.onInvertedPrimary
        Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (msg.isUser) FontWeight.Medium else FontWeight.Normal,
            color = fg
        )
    }
}
