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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StateNoticeCard
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.brutalShadow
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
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
                            "STATUS RAM REAL-TIME",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        Text(
                            "Pembacaan langsung ActivityManager Android",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    if (tel != null) {
                        StatusTag(
                            label = if (tel.isLowMemory) "Kritis" else "${(tel.ramUsedFraction * 100).toInt()}%",
                            kind = if (tel.isLowMemory) StampKind.DANGER else StampKind.ACCENT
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
                            MonoValueText(ByteFormatter.formatBytes(tel.ramAvailBytes), fontSizeSp = 22, color = colors.accentText)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Terpasang", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            MonoValueText(ByteFormatter.formatBytes(tel.ramTotalBytes), fontSizeSp = 16)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    InstrumentBar(fraction = tel.ramUsedFraction, barHeight = 14.dp)
                }
                Spacer(Modifier.height(14.dp))

                Text(
                    text = "BATAS PERINGATAN RAM MENIPIS",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (mb in listOf(300, 450, 600)) {
                        val active = state.automation.lowRamThresholdMb == mb
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 2.dp, bottom = 2.dp)
                                .brutalShadow(color = colors.shadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 4.dp)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) colors.accent else colors.surface)
                                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                                .clickable { onSetLowRamThreshold(mb) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "< $mb MB",
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = if (active) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                SecondaryActionButton(
                    text = "PERBARUI PEMBACAAN RAM",
                    onClick = onRefreshRam,
                    modifier = Modifier.fillMaxWidth()
                )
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
                            "ASISTEN AUTO-HIBERNATE",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Black,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (state.permissions.accessibilityHibernate) {
                                "Aktif. Saat klik Hibernate, PocketCare otomatis membantu tekan Paksa Berhenti lalu kembali."
                            } else {
                                "Opsional. Tanpa Aksesibilitas, tombol tetap membuka Info Aplikasi agar kamu bisa tekan Paksa Berhenti manual."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    StatusTag(
                        label = if (state.permissions.accessibilityHibernate) "Aktif" else "Manual",
                        kind = if (state.permissions.accessibilityHibernate) StampKind.SUCCESS else StampKind.WARNING
                    )
                }
                if (!state.permissions.accessibilityHibernate) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryActionButton(
                        text = "AKTIFKAN AKSESIBILITAS",
                        onClick = onOpenAccessibilitySettings,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            SectionHeader(
                title = "APLIKASI AKTIF 24 JAM",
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
                        actionLabel = "BUKA IZIN PENGGUNAAN",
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
                        description = "Buka beberapa aplikasi terlebih dahulu lalu tekan PERBARUI PEMBACAAN RAM.",
                        actionLabel = "MUAT ULANG",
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
    PocketCard(radius = 4.dp, padding = 12.dp, shadowOffset = 3.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${app.foregroundMinutes24h} mnt | ${app.packageName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            SecondaryActionButton(
                text = if (autoMode) "HIBERNATE" else "INFO APP",
                onClick = onHibernate
            )
        }
    }
}
