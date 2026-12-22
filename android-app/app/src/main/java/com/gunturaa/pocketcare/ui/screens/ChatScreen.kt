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
import androidx.compose.foundation.layout.width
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
import com.gunturaa.pocketcare.ui.components.ChipGlyph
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
    "Briefing pagi",
    "Cuaca Jogja",
    "Putar lagu lofi",
    "Nyalakan senter",
    "Bersihkan storage",
    "Kunci laptop"
)

private val CHAT_QUICK_PROMPTS_EN = listOf(
    "Morning briefing",
    "Weather Jogja",
    "Play lofi music",
    "Turn on flashlight",
    "Clean storage",
    "Lock laptop"
)

@Composable
fun ChatScreen(
    state: PocketUiState,
    onQuickTalk: () -> Unit,
    onConnectXiaozhi: () -> Unit,
    onRefreshConnection: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onToggleAutoListen: () -> Unit,
    onOpenXiaozhiConsole: () -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onClearHistory: () -> Unit,
    onPinWidget: () -> Unit,
    onOpenCleanup: () -> Unit,
    onHibernateTopApp: (String, String) -> Unit
) {
    val colors = LocalPocketColors.current
    val lang = LocalAppLang.current
    var draftText by remember { mutableStateOf("") }
    var showChatMode by remember { mutableStateOf(false) }
    var dismissedSuggestion by remember { mutableStateOf(false) }
    var dismissedRamCard by remember { mutableStateOf(false) }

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
        if (showChatMode) {
            // === SCREEN 09: Rich Actionable Chat Mode (exact match to 09-chat-pita.webp!) ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    XiaozhiMascot(
                        state = xzState,
                        emotion = state.xiaozhiEmotion,
                        size = 38.dp,
                        avatarStyle = state.pitaStyle,
                        avatarColor = state.pitaColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Pita", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(colors.success))
                        Text(
                            text = when (xzState) {
                                XiaozhiState.LISTENING -> tr("Mendengarkan...", "Listening...")
                                XiaozhiState.SPEAKING -> tr("Menjawab...", "Speaking...")
                                else -> tr("Online, siap membantu", "Online, ready to help")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
                StatusTag(
                    label = if (state.autoListenEnabled) "Auto" else "Manual",
                    kind = if (state.autoListenEnabled) StampKind.SUCCESS else StampKind.NEUTRAL,
                    modifier = Modifier.clickable(onClick = onToggleAutoListen)
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onRefreshConnection),
                    contentAlignment = Alignment.Center
                ) {
                    Text("↻", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable { showChatMode = false },
                    contentAlignment = Alignment.Center
                ) {
                    TabGlyph(tab = AppTab.CHAT, color = colors.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
            HorizontalDivider(color = colors.border)

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Actionable Inline RAM Card right inside Chat (exact signature UX of 09-chat-pita.webp!)
                val tel = state.telemetry
                val topApps = state.recentApps.take(2)
                if (!dismissedRamCard && tel != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
                                .padding(16.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ChipGlyph(color = colors.textPrimary, modifier = Modifier.size(16.dp))
                                        Text("RAM", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    }
                                    Text(
                                        text = "${ByteFormatter.formatBytes(tel.ramUsedBytes)} / ${ByteFormatter.formatBytes(tel.ramTotalBytes)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(colors.border)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(tel.ramUsedFraction.coerceIn(0.08f, 1f))
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(colors.accent)
                                    )
                                }
                                if (topApps.isNotEmpty()) {
                                    Text(
                                        text = topApps.joinToString(" · ") { "${it.appName} (${it.foregroundMinutes24h}m)" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PrimaryActionButton(
                                        text = tr("Tidurkan", "Hibernate"),
                                        onClick = {
                                            val target = topApps.firstOrNull()
                                            if (target != null) onHibernateTopApp(target.packageName, target.appName)
                                            else onOpenCleanup()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    SecondaryActionButton(
                                        text = tr("Jangan dulu", "Not now"),
                                        onClick = { dismissedRamCard = true },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (state.voiceMessages.isEmpty()) {
                    item {
                        StateNoticeCard(
                            title = tr("Mulai ngobrol dengan Pita", "Start chatting with Pita"),
                            description = tr("Tulis pesan di bawah atau ketuk mikrofon untuk bicara langsung.", "Type a message below or tap the mic to talk."),
                            actionLabel = tr("Pasang Widget Pita", "Pin Pita Widget"),
                            onAction = onPinWidget
                        )
                    }
                } else {
                    items(state.voiceMessages, key = { it.id }) { msg ->
                        EditorialChatBubble(msg = msg, state = state)
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(text = tr("Hapus Riwayat", "Clear"), onClick = onClearHistory, modifier = Modifier.weight(1f))
                            if (xzState != XiaozhiState.DISCONNECTED) {
                                SecondaryActionButton(text = tr("Putuskan", "Disconnect"), onClick = onDisconnectXiaozhi, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Bottom quick chips + "Tulis pesan ke Pita" capsule bar (exact match to 09-chat-pita.webp!)
            Column(modifier = Modifier.fillMaxWidth().background(colors.bg)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (prompt in quickPrompts) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                                .clickable(enabled = !state.isVoiceProcessing) { onSubmitPrompt(prompt) }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(prompt, fontSize = 12.sp, color = colors.textPrimary)
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it },
                        placeholder = { Text(tr("Tulis pesan ke Pita", "Message Pita")) },
                        singleLine = true,
                        shape = RoundedCornerShape(26.dp),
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
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .clickable(enabled = !state.isVoiceProcessing) {
                                if (draftText.isNotBlank()) {
                                    onSubmitPrompt(draftText)
                                    draftText = ""
                                } else {
                                    onQuickTalk()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (draftText.isNotBlank()) {
                            Text("^", color = colors.onAccent, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        } else {
                            TabGlyph(tab = AppTab.CHAT, color = colors.onAccent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        } else {
            // === SCREEN 04: Voice-First Editorial Sanctuary ("Halo, aku Pita." exact match to 04-asisten-pita.webp!) ===
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            EditorialEyebrow(text = tr("ASISTEN SUARA", "VOICE ASSISTANT"), withLeadingDash = true)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(colors.surface)
                                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                                    .clickable(onClick = onRefreshConnection)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = tr("↻ Refresh Koneksi", "↻ Reconnect"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textPrimary
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr("Halo,\naku Pita.", "Hello,\nI'm Pita."),
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = tr("Asisten pribadimu untuk perangkat yang lebih ringan.", "Your personal assistant for a lighter phone."),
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
                            listOf(0.28f, 0.37f, 0.46f).forEachIndexed { idx, frac ->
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

                if (state.xiaozhiActivationCode != null) {
                    item {
                        PocketCard(radius = 22.dp, padding = 18.dp, inverted = true) {
                            Text(tr("Kode aktivasi xiaozhi.me", "xiaozhi.me activation code"), style = MaterialTheme.typography.titleSmall, color = colors.onInvertedSecondary)
                            Spacer(Modifier.height(6.dp))
                            MonoValueText(text = state.xiaozhiActivationCode, fontSizeSp = 30, color = colors.onInvertedPrimary)
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SecondaryActionButton(text = "xiaozhi.me", onInverted = true, onClick = onOpenXiaozhiConsole, modifier = Modifier.weight(1f))
                                PrimaryActionButton(text = tr("Sambung", "Connect"), onInverted = true, onClick = onConnectXiaozhi, modifier = Modifier.weight(1f))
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
                    item {
                        PocketCard(
                            radius = 22.dp,
                            padding = 18.dp,
                            modifier = Modifier.clickable { showChatMode = true }
                        ) {
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier.size(26.dp).clip(CircleShape).background(colors.accent), contentAlignment = Alignment.Center) {
                                    Text("P", color = colors.onAccent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                }
                                Text(text = latestReply, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else if (!dismissedSuggestion) {
                    item {
                        PocketCard(radius = 22.dp, padding = 18.dp) {
                            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(modifier = Modifier.size(26.dp).clip(CircleShape).background(colors.accent), contentAlignment = Alignment.Center) {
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
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                PrimaryActionButton(text = tr("Ya, bersihkan ->", "Yes, clean ->"), onClick = onOpenCleanup, modifier = Modifier.weight(1.1f))
                                SecondaryActionButton(text = tr("Nanti saja", "Later"), onClick = { dismissedSuggestion = true }, modifier = Modifier.weight(0.9f))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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

            // Bottom 3-Button Voice Control Dock (Keyboard/Chat · Big Mic · History)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.border, CircleShape)
                            .clickable { showChatMode = true },
                        contentAlignment = Alignment.Center
                    ) {
                        KeyboardGlyph(color = colors.textPrimary)
                    }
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
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(1.dp, colors.border, CircleShape)
                            .clickable { showChatMode = true },
                        contentAlignment = Alignment.Center
                    ) {
                        HistoryClockGlyph(color = colors.textPrimary)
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
                VoiceWaveMiniBars(
                    color = colors.textPrimary.copy(alpha = if (xzState == XiaozhiState.LISTENING || xzState == XiaozhiState.SPEAKING) 0.85f else 0.35f)
                )
            }
        }
    }
}

@Composable
private fun EditorialChatBubble(msg: VoiceMessage, state: PocketUiState) {
    val colors = LocalPocketColors.current
    if (msg.isUser) {
        // Right-aligned solid obsidian user pill (exact match to 09-chat-pita.webp!)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp, 22.dp, 6.dp, 22.dp))
                    .background(colors.accent)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = colors.onAccent)
            }
        }
    } else {
        // Left-aligned mini Pita avatar + warm hairline bubble (exact match to 09-chat-pita.webp!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                XiaozhiMascot(
                    state = state.xiaozhiState,
                    size = 24.dp,
                    avatarStyle = state.pitaStyle,
                    avatarColor = state.pitaColor
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(6.dp, 22.dp, 22.dp, 22.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                    if (msg.text.contains("berhasil", ignoreCase = true) || msg.text.contains("beres", ignoreCase = true) || msg.text.contains("selesai", ignoreCase = true)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.successBg)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(tr("✓ Selesai", "✓ Done"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.success)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardGlyph(color: Color) {
    Canvas(modifier = Modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(color = color, topLeft = Offset(w * 0.10f, h * 0.22f), size = Size(w * 0.80f, h * 0.56f), cornerRadius = CornerRadius(w * 0.14f, w * 0.14f), style = stroke)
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
        drawArc(color = color, startAngle = -140f, sweepAngle = 300f, useCenter = false, topLeft = Offset(w * 0.14f, h * 0.14f), size = Size(w * 0.72f, h * 0.72f), style = stroke)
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
            drawLine(color = color, start = Offset(x, (size.height - bh) / 2f), end = Offset(x, (size.height + bh) / 2f), strokeWidth = 3f, cap = StrokeCap.Round)
        }
    }
}
