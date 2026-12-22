package com.gunturaa.pocketcare.ui.screens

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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            if (tel == null) {
                StateNoticeCard(
                    title = "Membaca kondisi perangkat",
                    description = "Mengambil kapasitas memori internal, RAM bebas, dan status jaringan.",
                    isLoading = true
                )
            } else {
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
                                text = "KONDISI PERANGKAT",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Baterai ${tel.batteryPercent}% | ${if (tel.isWifiConnected) "Wi-Fi aktif" else "Seluler / Offline"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusTag(
                            label = if (tel.isLowMemory) "RAM Padat" else "Stabil",
                            kind = if (tel.isLowMemory) StampKind.DANGER else StampKind.SUCCESS
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(color = colors.border, thickness = 2.dp)
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "PENYIMPANAN INTERNAL",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        MonoValueText(
                            text = "${ByteFormatter.formatBytes(tel.storageAvailBytes)} bebas",
                            fontSizeSp = 15,
                            color = colors.accentText
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.storageUsedFraction, barHeight = 14.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Terpakai ${ByteFormatter.formatBytes(tel.storageUsedBytes)} / ${ByteFormatter.formatBytes(tel.storageTotalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "MEMORI RAM",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        MonoValueText(
                            text = "${ByteFormatter.formatBytes(tel.ramAvailBytes)} bebas",
                            fontSizeSp = 15,
                            color = colors.accentText
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 14.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Terpakai ${ByteFormatter.formatBytes(tel.ramUsedBytes)} / ${ByteFormatter.formatBytes(tel.ramTotalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryActionButton(
                            text = "PINDAI MEMORI",
                            onClick = {
                                onOpenTab(AppTab.STORAGE)
                                onStartScan()
                            },
                            modifier = Modifier.weight(1.3f)
                        )
                        SecondaryActionButton(
                            text = "MUAT ULANG",
                            onClick = onRefreshTelemetry,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            PocketCard(radius = 4.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "GOOGLE APPS SCRIPT CLOUD",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.cloudConfig.isConfigured) {
                                "Antrean sinkron: ${state.pendingSyncCount} item | Ruang dihemat: ${ByteFormatter.formatBytes(state.freedBytesTotal)}"
                            } else {
                                "Belum terhubung. Masukkan Web App URL & API Token untuk backup Drive & Sheets."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    StatusTag(
                        label = if (state.cloudConfig.isConfigured) "Siap" else "Belum",
                        kind = if (state.cloudConfig.isConfigured) StampKind.SUCCESS else StampKind.WARNING
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.cloudConfig.isConfigured) {
                        SecondaryActionButton(
                            text = if (state.isSyncingCloud) "MENYINKRONKAN..." else "SINKRON CLOUD",
                            onClick = onSyncNow,
                            enabled = !state.isSyncingCloud,
                            modifier = Modifier.weight(1.2f)
                        )
                    } else {
                        SecondaryActionButton(
                            text = "ATUR CLOUD",
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                    SecondaryActionButton(
                        text = "CEK RAM",
                        onClick = { onOpenTab(AppTab.RAM) },
                        modifier = Modifier.weight(0.8f)
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "AKTIVITAS TERBARU",
                subtitle = "Catatan aksi nyata dari perangkat dan sinkronisasi cloud",
                trailing = "${state.activityLogs.size} log"
            )
        }

        if (state.activityLogs.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Belum ada riwayat aktivitas",
                    description = "Jalankan pemindaian memori, catat transaksi, atau aktifkan izin notifikasi agar aktivitas otomatis mulai tercatat di sini.",
                    actionLabel = "BUKA PENGATURAN IZIN",
                    onAction = onOpenSettings
                )
            }
        } else {
            item {
                PocketCard(radius = 4.dp, padding = 14.dp) {
                    val itemsToShow = state.activityLogs.take(10)
                    itemsToShow.forEachIndexed { idx, entry ->
                        if (idx > 0) {
                            HorizontalDivider(color = colors.border, thickness = 1.5.dp)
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
                            text = "[${entry.module}] ${entry.detail}",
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
