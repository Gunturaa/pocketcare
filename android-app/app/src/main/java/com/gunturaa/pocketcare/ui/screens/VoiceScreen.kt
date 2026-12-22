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
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.VoiceMessage
import com.gunturaa.pocketcare.ui.PocketUiState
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
    onStartVoiceCapture: () -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onClearHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    var draftText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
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
                                text = "XIAOZHI VOICE HUB",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Asisten suara HP tanpa ESP32 + kontrol laptop Linux",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusTag(
                            label = when {
                                state.isVoiceProcessing -> "Proses"
                                state.isVoiceListening -> "Dengar"
                                else -> "Siap"
                            },
                            kind = when {
                                state.isVoiceProcessing -> StampKind.WARNING
                                state.isVoiceListening -> StampKind.DANGER
                                else -> StampKind.SUCCESS
                            }
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusTag(
                            label = if (state.linuxConfig.isConfigured) "Linux Siap" else "Linux Belum",
                            kind = if (state.linuxConfig.isConfigured) StampKind.SUCCESS else StampKind.NEUTRAL
                        )
                        StatusTag(
                            label = if (state.aiConfig.geminiApiKey.isNotBlank()) "Gemini AI" else "Mode Lokal",
                            kind = if (state.aiConfig.geminiApiKey.isNotBlank()) StampKind.ACCENT else StampKind.NEUTRAL
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryActionButton(
                            text = if (state.isVoiceListening) "MENDENGARKAN..." else "TEKAN & BICARA",
                            onClick = onStartVoiceCapture,
                            enabled = !state.isVoiceProcessing,
                            modifier = Modifier.weight(1.35f)
                        )
                        SecondaryActionButton(
                            text = if (state.aiConfig.autoSpeakReplies) "TTS: ON" else "TTS: OFF",
                            onClick = onToggleAutoSpeak,
                            modifier = Modifier.weight(0.85f)
                        )
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "PERINTAH CEPAT (1 KETUK)",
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(
                        title = "PERCAKAPAN & AKSI",
                        trailing = "${state.voiceMessages.size} pesan"
                    )
                }
            }

            if (state.isVoiceProcessing) {
                item {
                    StateNoticeCard(
                        title = "Xiaozhi sedang memproses perintah",
                        description = "Menjalankan aksi perangkat, Google Sheets, Linux Agent, atau merangkai jawaban AI.",
                        isLoading = true
                    )
                }
            }

            if (state.voiceMessages.isEmpty()) {
                item {
                    StateNoticeCard(
                        title = "Belum ada percakapan",
                        description = "Tekan TEKAN & BICARA, pilih perintah cepat di atas, atau ketik perintah di bawah. Untuk kontrol laptop Linux & obrolan AI bebas, atur di menu CLOUD.",
                        actionLabel = "ATUR LINUX & AI KEY",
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

        // Bottom text command bar so voice hub is also testable without a mic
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
                    placeholder = { Text("Ketik perintah atau ngobrol...") },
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
            color = colors.textPrimary
        )
    }
}
