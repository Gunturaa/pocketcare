package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.BulkingPlanner
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.InstrumentBar
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun HomeScreen(
    state: PocketUiState,
    onQuickTalkXiaozhi: () -> Unit,
    onDisconnectXiaozhi: () -> Unit,
    onOpenMealScreen: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onToggleMusic: () -> Unit,
    onStopMusic: () -> Unit,
    onOpenTab: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    val tel = state.telemetry
    val totalBalance = state.walletAccounts.sumOf { it.balance }
    val activeWallets = state.walletAccounts.filter { it.balance > 0L }.take(3)
    val xzState = state.xiaozhiState
    val profile = state.bulkingProfile
    val targetCal = BulkingPlanner.computeTargetCalories(profile)
    val eatenCal = state.todayMeals.sumOf { it.calories }
    val eatenPro = state.todayMeals.sumOf { it.proteinG }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Compact In-App Update Banner (only visible when a newer release exists on GitHub)
        val update = state.availableUpdate
        if (update != null && update.isNewer) {
            item {
                PocketCard(
                    radius = 18.dp,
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
                                text = "Update v${update.latestVersion} tersedia",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (state.isDownloadingUpdate) {
                                    "Mengunduh pembaruan ${state.updateDownloadProgress}%..."
                                } else {
                                    "Ketuk untuk update langsung tanpa hapus data"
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

        // 1-Tap Compact Pita 3D Voice Pill right on Dashboard
        item {
            PocketCard(
                radius = 22.dp,
                padding = 14.dp,
                modifier = Modifier.clickable(onClick = onQuickTalkXiaozhi)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    XiaozhiMascot(
                        state = xzState,
                        emotion = state.xiaozhiEmotion,
                        size = 52.dp,
                        avatarStyle = state.pitaStyle,
                        avatarColor = state.pitaColor,
                        onClick = onQuickTalkXiaozhi
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (xzState) {
                                XiaozhiState.LISTENING -> "Pita mendengarkan..."
                                XiaozhiState.SPEAKING -> "Pita menjawab..."
                                XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> "Menyambung..."
                                XiaozhiState.AWAITING_ACTIVATION -> "Butuh kode 6 digit"
                                XiaozhiState.READY -> "Pita siap"
                                XiaozhiState.DISCONNECTED -> "Ngobrol dengan Pita"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        val sub = when (xzState) {
                            XiaozhiState.LISTENING -> "Ketuk lagi untuk kirim suara"
                            XiaozhiState.SPEAKING -> state.voiceMessages.lastOrNull()?.text ?: "Ketuk untuk bicara lagi"
                            XiaozhiState.AWAITING_ACTIVATION -> "Buka tab Obrolan untuk aktivasi"
                            else -> "Sekali ketuk langsung bicara"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (xzState != XiaozhiState.DISCONNECTED) {
                        StatusTag(
                            label = if (xzState == XiaozhiState.LISTENING) "Kirim" else "Putus",
                            kind = if (xzState == XiaozhiState.LISTENING) StampKind.DANGER else StampKind.NEUTRAL,
                            modifier = Modifier.clickable {
                                if (xzState == XiaozhiState.LISTENING) onQuickTalkXiaozhi() else onDisconnectXiaozhi()
                            }
                        )
                    } else {
                        StatusTag(label = "Bicara", kind = StampKind.ACCENT)
                    }
                }
            }
        }

        // Background Music Now-Playing Strip (visible only while Pita plays YouTube audio in background)
        val np = state.nowPlaying
        if (np.isPlaying || np.isPaused || np.isLoading) {
            item {
                PocketCard(radius = 18.dp, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (np.isLoading) "Memuat audio..." else np.title.ifBlank { "Musik YouTube" },
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    np.isLoading -> "Menyiapkan stream speaker HP"
                                    np.isPaused -> "Dijeda · Speaker HP"
                                    else -> "Sedang diputar · Speaker HP"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        if (!np.isLoading) {
                            StatusTag(
                                label = if (np.isPaused) "Lanjut" else "Pause",
                                kind = StampKind.ACCENT,
                                modifier = Modifier.clickable(onClick = onToggleMusic)
                            )
                        }
                        StatusTag(
                            label = "Stop",
                            kind = StampKind.DANGER,
                            modifier = Modifier.clickable(onClick = onStopMusic)
                        )
                    }
                }
            }
        }

        // Stark Inverted Total Balance Summary Card -> taps to Keuangan
        item {
            PocketCard(
                radius = 24.dp,
                padding = 20.dp,
                inverted = true,
                modifier = Modifier.clickable { onOpenTab(AppTab.FINANCE) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Saldo",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onInvertedSecondary
                    )
                    Text(
                        text = "Keuangan >",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onInvertedSecondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                MonoValueText(
                    text = ByteFormatter.formatRupiah(totalBalance),
                    fontSizeSp = 28,
                    color = colors.onInvertedPrimary
                )
                Spacer(Modifier.height(12.dp))
                if (activeWallets.isEmpty()) {
                    Text(
                        text = "Ketuk untuk atur saldo BCA, BRI, DANA, GoPay, dan lainnya.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onInvertedSecondary
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        for (acc in activeWallets) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acc.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onInvertedSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ByteFormatter.formatRupiah(acc.balance),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onInvertedPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bulking & Meal Tracker Card -> 1-tap opens full MealScreen
        item {
            PocketCard(
                radius = 22.dp,
                padding = 18.dp,
                modifier = Modifier.clickable(onClick = onOpenMealScreen)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Atur Makan · BB ${profile.currentWeightKg.toInt()} -> ${profile.targetWeightKg.toInt()} kg",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Buka >",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$eatenCal / $targetCal kkal",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Protein ${eatenPro}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.height(8.dp))
                InstrumentBar(
                    fraction = eatenCal.toFloat() / targetCal.coerceAtLeast(1).toFloat(),
                    barHeight = 8.dp
                )
            }
        }

        // Clean Device Memory & RAM Summary Card -> taps to Perangkat
        if (tel != null) {
            item {
                PocketCard(
                    radius = 22.dp,
                    padding = 18.dp,
                    modifier = Modifier.clickable { onOpenTab(AppTab.DEVICE) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Memori",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${ByteFormatter.formatBytes(tel.storageAvailBytes)} bebas",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.storageUsedFraction, barHeight = 8.dp)

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RAM",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${ByteFormatter.formatBytes(tel.ramAvailBytes)} bebas",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 8.dp)
                }
            }
        }

        // 2 Simple Shortcuts: Laptop + Obrolan
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PocketCard(
                    radius = 20.dp,
                    padding = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenTab(AppTab.LAPTOP) }
                ) {
                    Text(
                        text = "Laptop",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.linuxConfig.isConfigured) "Remote siap" else "Belum diatur",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                PocketCard(
                    radius = 20.dp,
                    padding = 16.dp,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenTab(AppTab.CHAT) }
                ) {
                    Text(
                        text = "Obrolan",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (state.voiceMessages.isEmpty()) "Riwayat kosong" else "${state.voiceMessages.size} pesan",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}
