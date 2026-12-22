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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.gunturaa.pocketcare.ui.components.brutalShadow
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

private val QUICK_PROMPTS = listOf(
    "Cek RAM & penyimpanan",
    "Catat pengeluaran 25 ribu beli kopi",
    "Putar lagu lofi",
    "Cek laptop",
    "Pause musik laptop",
    "Kunci laptop"
)

@Composable
fun VoiceScreen(
    state: PocketUiState,
    onConnectXiaozhi: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onAbortSpeaking: () -> Unit,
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Native Xiaozhi AI Hub Hero
            item {
                PocketCard(
                    radius = 4.dp,
                    padding = 16.dp,
                    backgroundColor = colors.heroBg,
                    shadowOffset = 5.dp,
                    shadowColor = if (colors.isDark) colors.accent else colors.shadow
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "XIAOZHI AI (TANPA ESP32)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Device ID: ${state.xiaozhiConfig.deviceId}",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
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
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusTag(label = "Opus + MCP", kind = StampKind.ACCENT)
                        StatusTag(
                            label = if (state.linuxConfig.isConfigured) "Linux Siap" else "Linux Belum",
                            kind = if (state.linuxConfig.isConfigured) StampKind.SUCCESS else StampKind.NEUTRAL
                        )
                        if (state.xiaozhiEmotion.isNotBlank()) {
                            StatusTag(label = state.xiaozhiEmotion, kind = StampKind.NEUTRAL)
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    when (xzState) {
                        XiaozhiState.DISCONNECTED, XiaozhiState.AWAITING_ACTIVATION -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrimaryActionButton(
                                    text = "HUBUNGKAN XIAOZHI",
                                    onClick = onConnectXiaozhi,
                                    modifier = Modifier.weight(1.3f)
                                )
                                SecondaryActionButton(
                                    text = "XIAOZHI.ME",
                                    onClick = onOpenXiaozhiConsole,
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                        XiaozhiState.CHECKING_OTA, XiaozhiState.CONNECTING -> {
                            PrimaryActionButton(
                                text = "${xzState.label.uppercase()}...",
                                onClick = {},
                                enabled = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        XiaozhiState.READY -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrimaryActionButton(
                                    text = "MULAI BICARA",
                                    onClick = onStartListening,
                                    modifier = Modifier.weight(1.3f)
                                )
                                SecondaryActionButton(
                                    text = "PUTUSKAN",
                                    onClick = onDisconnectXiaozhi,
                                    modifier = Modifier.weight(0.8f)
                                )
                            }
                        }
                        XiaozhiState.LISTENING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SecondaryActionButton(
                                    text = "SELESAI BICARA (KIRIM)",
                                    onClick = onStopListening,
                                    danger = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                                SecondaryActionButton(
                                    text = "PUTUS",
                                    onClick = onDisconnectXiaozhi,
                                    modifier = Modifier.weight(0.6f)
                                )
                            }
                        }
                        XiaozhiState.SPEAKING -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SecondaryActionButton(
                                    text = "POTONG SUARA",
                                    onClick = onAbortSpeaking,
                                    danger = true,
                                    modifier = Modifier.weight(1.2f)
                                )
                                PrimaryActionButton(
                                    text = "BICARA LAGI",
                                    onClick = onStartListening,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 6-digit Activation Card for xiaozhi.me binding
            if (state.xiaozhiActivationCode != null) {
                item {
                    PocketCard(
                        radius = 4.dp,
                        padding = 16.dp,
                        backgroundColor = colors.accent,
                        shadowOffset = 5.dp
                    ) {
                        Text(
                            text = "KODE AKTIVASI 6 DIGIT XIAOZHI.ME",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = colors.onAccent
                        )
                        Spacer(Modifier.height(6.dp))
                        MonoValueText(
                            text = state.xiaozhiActivationCode,
                            fontSizeSp = 30,
                            color = colors.onAccent
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "1. Buka xiaozhi.me dan login.\n2. Tambah perangkat baru, masukkan 6 digit di atas.\n3. Kembali ke sini lalu klik HUBUNGKAN XIAOZHI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onAccent
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SecondaryActionButton(
                                text = "BUKA XIAOZHI.ME",
                                onClick = onOpenXiaozhiConsole,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryActionButton(
                                text = "SUDAH, SAMBUNG",
                                onClick = onConnectXiaozhi,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Error notice if connection/OTA failed
            if (state.xiaozhiError != null) {
                item {
                    StateNoticeCard(
                        title = "Koneksi Xiaozhi Bermasalah",
                        description = state.xiaozhiError,
                        isError = true,
                        actionLabel = "COBA SAMBUNG LAGI",
                        onAction = onConnectXiaozhi
                    )
                }
            }

            // Quick commands (also work offline!)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PERINTAH CEPAT HP & LINUX (1 KETUK)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Black,
                        color = colors.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (prompt in QUICK_PROMPTS) {
                            QuickVoiceChip(
                                label = prompt,
                                enabled = !state.isVoiceProcessing,
                                onClick = { onSubmitPrompt(prompt) }
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "PERCAKAPAN & LOG MCP",
                    trailing = "${state.voiceMessages.size} pesan"
                )
            }

            if (state.isVoiceProcessing) {
                item {
                    StateNoticeCard(
                        title = "Menjalankan perintah",
                        description = "Mengeksekusi aksi di perangkat, Google Sheets, atau Linux Mint Agent.",
                        isLoading = true
                    )
                }
            }

            if (state.voiceMessages.isEmpty()) {
                item {
                    StateNoticeCard(
                        title = "Siap ngobrol dengan Xiaozhi AI asli",
                        description = "Tekan HUBUNGKAN XIAOZHI untuk mendapatkan kode 6 digit xiaozhi.me (tanpa ESP32 & tanpa Gemini API Key). Setelah terhubung, Xiaozhi bisa ngobrol suara dan memanggil tool MCP musik, RAM, Google Sheets, dan Laptop Linux.",
                        actionLabel = "ATUR SERVER & LINUX",
                        onAction = onOpenSettings
                    )
                }
            } else {
                items(state.voiceMessages, key = { it.id }) { msg ->
                    VoiceMessageBubble(msg = msg)
                }
                item {
                    SecondaryActionButton(
                        text = "BERSIHKAN RIWAYAT CHAT",
                        onClick = onClearHistory,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
            HorizontalDivider(color = colors.border, thickness = 2.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = { Text("Kirim teks ke Xiaozhi / perintah...") },
                    singleLine = true,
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
                    text = "KIRIM",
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
private fun QuickVoiceChip(label: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .padding(end = 2.dp, bottom = 2.dp)
            .brutalShadow(color = colors.shadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 4.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(colors.surface)
            .border(2.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun VoiceMessageBubble(msg: VoiceMessage) {
    val colors = LocalPocketColors.current
    PocketCard(
        radius = 4.dp,
        padding = 12.dp,
        shadowOffset = 3.dp,
        backgroundColor = if (msg.isUser) colors.surface else colors.heroBg
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusTag(
                    label = if (msg.isUser) "Kamu" else "Xiaozhi",
                    kind = if (msg.isUser) StampKind.NEUTRAL else StampKind.ACCENT
                )
                if (msg.actionTag != null) {
                    StatusTag(label = msg.actionTag, kind = StampKind.SUCCESS)
                }
            }
            Text(
                text = ByteFormatter.formatShortTime(msg.timestamp),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 14.sp,
            color = colors.textPrimary
        )
    }
}
