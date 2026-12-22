package com.gunturaa.pocketcare.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.VoiceMessage
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalAppLang
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

private val CHAT_QUICK_PROMPTS_ID = listOf(
    "Cek RAM",
    "Catat pengeluaran",
    "Kunci laptop",
    "Putar lagu lofi"
)

private val CHAT_QUICK_PROMPTS_EN = listOf(
    "Check RAM",
    "Log expense",
    "Lock laptop",
    "Play lofi music"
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
    onPinWidget: () -> Unit,
    onOpenCleanup: () -> Unit
) {
    val colors = LocalPocketColors.current
    val lang = LocalAppLang.current
    var draftText by remember { mutableStateOf("") }
    var showKeyboardInput by remember { mutableStateOf(false) }
    var showHistoryMode by remember { mutableStateOf(false) }
    var dismissedSuggestion by remember { mutableStateOf(false) }

    val xzState = state.xiaozhiState
    val quickPrompts = if (lang == AppLanguage.EN) CHAT_QUICK_PROMPTS_EN else CHAT_QUICK_PROMPTS_ID
    val latestReply = state.voiceMessages.lastOrNull { !it.isUser }?.text
    val freeStorageStr = state.telemetry?.let { ByteFormatter.formatBytes(it.storageAvailBytes) } ?: "..."

    val infinite = rememberInfiniteTransition(label = "pita_stage_rings")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pita_ring_pulse"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        if (showHistoryMode) {
            // Clean History Drawer View (preserves 100% of chat transcript + Auto-Listen + Pin Widget + Disconnect)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    EditorialEyebrow(text = tr("RIWAYAT OBROLAN", "CHAT HISTORY"), withLeadingDash = true)
                    Text(
                        text = tr("Percakapan Pita", "Pita Conversations"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusTag(
                        label = if (state.autoListenEnabled) "Auto ON" else "Manual",
                        kind = if (state.autoListenEnabled) StampKind.SUCCESS else StampKind.NEUTRAL,
                        modifier = Modifier.clickable(onClick = onToggleAutoListen)
                    )
                    SecondaryActionButton(
                        text = tr("Kembali", "Back"),
                        onClick = { showHistoryMode = false }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.voiceMessages.isEmpty()) {
                    item {
                        StateNoticeCard(
                            title = tr("Belum ada riwayat obrolan", "No chat history yet"),
                            description = tr("Ketuk tombol mikrofon untuk mulai berbicara dengan Pita.", "Tap the microphone button to start talking with Pita."),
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
                            } else {
                                SecondaryActionButton(
                                    text = tr("Pasang Widget", "Pin Widget"),
                                    onClick = onPinWidget,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Signature Voice-First Editorial Sanctuary ("Halo, aku Pita." exact match to mockup #3!)
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        EditorialEyebrow(text = tr("ASISTEN SUARA", "VOICE ASSISTANT"), withLeadingDash = true)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr("Halo,\naku Pita.", "Hello,\nI'm Pita."),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr(
                                "Asisten pribadimu untuk perangkat yang lebih ringan.",
                                "Your personal assistant for a lighter, smarter phone."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                // Concentric Ripple Stage + Glossy 3D Obsidian Droplet Pita
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val ringColor = colors.textSecondary
                        val isActive = xzState == XiaozhiState.LISTENING || xzState == XiaozhiState.SPEAKING
                        Canvas(modifier = Modifier.size(220.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val radii = listOf(0.28f, 0.37f, 0.46f)
                            radii.forEachIndexed { idx, frac ->
                                val extra = if (isActive) pulse * 10f * (idx + 1) * 0.4f else 0f
                                val r = size.width * frac + extra
                                val topLeft = Offset(cx - r, cy - r)
                                val sz = Size(r * 2, r * 2)
                                val alpha = (0.20f - idx * 0.045f).coerceAtLeast(0.06f)
                                drawArc(
                                    color = ringColor.copy(alpha = alpha),
                                    startAngle = -55f + idx * 14f,
                                    sweepAngle = 210f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = sz,
                                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor.copy(alpha = alpha * 0.7f),
                                    startAngle = 175f + idx * 10f,
                                    sweepAngle = 95f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = sz,
                                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                                )
                            }
                        }

                        XiaozhiMascot(
                            state = xzState,
                            emotion = state.xiaozhiEmotion,
                            size = 128.dp,
                            avatarStyle = state.pitaStyle,
                            avatarColor = state.pitaColor,
                            onClick = onQuickTalk
                        )
                    }
                }

                // Activation Code Card (if xiaozhi.me pairing required)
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
                                fontSizeSp = 30,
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
                } else if (state.xiaozhiError != null) {
                    item {
                        StateNoticeCard(
                            title = tr("Koneksi Pita", "Pita Connection"),
                            description = state.xiaozhiError,
                            isError = true,
                            actionLabel = tr("Sambung Lagi", "Reconnect"),
                            onAction = onConnectXiaozhi
                        )
                    }
                } else if (latestReply != null) {
                    // Live Pita Speech Bubble Card
                    item {
                        PocketCard(radius = 22.dp, padding = 18.dp) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("P", color = colors.onAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(
                                    text = latestReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else if (!dismissedSuggestion) {
                    // Smart Proactive Suggestion Bubble (exact match to mockup #3!)
                    item {
                        PocketCard(radius = 22.dp, padding = 18.dp) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", color = colors.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = tr(
                                        "Penyimpananmu tinggal $freeStorageStr. Mau kubantu bersihkan file besar?",
                                        "You have $freeStorageStr free space left. Want me to help clean large files?"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PrimaryActionButton(
                                    text = tr("Ya, bersihkan ->", "Yes, clean ->"),
                                    onClick = onOpenCleanup,
                                    modifier = Modifier.weight(1.1f)
                                )
                                SecondaryActionButton(
                                    text = tr("Nanti saja", "Later"),
                                    onClick = { dismissedSuggestion = true },
                                    modifier = Modifier.weight(0.9f)
                                )
                            }
                        }
                    }
                }

                if (state.isVoiceProcessing) {
                    item {
                        StateNoticeCard(
                            title = tr("Memproses perintah", "Processing request"),
                            description = tr("Pita sedang menyiapkan jawaban...", "Pita is preparing a response..."),
                            isLoading = true
                        )
                    }
                }

                // Quick Command Pills (exact match to mockup #3)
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
                                    .heightIn(min = 38.dp)
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, RoundedCornerShape(19.dp))
                                    .clickable(enabled = !state.isVoiceProcessing) { onSubmitPrompt(prompt) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(prompt, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Optional Keyboard Text Input Drawer (toggled via Left Keyboard Button)
        if (showKeyboardInput) {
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
                        placeholder = { Text(tr("Tulis perintah ke Pita...", "Type a command to Pita...")) },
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
                        text = tr("Kirim", "Send"),
                        enabled = draftText.isNotBlank() && !state.isVoiceProcessing,
                        onClick = {
                            onSubmitPrompt(draftText)
                            draftText = ""
                        }
                    )
                }
            }
        }

        // Signature Bottom 3-Button Voice Control Dock (Keyboard · Big Mic · History exact match to mockup #3!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Keyboard Toggle Circle
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (showKeyboardInput) colors.accent else colors.surface)
                        .border(1.dp, if (showKeyboardInput) colors.accent else colors.border, CircleShape)
                        .clickable { showKeyboardInput = !showKeyboardInput },
                    contentAlignment = Alignment.Center
                ) {
                    KeyboardGlyph(color = if (showKeyboardInput) colors.onAccent else colors.textPrimary)
                }

                // Center: Giant 74dp Obsidian Microphone Circle
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(if (xzState == XiaozhiState.LISTENING) colors.danger else colors.accent)
                        .clickable(onClick = onQuickTalk),
                    contentAlignment = Alignment.Center
                ) {
                    TabGlyph(
                        tab = AppTab.CHAT,
                        color = if (xzState == XiaozhiState.LISTENING) Color.White else colors.onAccent,
                        modifier = Modifier.size(30.dp)
                    )
                }

                // Right: History Toggle Circle
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(if (showHistoryMode) colors.accent else colors.surface)
                        .border(1.dp, if (showHistoryMode) colors.accent else colors.border, CircleShape)
                        .clickable { showHistoryMode = !showHistoryMode },
                    contentAlignment = Alignment.Center
                ) {
                    HistoryClockGlyph(color = if (showHistoryMode) colors.onAccent else colors.textPrimary)
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = when (xzState) {
                    XiaozhiState.LISTENING -> tr("Mendengarkan... ketuk lagi untuk kirim", "Listening... tap again to send")
                    XiaozhiState.SPEAKING -> tr("Pita sedang menjawab...", "Pita is speaking...")
                    XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> tr("Menyambung ke Pita...", "Connecting to Pita...")
                    else -> tr("Ketuk untuk bicara", "Tap to talk")
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Spacer(Modifier.height(6.dp))
            // Subtle centered mini voice waveform bars (exact match to mockup #3)
            VoiceWaveMiniBars(
                color = colors.textPrimary.copy(alpha = if (xzState == XiaozhiState.LISTENING || xzState == XiaozhiState.SPEAKING) 0.85f else 0.35f)
            )
        }
    }
}

@Composable
private fun KeyboardGlyph(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color,
            topLeft = Offset(w * 0.10f, h * 0.22f),
            size = Size(w * 0.80f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = stroke
        )
        for (x in listOf(0.26f, 0.42f, 0.58f, 0.74f)) {
            drawCircle(color, radius = w * 0.04f, center = Offset(w * x, h * 0.42f))
        }
        drawLine(color, Offset(w * 0.30f, h * 0.62f), Offset(w * 0.70f, h * 0.62f), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
    }
}

@Composable
private fun HistoryClockGlyph(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(
            color = color,
            startAngle = -140f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = Size(w * 0.72f, h * 0.72f),
            style = stroke
        )
        drawLine(color, Offset(w * 0.50f, h * 0.30f), Offset(w * 0.50f, h * 0.52f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.50f, h * 0.52f), Offset(w * 0.66f, h * 0.60f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
private fun VoiceWaveMiniBars(color: Color) {
    Canvas(modifier = Modifier.size(width = 72.dp, height = 12.dp)) {
        val heights = listOf(0.22f, 0.38f, 0.62f, 0.34f, 0.92f, 0.55f, 0.78f, 0.35f, 0.50f, 0.24f)
        val step = size.width / heights.size
        heights.forEachIndexed { i, hf ->
            val bh = size.height * hf
            val x = i * step + step / 2f
            drawLine(
                color = color,
                start = Offset(x, (size.height - bh) / 2f),
                end = Offset(x, (size.height + bh) / 2f),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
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
