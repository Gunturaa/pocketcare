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
import com.gunturaa.pocketcare.ui.components.brutalShadow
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!state.permissions.notificationListener) {
            item {
                StateNoticeCard(
                    title = "Izin Akses Notifikasi Belum Aktif",
                    description = "Aktifkan Notification Access agar Auto-Finance (QRIS/e-wallet/m-banking) dan Penjaga Phishing .apk berjalan otomatis di background.",
                    actionLabel = "BUKA AKSES NOTIFIKASI",
                    onAction = onOpenNotificationAccess
                )
            }
        }

        item {
            PocketCard(radius = 4.dp, padding = 16.dp) {
                SectionHeader(
                    title = "MODUL OTOMATISASI",
                    subtitle = "Aktifkan hanya modul yang dibutuhkan agar RAM 3GB tetap lega"
                )
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = colors.border, thickness = 2.dp)
                ModuleSwitchRow(
                    title = "Auto-Finance Notifikasi",
                    subtitle = "Tangkap transaksi GoPay, DANA, OVO, BCA, BRI, Mandiri, ShopeePay",
                    checked = settings.financeListenerEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(financeListenerEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.5.dp)
                ModuleSwitchRow(
                    title = "Penjaga Phishing & File .apk",
                    subtitle = "Peringatan instan jika chat WA/SMS membawa .apk atau tautan penipuan",
                    checked = settings.phishingGuardEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(phishingGuardEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.5.dp)
                ModuleSwitchRow(
                    title = "Peringatan RAM Menipis",
                    subtitle = "Kirim pengingat bila RAM bebas turun di bawah ${settings.lowRamThresholdMb} MB",
                    checked = settings.lowRamAlertEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(lowRamAlertEnabled = it)) }
                )
                HorizontalDivider(color = colors.border, thickness = 1.5.dp)
                ModuleSwitchRow(
                    title = "Sinkron Cloud Khusus Wi-Fi",
                    subtitle = "Tunda sinkronisasi Google Sheets saat memakai kuota seluler",
                    checked = settings.wifiOnlySync,
                    onCheckedChange = { onUpdateSettings(settings.copy(wifiOnlySync = it)) }
                )
            }
        }

        item {
            SectionHeader(
                title = "KEUANGAN OTOMATIS",
                subtitle = "Tersimpan offline di SQLite lalu sinkron ke Google Sheets",
                trailing = "${state.financeEntries.size} entri"
            )
        }

        item {
            PocketCard(
                radius = 4.dp,
                padding = 16.dp,
                backgroundColor = colors.heroBg,
                shadowOffset = 4.dp
            ) {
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
                        text = "CATAT MANUAL",
                        onClick = onOpenAddFinance,
                        modifier = Modifier.weight(1.2f)
                    )
                    SecondaryActionButton(
                        text = if (state.isSyncingCloud) "SINKRON..." else "SINKRON SHEETS",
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
                    description = "Saat notifikasi transaksi e-wallet/m-banking masuk, data otomatis muncul di sini. Kamu juga bisa menekan CATAT MANUAL."
                )
            }
        } else {
            items(state.financeEntries.take(15), key = { it.id }) { item ->
                PocketCard(radius = 4.dp, padding = 12.dp, shadowOffset = 3.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.merchant, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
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
                                fontWeight = FontWeight.Black,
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
                title = "LOG PENJAGA KEAMANAN",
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
                PocketCard(radius = 4.dp, padding = 12.dp, shadowOffset = 3.dp) {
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
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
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
                checkedBorderColor = colors.border,
                uncheckedThumbColor = colors.textPrimary,
                uncheckedTrackColor = colors.surfaceVariant,
                uncheckedBorderColor = colors.border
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
        shape = RoundedCornerShape(4.dp),
        title = { Text("Catat Transaksi Manual", color = colors.textPrimary, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for ((code, label) in listOf("OUT" to "KELUAR", "IN" to "MASUK")) {
                        val active = direction == code
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 2.dp, bottom = 2.dp)
                                .brutalShadow(color = colors.shadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 4.dp)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (active) colors.accent else colors.surfaceVariant)
                                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                                .clickable { direction = code },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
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
                    Text(errorMsg!!, color = colors.danger, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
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
                Text("SIMPAN", color = colors.accentText, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("BATAL", color = colors.textSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
