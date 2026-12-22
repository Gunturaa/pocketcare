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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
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
                PocketCard(radius = 18.dp, padding = 18.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Kondisi Perangkat",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Baterai ${tel.batteryPercent}% | ${if (tel.isWifiConnected) "Wi-Fi aktif" else "Data seluler / Offline"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        StatusTag(
                            label = if (tel.isLowMemory) "RAM Padat" else "Stabil",
                            tone = if (tel.isLowMemory) colors.danger else colors.success
                        )
                    }

                    Spacer(Modifier.height(18.dp))

                    // Storage instrument
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Penyimpanan Internal",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        MonoValueText(
                            text = "${ByteFormatter.formatBytes(tel.storageAvailBytes)} bebas",
                            fontSizeSp = 15,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.storageUsedFraction, barHeight = 9.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Terpakai ${ByteFormatter.formatBytes(tel.storageUsedBytes)} dari ${ByteFormatter.formatBytes(tel.storageTotalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(16.dp))

                    // RAM instrument
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Memori RAM",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        MonoValueText(
                            text = "${ByteFormatter.formatBytes(tel.ramAvailBytes)} bebas",
                            fontSizeSp = 15,
                            color = colors.textPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 9.dp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Terpakai ${ByteFormatter.formatBytes(tel.ramUsedBytes)} dari ${ByteFormatter.formatBytes(tel.ramTotalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PrimaryActionButton(
                            text = "Pindai Memori",
                            onClick = {
                                onOpenTab(AppTab.STORAGE)
                                onStartScan()
                            },
                            modifier = Modifier.weight(1.3f)
                        )
                        SecondaryActionButton(
                            text = "Muat Ulang",
                            onClick = onRefreshTelemetry,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Cloud GAS sync strip
        item {
            PocketCard(radius = 16.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google Apps Script Cloud",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.cloudConfig.isConfigured) {
                                "Antrean sinkron: ${state.pendingSyncCount} item | Total ruang dihemat: ${ByteFormatter.formatBytes(state.freedBytesTotal)}"
                            } else {
                                "Belum terhubung. Masukkan Web App URL dan API Token untuk backup Drive dan Sheets."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    StatusTag(
                        label = if (state.cloudConfig.isConfigured) "Siap" else "Belum",
                        tone = if (state.cloudConfig.isConfigured) colors.success else colors.warning
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.cloudConfig.isConfigured) {
                        SecondaryActionButton(
                            text = if (state.isSyncingCloud) "Menyinkronkan..." else "Sinkron Sekarang",
                            onClick = onSyncNow,
                            enabled = !state.isSyncingCloud,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        SecondaryActionButton(
                            text = "Atur Koneksi Cloud",
                            onClick = onOpenSettings,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SecondaryActionButton(
                        text = "Cek RAM",
                        onClick = { onOpenTab(AppTab.RAM) },
                        modifier = Modifier.weight(0.75f)
                    )
                }
            }
        }

        // Activity log header
        item {
            SectionHeader(
                title = "Aktivitas Terbaru",
                subtitle = "Catatan aksi nyata dari perangkat dan sinkronisasi cloud",
                trailing = "${state.activityLogs.size} log"
            )
        }

        if (state.activityLogs.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Belum ada riwayat aktivitas",
                    description = "Jalankan pemindaian memori, catat transaksi, atau aktifkan izin notifikasi agar aktivitas otomatis mulai tercatat di sini.",
                    actionLabel = "Buka Pengaturan Izin",
                    onAction = onOpenSettings
                )
            }
        } else {
            item {
                PocketCard(radius = 16.dp, padding = 14.dp) {
                    state.activityLogs.take(10).forEachIndexed { idx, entry ->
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
                            text = "[${entry.module}] ${entry.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        if (idx < state.activityLogs.take(10).lastIndex) {
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }
}
