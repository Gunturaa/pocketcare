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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.InstrumentBar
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

@Composable
fun HomeScreen(
    state: PocketUiState,
    onStartScan: () -> Unit,
    onOpenTab: (AppTab) -> Unit,
    onSyncNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshTelemetry: () -> Unit
) {
    val colors = LocalPocketColors.current
    val tel = state.telemetry

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Mascot Greeting + Bold Display Headline (inspired by Hilo reference)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    XiaozhiMascot(
                        state = state.xiaozhiState,
                        emotion = state.xiaozhiEmotion,
                        size = 76.dp,
                        onClick = { onOpenTab(AppTab.VOICE) }
                    )
                    PocketCard(
                        radius = 18.dp,
                        padding = 14.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenTab(AppTab.VOICE) }
                    ) {
                        val bubbleText = when (state.xiaozhiState) {
                            XiaozhiState.READY -> "Hai! Aku Xiaozhi. Ketuk untuk ngobrol atau kontrol laptop."
                            XiaozhiState.LISTENING -> "Sedang mendengarkan suaramu..."
                            XiaozhiState.SPEAKING -> "Xiaozhi sedang menjawab..."
                            XiaozhiState.AWAITING_ACTIVATION -> "Kode 6 digit siap di tab Suara."
                            else -> "Halo! Ketuk aku untuk menyambung ke Xiaozhi AI."
                        }
                        Text(
                            text = bubbleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                val headline = when {
                    tel == null -> "Membaca kondisi\nperangkatmu."
                    tel.isLowMemory -> "RAM mulai padat,\nwaktunya lega."
                    else -> "Tersisa ${ByteFormatter.formatBytes(tel.storageAvailBytes)}\nruang bebas."
                }
                Text(
                    text = headline,
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                if (tel != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Baterai ${tel.batteryPercent}% | ${if (tel.isWifiConnected) "Wi-Fi aktif" else "Seluler / Offline"} | RAM bebas ${ByteFormatter.formatBytes(tel.ramAvailBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Stark Inverted Monochrome Hero Telemetry Card (like the black contrast card in reference)
        item {
            if (tel == null) {
                StateNoticeCard(
                    title = "Membaca telemetri perangkat",
                    description = "Mengambil kapasitas RAM bebas dan memori internal.",
                    isLoading = true
                )
            } else {
                PocketCard(radius = 24.dp, padding = 20.dp, inverted = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kesehatan 3/32.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onInvertedPrimary
                        )
                        StatusTag(
                            label = if (tel.isLowMemory) "RAM Padat" else "Stabil",
                            kind = if (tel.isLowMemory) StampKind.DANGER else StampKind.SUCCESS
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Penyimpanan",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onInvertedSecondary
                        )
                        MonoValueText(
                            text = "${ByteFormatter.formatBytes(tel.storageUsedBytes)} / ${ByteFormatter.formatBytes(tel.storageTotalBytes)}",
                            fontSizeSp = 13,
                            color = colors.onInvertedPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.storageUsedFraction, barHeight = 9.dp, onInverted = true)

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Memori RAM",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onInvertedSecondary
                        )
                        MonoValueText(
                            text = "${ByteFormatter.formatBytes(tel.ramAvailBytes)} bebas",
                            fontSizeSp = 13,
                            color = colors.onInvertedPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 9.dp, onInverted = true)

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryActionButton(
                            text = "Pindai Memori",
                            onInverted = true,
                            onClick = {
                                onOpenTab(AppTab.STORAGE)
                                onStartScan()
                            },
                            modifier = Modifier.weight(1.25f)
                        )
                        SecondaryActionButton(
                            text = "Muat Ulang",
                            onInverted = true,
                            onClick = onRefreshTelemetry,
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                }
            }
        }

        // Cloud & Linux Sync Strip
        item {
            PocketCard(radius = 20.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cloud & Laptop Linux",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.cloudConfig.isConfigured) {
                                "Antrean Sheets: ${state.pendingSyncCount} | Dihemat: ${ByteFormatter.formatBytes(state.freedBytesTotal)}"
                            } else {
                                "Hubungkan Apps Script & Linux Agent di Pengaturan."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusTag(
                        label = if (state.linuxConfig.isConfigured) "Linux Siap" else "Cloud",
                        kind = if (state.linuxConfig.isConfigured || state.cloudConfig.isConfigured) StampKind.SUCCESS else StampKind.NEUTRAL
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.cloudConfig.isConfigured) {
                        SecondaryActionButton(
                            text = if (state.isSyncingCloud) "Menyinkron..." else "Sinkron Cloud",
                            onClick = onSyncNow,
                            enabled = !state.isSyncingCloud,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryActionButton(
                            text = "Atur Koneksi",
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SecondaryActionButton(
                        text = "Buka Xiaozhi",
                        onClick = { onOpenTab(AppTab.VOICE) },
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }

        // Activity log
        item {
            SectionHeader(
                title = "Aktivitas hari ini",
                subtitle = "Log nyata dari perangkat, Xiaozhi, dan sinkronisasi",
                trailing = "${state.activityLogs.size}"
            )
        }

        if (state.activityLogs.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Belum ada aktivitas",
                    description = "Jalankan pemindaian memori, catat pengeluaran, atau ajak Xiaozhi mengobrol agar log mulai terisi di sini.",
                    actionLabel = "Buka Pengaturan",
                    onAction = onOpenSettings
                )
            }
        } else {
            item {
                PocketCard(radius = 20.dp, padding = 16.dp) {
                    val itemsToShow = state.activityLogs.take(8)
                    itemsToShow.forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(color = colors.border, thickness = 1.dp)
                            Spacer(Modifier.height(10.dp))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = ByteFormatter.formatShortTime(entry.timestamp),
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "${entry.module} · ${entry.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        if (idx < itemsToShow.lastIndex) {
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}
