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
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.AppLanguage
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
import com.gunturaa.pocketcare.ui.theme.LocalAppLang
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

private val CHAT_QUICK_PROMPTS_ID = listOf(
    "Putar lagu lofi",
    "Rekap hari ini",
    "Cek laptop",
    "Timer 10 menit"
)

private val CHAT_QUICK_PROMPTS_EN = listOf(
    "Play lofi music",
    "Daily summary",
    "Check laptop",
    "Set 10m timer"
)

@Composable
fun ChatScreen(
    state: PocketUiState,
    onQuickTalk: () -> Unit,
    onConnectXiaozhi: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onToggleAutoListen: () -> Unit,
    onOpenXiaozhiConsole: () -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPinWidget: () -> Unit
) {
    val colors = LocalPocketColors.current
    val lang = LocalAppLang.current
    var draftText by remember { mutableStateOf("") }
    val xzState = state.xiaozhiState
    val quickPrompts = if (lang == AppLanguage.EN) CHAT_QUICK_PROMPTS_EN else CHAT_QUICK_PROMPTS_ID

    Column(modifier = Modifier.fillMaxSize()) {
        // Compact Pita Status Bar at top of History screen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            XiaozhiMascot(
                state = xzState,
                emotion = state.xiaozhiEmotion,
                size = 48.dp,
                avatarStyle = state.pitaStyle,
                avatarColor = state.pitaColor,
                onClick = onQuickTalk
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Obrolan Pita", "Pita Chat"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = when (xzState) {
                        XiaozhiState.LISTENING -> tr("Mendengarkan... ketuk Pita untuk kirim", "Listening... tap Pita to send")
                        XiaozhiState.SPEAKING -> tr("Pita sedang menjawab...", "Pita is replying...")
                        XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> tr("Menyambung...", "Connecting...")
                        XiaozhiState.READY -> tr("Pita siap bicara", "Pita is ready to talk")
                        else -> tr("Ketuk Pita untuk mulai bicara", "Tap Pita to start talking")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            StatusTag(
                label = if (state.autoListenEnabled) "Auto ON" else "Manual",
                kind = if (state.autoListenEnabled) StampKind.SUCCESS else StampKind.NEUTRAL,
                modifier = Modifier.clickable(onClick = onToggleAutoListen)
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.xiaozhiActivationCode != null) {
                item {
                    PocketCard(radius = 22.dp, padding = 18.dp, inverted = true) {
                        Text(
                            text = tr("Kode aktivasi xiaozhi.me", "xiaozhi.me activation code"),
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
                                text = tr("Sambung", "Connect"),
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
                        title = tr("Koneksi Pita", "Pita Connection"),
                        description = state.xiaozhiError,
                        isError = true,
                        actionLabel = tr("Sambung Lagi", "Reconnect"),
                        onAction = onConnectXiaozhi
                    )
                }
            }

            // Quick prompts
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (prompt in quickPrompts) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.border, RoundedCornerShape(21.dp))
                                .clickable(enabled = !state.isVoiceProcessing) { onSubmitPrompt(prompt) }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(prompt, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                        }
                    }
                }
            }

            if (state.isVoiceProcessing) {
                item {
                    StateNoticeCard(
                        title = tr("Memproses perintah", "Processing request"),
                        description = tr("Mohon tunggu sebentar.", "Please wait a moment."),
                        isLoading = true
                    )
                }
            }

            if (state.voiceMessages.isEmpty()) {
                item {
                    StateNoticeCard(
                        title = tr("Belum ada riwayat obrolan", "No chat history yet"),
                        description = tr(
                            "Ketuk ikon Pita di Beranda atau di atas untuk mulai ngobrol, lalu semua percakapan akan tersimpan rapi di sini.",
                            "Tap Pita on Home or above to start talking. All conversations will be saved here."
                        ),
                        actionLabel = tr("Pasang Widget Pita", "Pin Pita Widget"),
                        onAction = onPinWidget
                    )
                }
            } else {
                items(state.voiceMessages, key = { it.id }) { msg ->
                    ChatBubble(msg = msg)
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecondaryActionButton(
                            text = tr("Hapus Riwayat", "Clear History"),
                            onClick = onClearHistory,
                            modifier = Modifier.weight(1f)
                        )
                        if (xzState != XiaozhiState.DISCONNECTED) {
                            SecondaryActionButton(
                                text = tr("Putuskan", "Disconnect"),
                                onClick = onDisconnectXiaozhi,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Bottom text + quick mic bar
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
                    placeholder = { Text(tr("Tulis pesan ke Pita...", "Message Pita...")) },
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
                if (draftText.isBlank()) {
                    PrimaryActionButton(
                        text = if (xzState == XiaozhiState.LISTENING) tr("Kirim", "Send") else tr("Bicara", "Talk"),
                        onClick = onQuickTalk
                    )
                } else {
                    PrimaryActionButton(
                        text = tr("Kirim", "Send"),
                        enabled = !state.isVoiceProcessing,
                        onClick = {
                            onSubmitPrompt(draftText)
                            draftText = ""
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: VoiceMessage) {
    val colors = LocalPocketColors.current
    PocketCard(
        radius = 20.dp,
        padding = 16.dp,
        inverted = !msg.isUser
    ) {
        Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (msg.isUser) FontWeight.Medium else FontWeight.Normal,
            color = if (msg.isUser) colors.textPrimary else colors.onInvertedPrimary
        )
    }
}
