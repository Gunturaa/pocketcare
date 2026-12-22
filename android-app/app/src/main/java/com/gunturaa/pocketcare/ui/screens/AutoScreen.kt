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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
    onSyncNow: () -> Unit
) {
    val colors = LocalPocketColors.current
    val settings = state.automation
    val totalOut = state.financeEntries.filter { it.direction != "IN" }.sumOf { it.amount }
    val totalIn = state.financeEntries.filter { it.direction == "IN" }.sumOf { it.amount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Notification listener permission prompt if needed
        if (!state.permissions.notificationListener) {
            item {
                StateNoticeCard(
                    title = "Izin Akses Notifikasi Belum Aktif",
                    description = "Aktifkan Notification Access agar Auto-Finance (QRIS/e-wallet/m-banking) dan Penjaga Phishing .apk berjalan otomatis di background.",
                    actionLabel = "Buka Akses Notifikasi",
                    onAction = onOpenNotificationAccess
                )
            }
        }

        // Modular toggles
        item {
            PocketCard(radius = 18.dp, padding = 16.dp) {
                SectionHeader(
                    title = "Modul Otomatisasi",
                    subtitle = "Aktifkan hanya modul yang dibutuhkan agar RAM 3GB tetap lega"
                )
                Spacer(Modifier.height(12.dp))
                ModuleSwitchRow(
                    title = "Auto-Finance Notifikasi",
                    subtitle = "Tangkap transaksi GoPay, DANA, OVO, BCA, BRI, Mandiri, ShopeePay",
                    checked = settings.financeListenerEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(financeListenerEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                ModuleSwitchRow(
                    title = "Penjaga Phishing & File .apk",
                    subtitle = "Peringatan instan jika chat WA/SMS membawa .apk atau tautan modus penipuan",
                    checked = settings.phishingGuardEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(phishingGuardEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                ModuleSwitchRow(
                    title = "Peringatan RAM Menipis",
                    subtitle = "Kirim pengingat bila RAM bebas turun di bawah ${settings.lowRamThresholdMb} MB",
                    checked = settings.lowRamAlertEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(lowRamAlertEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.dp)
                ModuleSwitchRow(
                    title = "Sinkron Cloud Khusus Wi-Fi",
                    subtitle = "Tunda sinkronisasi Google Sheets saat memakai kuota seluler",
                    checked = settings.wifiOnlySync,
                    onCheckedChange = { onUpdateSettings(settings.copy(wifiOnlySync = it)) }
                )
            }
        }

        // Auto-Finance summary & manual input
        item {
            SectionHeader(
                title = "Catatan Keuangan Otomatis",
                subtitle = "Tersimpan offline di SQLite lalu sinkron ke Google Sheets",
                trailing = "${state.financeEntries.size} entri"
            )
        }

        item {
            PocketCard(radius = 16.dp, padding = 16.dp) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryActionButton(
                        text = "Catat Tunai / Manual",
                        onClick = onOpenAddFinance,
                        modifier = Modifier.weight(1.2f)
                    )
                    SecondaryActionButton(
                        text = if (state.isSyncingCloud) "Sinkron..." else "Sinkron Sheets",
                        onClick = onSyncNow,
                        enabled = !state.isSyncingCloud,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (state.financeEntries.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Belum ada transaksi tercatat",
                    description = "Saat notifikasi transaksi e-wallet/m-banking masuk, data akan muncul otomatis di sini. Kamu juga bisa menekan Catat Tunai / Manual."
                )
            }
        } else {
            items(state.financeEntries.take(15), key = { it.id }) { item ->
                PocketCard(radius = 12.dp, padding = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.merchant, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(
                                "${item.sourceApp} | ${item.category} | ${ByteFormatter.formatShortTime(item.timestamp)}",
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
                                fontWeight = FontWeight.SemiBold,
                                color = if (item.direction == "IN") colors.success else colors.textPrimary
                            )
                            Text(
                                text = if (item.synced) "Cloud" else "Antre",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (item.synced) colors.success else colors.warning
                            )
                        }
                    }
                }
            }
        }

        // Security alerts section
        item {
            SectionHeader(
                title = "Log Penjaga Keamanan",
                subtitle = "Deteksi file .apk & tautan penipuan dari notifikasi chat",
                trailing = "${state.securityAlerts.size} alert"
            )
        }

        if (state.securityAlerts.isEmpty()) {
            item {
                StateNoticeCard(
                    title = "Aman. Belum ada ancaman terdeteksi",
                    description = "PocketCare akan langsung memunculkan notifikasi bahaya dan mencatat log di sini jika ada pesan berisi .apk atau tautan phishing."
                )
            }
        } else {
            items(state.securityAlerts.take(10), key = { it.id }) { alert ->
                PocketCard(radius = 12.dp, padding = 12.dp, borderColor = colors.danger.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusTag(label = alert.severity, tone = colors.danger)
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
        title = { Text("Catat Transaksi Manual", color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for ((code, label) in listOf("OUT" to "Pengeluaran", "IN" to "Pemasukan")) {
                        val active = direction == code
                        Surface(
                            onClick = { direction = code },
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
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) colors.onAccent else colors.textPrimary
                                )
                            }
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
                    placeholder = { Text("Warung kopi / parkir") },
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
                Text("Simpan", color = colors.accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = colors.textSecondary)
            }
        }
    )
}
