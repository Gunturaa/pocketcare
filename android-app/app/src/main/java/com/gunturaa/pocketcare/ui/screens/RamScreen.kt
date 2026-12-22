package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.BackgroundAppInfo
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.InstrumentBar
import com.gunturaa.pocketcare.ui.components.MonoValueText
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.SectionHeader
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun RamScreen(
    state: PocketUiState,
    onRefreshRam: () -> Unit,
    onHibernateApp: (String, String) -> Unit,
    onSetLowRamThreshold: (Int) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    val tel = state.telemetry

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Live RAM meter
        item {
            PocketCard(radius = 18.dp, padding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Status RAM Real-Time", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Pembacaan langsung ActivityManager Android", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    }
                    if (tel != null) {
                        StatusTag(
                            label = if (tel.isLowMemory) "Kritis" else "${(tel.ramUsedFraction * 100).toInt()}%",
                            tone = if (tel.isLowMemory) colors.danger else colors.accent
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (tel != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("RAM Bebas", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            MonoValueText(ByteFormatter.formatBytes(tel.ramAvailBytes), fontSizeSp = 22, color = colors.accent)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Terpasang", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            MonoValueText(ByteFormatter.formatBytes(tel.ramTotalBytes), fontSizeSp = 16)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 10.dp)
                }
                Spacer(Modifier.height(14.dp))

                // Alert threshold selector
                Text(
                    text = "Batas peringatan RAM menipis",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (mb in listOf(300, 450, 600)) {
                        val active = state.automation.lowRamThresholdMb == mb
                        Surface(
                            onClick = { onSetLowRamThreshold(mb) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) colors.accent else colors.surfaceVariant,
                            border = BorderStroke(1.dp, if (active) colors.accent else colors.border),
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "< $mb MB",
                                    fontFamily = FontFamily.Monospace,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) colors.onAccent else colors.textPrimary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SecondaryActionButton(
                    text = "Perbarui Pembacaan RAM",
                    onClick = onRefreshRam,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Auto-Hibernate Accessibility card
        item {
            PocketCard(radius = 16.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Asisten Auto-Hibernate", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.permissions.accessibilityHibernate) {
                                "Aktif. Saat kamu klik Istirahatkan, PocketCare otomatis membantu klik Paksa Berhenti lalu kembali."
                            } else {
                                "Opsional. Tanpa izin Aksesibilitas, tombol Istirahatkan tetap membuka Info Aplikasi agar kamu bisa klik Paksa Berhenti manual."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusTag(
                        label = if (state.permissions.accessibilityHibernate) "Aktif" else "Manual",
                        tone = if (state.permissions.accessibilityHibernate) colors.success else colors.warning
                    )
                }
                if (!state.permissions.accessibilityHibernate) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryActionButton(
                        text = "Aktifkan Aksesibilitas Auto-Hibernate",
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "Aplikasi Aktif 24 Jam Terakhir",
                subtitle = "Diurutkan dari waktu pakai tertinggi agar mudah memilih target istirahat",
                trailing = "${state.recentApps.size} app"
            )
        }

        when {
            !state.permissions.usageStatsAccess -> {
                item {
                    StateNoticeCard(
                        title = "Izin Akses Penggunaan Belum Aktif",
                        description = "Android membutuhkan izin Usage Access untuk melihat daftar aplikasi aktif tanpa menampilkan daftar palsu.",
                        actionLabel = "Buka Izin Akses Penggunaan",
                        onAction = onOpenUsageAccess
                    )
                }
            }
            state.isLoadingApps -> {
                item {
                    StateNoticeCard(
                        title = "Memuat daftar aplikasi aktif",
                        description = "Mengambil statistik pemakaian 24 jam terakhir dari Android.",
                        isLoading = true
                    )
                }
            }
            state.recentApps.isEmpty() -> {
                item {
                    StateNoticeCard(
                        title = "Belum ada aplikasi pihak ketiga yang tercatat",
                        description = "Buka beberapa aplikasi terlebih dahulu lalu tekan Perbarui Pembacaan RAM.",
                        actionLabel = "Muat Ulang",
                        onAction = onRefreshRam
                    )
                }
            }
            else -> {
                items(state.recentApps, key = { it.packageName }) { app ->
                    AppHibernateRow(
                        app = app,
                        autoMode = state.permissions.accessibilityHibernate,
                        onHibernate = { onHibernateApp(app.packageName, app.appName) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHibernateRow(
    app: BackgroundAppInfo,
    autoMode: Boolean,
    onHibernate: () -> Unit
) {
    val colors = LocalPocketColors.current
    PocketCard(radius = 12.dp, padding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.foregroundMinutes24h} mnt dipakai | ${app.packageName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            SecondaryActionButton(
                text = if (autoMode) "Hibernate" else "Info App",
                onClick = onHibernate
            )
        }
    }
}
