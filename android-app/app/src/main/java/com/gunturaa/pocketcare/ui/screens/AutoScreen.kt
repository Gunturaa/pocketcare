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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AutomationSettings
import com.gunturaa.pocketcare.ui.PocketUiState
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
fun AutoScreen(
    state: PocketUiState,
    onUpdateSettings: (AutomationSettings) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAddFinance: () -> Unit,
    onDismissAddFinance: () -> Unit,
    onSubmitManualFinance: (Long, String, String, String) -> Unit,
    onSyncNow: () -> Unit,
    onExportMonthlyPdf: () -> Unit,
    onPushClipboard: () -> Unit,
    onPullClipboard: () -> Unit,
    onPickFileForLaptop: () -> Unit,
    onTriggerLaptopAction: (String) -> Unit
) {
    val colors = LocalPocketColors.current
    val settings = state.automation
    val totalOut = state.financeEntries.filter { it.direction != "IN" }.sumOf { it.amount }
    val totalIn = state.financeEntries.filter { it.direction == "IN" }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (!state.permissions.notificationListener) {
            item {
                StateNoticeCard(
                    title = "Izin Akses Notifikasi belum aktif",
                    description = "Aktifkan Notification Access agar Auto-Finance (QRIS/e-wallet/m-banking) dan Penjaga Phishing .apk berjalan otomatis.",
                    actionLabel = "Buka Akses Notifikasi",
                    onAction = onOpenNotificationAccess
                )
            }
        }

        // Laptop Linux Mint Quick Remote Deck (Clipboard, File Transfer, Slides, Screenshot, Boss Key)
        item {
            PocketCard(radius = 22.dp, padding = 18.dp, inverted = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Remote Linux Mint.",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.onInvertedPrimary
                        )
                        Text(
                            text = "Clipboard, kirim file, presentasi, screenshot, & boss key",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onInvertedSecondary
                        )
                    }
                    StatusTag(
                        label = if (state.linuxConfig.isConfigured) "Siap" else "Belum",
                        kind = if (state.linuxConfig.isConfigured) StampKind.SUCCESS else StampKind.WARNING
                    )
                }

                Spacer(Modifier.height(14.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryActionButton(
                        text = "Kirim Clipboard",
                        onInverted = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = onPushClipboard,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "Ambil Clipboard",
                        onInverted = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = onPullClipboard,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton(
                        text = "Kirim File ke Laptop",
                        onInverted = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = onPickFileForLaptop,
                        modifier = Modifier.weight(1.25f)
                    )
                    SecondaryActionButton(
                        text = "Screenshot",
                        onInverted = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = { onTriggerLaptopAction("screenshot") },
                        modifier = Modifier.weight(0.95f)
                    )
                }

                Spacer(Modifier.height(8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryActionButton(
                        text = "Slide Prev",
                        onInverted = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = { onTriggerLaptopAction("slide_prev") },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "Slide Next",
                        onInverted = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = { onTriggerLaptopAction("slide_next") },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryActionButton(
                        text = "Boss Key",
                        danger = true,
                        enabled = !state.isRunningLinuxAction,
                        onClick = { onTriggerLaptopAction("boss_key") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Modular toggles
        item {
            PocketCard(radius = 22.dp, padding = 16.dp) {
                SectionHeader(
                    title = "Modul Otomatisasi",
                    subtitle = "Aktifkan sesuai kebutuhan agar RAM 3GB tetap lega"
                )
                Spacer(Modifier.height(10.dp))
                ModuleSwitchRow(
                    title = "Auto-Finance Notifikasi",
                    subtitle = "Tangkap transaksi GoPay, DANA, OVO, BCA, BRI, Mandiri, ShopeePay",
                    checked = settings.financeListenerEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(financeListenerEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                ModuleSwitchRow(
                    title = "Penjaga Phishing & File .apk",
                    subtitle = "Peringatan instan jika chat WA/SMS membawa .apk atau tautan penipuan",
                    checked = settings.phishingGuardEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(phishingGuardEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                ModuleSwitchRow(
                    title = "Peringatan RAM Menipis",
                    subtitle = "Kirim pengingat bila RAM bebas di bawah ${settings.lowRamThresholdMb} MB",
                    checked = settings.lowRamAlertEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(lowRamAlertEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                ModuleSwitchRow(
                    title = "Sinkron Khusus Wi-Fi",
                    subtitle = "Tunda sinkronisasi Google Sheets saat memakai kuota seluler",
                    checked = settings.wifiOnlySync,
                    onCheckedChange = { onUpdateSettings(settings.copy(wifiOnlySync = it)) }
                )
            }
        }

        // Auto-Finance & PDF
        item {
            SectionHeader(
                title = "Keuangan & Dashboard",
                subtitle = "Offline SQLite + Google Sheets Dashboard & Laporan PDF",
                trailing = "${state.financeEntries.size}"
            )
        }

        item {
            PocketCard(radius = 20.dp, padding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Tercatat Keluar", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        MonoValueText(ByteFormatter.formatRupiah(totalOut), fontSizeSp = 18, color = colors.danger)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Tercatat Masuk", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        MonoValueText(ByteFormatter.formatRupiah(totalIn), fontSizeSp = 18, color = colors.success)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryActionButton(
                        text = "Catat Manual",
                        onClick = onOpenAddFinance,
                        modifier = Modifier.weight(1.1f)
                    )
                    SecondaryActionButton(
                        text = if (state.isSyncingCloud) "Sinkron..." else "Sinkron",
                        onClick = onSyncNow,
                        enabled = !state.isSyncingCloud,
                        modifier = Modifier.weight(0.85f)
                    )
                    SecondaryActionButton(
                        text = "PDF",
                        onClick = onExportMonthlyPdf,
                        enabled = !state.isSyncingCloud,
                        modifier = Modifier.weight(0.65f)
                    )
                }
            }
        }

        if (state.financeEntries.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Belum ada transaksi",
                    description = "Notifikasi transaksi e-wallet/bank otomatis masuk di sini, atau ucapkan \"Catat pengeluaran 25 ribu beli kopi\" di tab Suara."
                )
            }
        } else {
            items(state.financeEntries.take(12), key = { it.id }) { item ->
                PocketCard(radius = 16.dp, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.merchant, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                "${item.sourceApp} · ${item.category} · ${ByteFormatter.formatShortTime(item.timestamp)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            val prefix = if (item.direction == "IN") "+" else "-"
                            Text(
                                text = "$prefix${ByteFormatter.formatRupiah(item.amount)}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = if (item.direction == "IN") colors.success else colors.textPrimary
                            )
                            Spacer(Modifier.height(3.dp))
                            StatusTag(
                                label = if (item.synced) "Cloud" else "Antre",
                                kind = if (item.synced) StampKind.SUCCESS else StampKind.WARNING
                            )
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Log Keamanan",
                subtitle = "Deteksi file .apk & tautan penipuan dari notifikasi chat",
                trailing = "${state.securityAlerts.size}"
            )
        }

        if (state.securityAlerts.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Aman. Belum ada ancaman",
                    description = "Peringatan bahaya otomatis muncul di sini bila ada pesan berisi .apk atau tautan phishing."
                )
            }
        } else {
            items(state.securityAlerts.take(8), key = { it.id }) { alert ->
                PocketCard(radius = 16.dp, padding = 14.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusTag(label = alert.severity, kind = StampKind.DANGER)
                        Text(
                            text = ByteFormatter.formatShortTime(alert.timestamp),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(alert.reason, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                    Spacer(Modifier.height(2.dp))
                    Text(alert.snippet, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            }
        }
    }

    if (state.showAddFinanceModal) {
        ManualFinanceDialog(
            onDismiss = onDismissAddFinance,
            onSubmit = onSubmitManualFinance
        )
    }
}

@Composable
private fun ModuleSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceVariant
            )
        )
    }
}

@Composable
private fun ManualFinanceDialog(
    onDismiss: () -> Unit,
    onSubmit: (Long, String, String, String) -> Unit
) {
    val colors = LocalPocketColors.current
    var amountText by remember { mutableStateOf("") }
    var merchantText by remember { mutableStateOf("") }
    var categoryText by remember { mutableStateOf("Makan & Minum") }
    var direction by remember { mutableStateOf("OUT") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Catat Transaksi", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for ((code, label) in listOf("OUT" to "Keluar", "IN" to "Masuk")) {
                        val active = direction == code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) colors.accent else colors.surfaceVariant)
                                .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(14.dp))
                                .clickable { direction = code },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (active) colors.onAccent else colors.textPrimary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter(Char::isDigit); errorMsg = null },
                    label = { Text("Nominal (Rupiah)") },
                    placeholder = { Text("25000") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = merchantText,
                    onValueChange = { merchantText = it; errorMsg = null },
                    label = { Text("Keterangan / Merchant") },
                    placeholder = { Text("Kopi / parkir") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = categoryText,
                    onValueChange = { categoryText = it },
                    label = { Text("Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = colors.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amountText.toLongOrNull() ?: 0L
                if (amt <= 0L) {
                    errorMsg = "Masukkan nominal lebih dari 0."
                } else if (merchantText.isBlank()) {
                    errorMsg = "Keterangan tidak boleh kosong."
                } else {
                    onSubmit(amt, direction, merchantText, categoryText)
                }
            }) {
                Text("Simpan", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textSecondary)
            }
        }
    )
}
