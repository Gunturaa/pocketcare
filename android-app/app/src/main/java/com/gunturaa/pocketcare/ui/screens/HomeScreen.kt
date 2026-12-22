package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EyeToggleIcon
import com.gunturaa.pocketcare.ui.components.InstrumentBar
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun HomeScreen(
    state: PocketUiState,
    onQuickTalkXiaozhi: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onToggleHideBalance: () -> Unit,
    onOpenMealScreen: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onOpenTab: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    val tel = state.telemetry
    val totalBalance = state.walletAccounts.sumOf { it.balance }
    val xzState = state.xiaozhiState
    val profile = state.bulkingProfile
    val targetCal = BulkingPlanner.computeTargetCalories(profile)
    val eatenCal = state.todayMeals.sumOf { it.calories }
    val eatenPro = state.todayMeals.sumOf { it.proteinG }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Optional In-App Update Banner
        val update = state.availableUpdate
        if (update != null && update.isNewer) {
            item {
                PocketCard(
                    radius = 20.dp,
                    padding = 14.dp,
                    modifier = Modifier.clickable(enabled = !state.isDownloadingUpdate, onClick = onDownloadUpdate)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Update v${update.latestVersion} tersedia", "Update v${update.latestVersion} available"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (state.isDownloadingUpdate) {
                                    tr("Mengunduh ${state.updateDownloadProgress}%...", "Downloading ${state.updateDownloadProgress}%...")
                                } else {
                                    tr("Ketuk untuk update tanpa hapus data", "Tap to update without losing data")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusTag(
                            label = if (state.isDownloadingUpdate) "${state.updateDownloadProgress}%" else "Update",
                            kind = StampKind.ACCENT
                        )
                    }
                }
            }
        }

        // Personal Greeting Header (inspired by reference "Hi John! / How can I assist you?")
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tr("Hai, ${state.userName}!", "Hi, ${state.userName}!"),
                    style = MaterialTheme.typography.displaySmall,
                    fontStyle = FontStyle.Italic,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = tr("Ada yang bisa Pita bantu hari ini?", "How can Pita assist you today?"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        // Premium Gradient Hero Card with 3D Pita Companion on the right + 1-Tap Talk CTA on the left
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(colors.heroStart, colors.heroEnd)
                        )
                    )
                    .clickable(onClick = onQuickTalkXiaozhi)
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (xzState) {
                                XiaozhiState.LISTENING -> tr("Pita mendengarkan...", "Pita is listening...")
                                XiaozhiState.SPEAKING -> tr("Pita menjawab...", "Pita is speaking...")
                                XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> tr("Menyambung...", "Connecting...")
                                XiaozhiState.AWAITING_ACTIVATION -> tr("Aktivasi 6 digit", "6-digit pairing")
                                XiaozhiState.READY -> tr("Pita siap bicara", "Pita is ready")
                                XiaozhiState.DISCONNECTED -> tr("Asisten 3D Pita", "Pita 3D Companion")
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (xzState) {
                                XiaozhiState.LISTENING -> tr("Ketuk lagi untuk kirim suara", "Tap again to send voice")
                                XiaozhiState.SPEAKING -> state.voiceMessages.lastOrNull()?.text ?: tr("Ketuk untuk bicara lagi", "Tap to speak again")
                                else -> tr("Putar musik, catat jajan, atau kontrol laptop.", "Play music, log expenses, or control laptop.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEDE9FE),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(Color.White)
                                    .clickable(onClick = onQuickTalkXiaozhi)
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = when (xzState) {
                                        XiaozhiState.LISTENING -> tr("Kirim Suara", "Send Voice")
                                        XiaozhiState.SPEAKING -> tr("Bicara Lagi", "Talk Again")
                                        else -> tr("Mulai Bicara", "Talk Now")
                                    },
                                    color = Color(0xFF1A1230),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                            if (xzState != XiaozhiState.DISCONNECTED) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White.copy(alpha = 0.18f))
                                        .clickable(onClick = onDisconnectXiaozhi)
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = tr("Putus", "End"),
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    XiaozhiMascot(
                        state = xzState,
                        emotion = state.xiaozhiEmotion,
                        size = 98.dp,
                        avatarStyle = state.pitaStyle,
                        avatarColor = state.pitaColor,
                        onClick = onQuickTalkXiaozhi
                    )
                }
            }
        }

        // Reference-style Quick Action Strip: 1 big white/contrast pill + 3 circular quick buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(if (colors.isDark) Color.White else colors.accent)
                        .clickable { onOpenTab(AppTab.CHAT) }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("Buka Obrolan Pita", "Start New Chat"),
                        color = if (colors.isDark) Color(0xFF120C24) else colors.onAccent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                QuickCircleButton(
                    tab = AppTab.FINANCE,
                    onClick = { onOpenTab(AppTab.FINANCE) }
                )
                QuickCircleButton(
                    tab = AppTab.LAPTOP,
                    onClick = { onOpenTab(AppTab.LAPTOP) }
                )
                QuickCircleButton(
                    tab = AppTab.DEVICE,
                    onClick = { onOpenTab(AppTab.DEVICE) }
                )
            }
        }

        // 2x2 Premium Feature Grid (Balance w/ Eye Toggle, Bulking Meal, Laptop, Device 3/32)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: Total Saldo + Eye Sensor Toggle
                    PocketCard(
                        radius = 22.dp,
                        padding = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTab(AppTab.FINANCE) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Total Saldo", "Balance"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textSecondary
                            )
                            EyeToggleIcon(
                                hidden = state.hideBalance,
                                color = colors.textSecondary,
                                onClick = onToggleHideBalance
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.hideBalance) "Rp ••••••" else ByteFormatter.formatRupiah(totalBalance),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "BCA · BRI · DANA · GoPay",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Card 2: Bulking & Meal Tracker
                    PocketCard(
                        radius = 22.dp,
                        padding = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onOpenMealScreen)
                    ) {
                        Text(
                            text = tr("Atur Makan", "Bulking Plan"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "$eatenCal / $targetCal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        InstrumentBar(
                            fraction = eatenCal.toFloat() / targetCal.coerceAtLeast(1).toFloat(),
                            barHeight = 6.dp
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${profile.currentWeightKg.toInt()} -> ${profile.targetWeightKg.toInt()} kg · ${eatenPro}g P",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 3: Laptop Linux Remote
                    PocketCard(
                        radius = 22.dp,
                        padding = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTab(AppTab.LAPTOP) }
                    ) {
                        Text(
                            text = tr("Laptop Linux", "Linux Laptop"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (state.linuxConfig.isConfigured) tr("Terhubung", "Connected") else tr("Belum diatur", "Not set"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tr("Musik, slide, screenshot", "Music, slides, capture"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Card 4: Device 3/32 RAM & Storage
                    PocketCard(
                        radius = 22.dp,
                        padding = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTab(AppTab.DEVICE) }
                    ) {
                        Text(
                            text = tr("Perangkat", "Device"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (tel != null) "${ByteFormatter.formatBytes(tel.storageAvailBytes)} ${tr("bebas", "free")}" else "...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (tel != null) "RAM ${ByteFormatter.formatBytes(tel.ramAvailBytes)}" else tr("Memindai...", "Scanning..."),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickCircleButton(
    tab: AppTab,
    onClick: () -> Unit
) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(colors.surfaceVariant)
            .border(1.dp, colors.border, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        TabGlyph(tab = tab, color = colors.textPrimary, modifier = Modifier.size(22.dp))
    }
}
