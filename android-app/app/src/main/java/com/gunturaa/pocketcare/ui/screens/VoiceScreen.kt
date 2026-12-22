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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.VoiceMessage
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

private val QUICK_PROMPTS = listOf(
    "Rekap pengeluaran hari ini",
    "Putar lagu lofi",
    "Cek laptop",
    "Screenshot laptop",
    "Timer 15 menit",
    "Boss Key"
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
    onOpenSettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    var draftText by remember { mutableStateOf("") }
    val xzState = state.xiaozhiState

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Centerpiece Animated Xiaozhi Character Stage
            item {
                PocketCard(radius = 24.dp, padding = 20.dp) {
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (state.xiaozhiEmotion.isNotBlank()) {
                                    StatusTag(label = state.xiaozhiEmotion, kind = StampKind.NEUTRAL)
                                }
                                StatusTag(
                                    label = if (state.linuxConfig.isConfigured) "Linux Siap" else "10 MCP",
                                    kind = if (state.linuxConfig.isConfigured) StampKind.SUCCESS else StampKind.NEUTRAL
                                )
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // Interactive living droplet mascot: tap directly to act!
                        XiaozhiMascot(
                            state = xzState,
                            emotion = state.xiaozhiEmotion,
                            size = 124.dp,
                            onClick = {
                                when (xzState) {
                                    XiaozhiState.DISCONNECTED, XiaozhiState.AWAITING_ACTIVATION -> onConnectXiaozhi()
                                    XiaozhiState.READY -> onStartListening()
                                    XiaozhiState.LISTENING -> onStopListening()
                                    XiaozhiState.SPEAKING -> onAbortSpeaking()
                                    else -> {}
                                }
                            }
                        )

                        Spacer(Modifier.height(10.dp))

                        val stageTitle = when (xzState) {
                            XiaozhiState.DISCONNECTED -> "Ketuk aku untuk mulai."
                            XiaozhiState.CHECKING_OTA -> "Memeriksa Xiaozhi OTA..."
                            XiaozhiState.AWAITING_ACTIVATION -> "Masukkan kode 6 digit."
                            XiaozhiState.CONNECTING -> "Menyambung ke Xiaozhi..."
                            XiaozhiState.READY -> "Xiaozhi siap bicara."
                            XiaozhiState.LISTENING -> "Aku mendengarkan..."
                            XiaozhiState.SPEAKING -> "Xiaozhi menjawab..."
                        }
                        Text(
                            text = stageTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "ID ${state.xiaozhiConfig.deviceId}",
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )

                        Spacer(Modifier.height(16.dp))

                        when (xzState) {
                            XiaozhiState.DISCONNECTED, XiaozhiState.AWAITING_ACTIVATION -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PrimaryActionButton(
                                        text = "Hubungkan Xiaozhi",
                                        onClick = onConnectXiaozhi,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    SecondaryActionButton(
                                        text = "xiaozhi.me",
                                        onClick = onOpenXiaozhiConsole,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                            }
                            XiaozhiState.CHECKING_OTA, XiaozhiState.CONNECTING -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    PrimaryActionButton(
                                        text = "${xzState.label}...",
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
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    SecondaryActionButton(
                                        text = if (state.autoListenEnabled) "Auto: ON" else "Auto: OFF",
                                        onClick = onToggleAutoListen,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                SecondaryActionButton(
                                    text = "Putuskan Sesi",
                                    onClick = onDisconnectXiaozhi,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            XiaozhiState.LISTENING -> {
                                PrimaryActionButton(
                                    text = "Selesai Bicara (Kirim)",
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
                                        text = "Potong Suara",
                                        onClick = onAbortSpeaking,
                                        danger = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    PrimaryActionButton(
                                        text = "Bicara Lagi",
                                        onClick = onStartListening,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Stark Inverted 6-Digit Activation Card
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
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Masukkan 6 digit di atas pada xiaozhi.me (Add Device), lalu kembali dan ketuk Sudah, Sambung.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onInvertedSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryActionButton(
                                text = "Buka xiaozhi.me",
                                onInverted = true,
                                onClick = onOpenXiaozhiConsole,
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryActionButton(
                                text = "Sudah, Sambung",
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
                        title = "Koneksi Xiaozhi terputus",
                        description = state.xiaozhiError,
                        isError = true,
                        actionLabel = "Coba Sambung Lagi",
                        onAction = onConnectXiaozhi
                    )
                }
            }

            // Quick pill commands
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

            item {
                SectionHeader(
                    title = "Percakapan",
                    trailing = "${state.voiceMessages.size}"
                )
            }

            if (state.isVoiceProcessing) {
                item {
                    StateNoticeCard(
                        title = "Menjalankan perintah",
                        description = "Menghubungi perangkat, Google Sheets, atau Linux Mint Agent.",
                        isLoading = true
                    )
                }
            }

            if (state.voiceMessages.isEmpty()) {
                item {
                    StateNoticeCard(
                        title = "Mulai ngobrol dengan Xiaozhi",
                        description = "Ketuk karakter Xiaozhi di atas untuk tersambung ke xiaozhi.me. Semua 10 tool MCP (musik, RAM, Sheets, alarm, clipboard, screenshot, slide, boss key) langsung aktif.",
                        actionLabel = "Atur Server & Linux",
                        onAction = onOpenSettings
                    )
                }
            } else {
                items(state.voiceMessages, key = { it.id }) { msg ->
                    VoiceMessageBubble(msg = msg)
                }
                item {
                    SecondaryActionButton(
                        text = "Bersihkan Riwayat",
                        onClick = onClearHistory,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Clean pill-style bottom input bar (like reference screenshot)
        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
            HorizontalDivider(color = colors.border, thickness = 1.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Tulis sesuatu ke Xiaozhi...") },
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
        radius = 18.dp,
        padding = 14.dp,
        inverted = !msg.isUser
    ) {
        val primaryFg = if (msg.isUser) colors.textPrimary else colors.onInvertedPrimary
        val secondaryFg = if (msg.isUser) colors.textSecondary else colors.onInvertedSecondary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (msg.isUser) "Kamu" else "Xiaozhi",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = primaryFg
                )
                if (msg.actionTag != null) {
                    StatusTag(label = msg.actionTag, kind = StampKind.SUCCESS)
                }
            }
            Text(
                text = ByteFormatter.formatShortTime(msg.timestamp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = secondaryFg
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            color = primaryFg
        )
    }
}
