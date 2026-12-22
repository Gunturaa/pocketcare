package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gunturaa.pocketcare.core.AppUpdater
import com.gunturaa.pocketcare.data.AppThemePreset
import com.gunturaa.pocketcare.data.AutomationSettings
import com.gunturaa.pocketcare.data.CloudConfig
import com.gunturaa.pocketcare.data.LinuxAgentConfig
import com.gunturaa.pocketcare.data.PitaAvatarColor
import com.gunturaa.pocketcare.data.PitaAvatarStyle
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun SettingsModal(
    state: PocketUiState,
    onDismiss: () -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onSelectPitaStyle: (PitaAvatarStyle) -> Unit,
    onSelectPitaColor: (PitaAvatarColor) -> Unit,
    onUpdateAutomation: (AutomationSettings) -> Unit,
    onToggleAutoListen: () -> Unit,
    onPinWidget: () -> Unit,
    onSaveConfig: (CloudConfig) -> Unit,
    onTestConnection: (CloudConfig) -> Unit,
    onSaveLinuxConfig: (LinuxAgentConfig) -> Unit,
    onTestLinuxConnection: (LinuxAgentConfig) -> Unit,
    onSaveXiaozhiOtaUrl: (String) -> Unit,
    onConnectXiaozhi: () -> Unit,
    onOpenStoragePermission: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestPostNotification: () -> Unit,
    onRequestRecordAudio: () -> Unit,
    onCheckUpdate: () -> Unit,
    onDownloadUpdate: () -> Unit
) {
    val colors = LocalPocketColors.current
    var gasUrl by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.gasUrl) }
    var apiToken by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.apiToken) }
    var deviceName by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.deviceName) }

    var linuxUrl by remember(state.linuxConfig) { mutableStateOf(state.linuxConfig.agentUrl) }
    var linuxToken by remember(state.linuxConfig) { mutableStateOf(state.linuxConfig.token) }

    var xiaozhiOtaUrl by remember(state.xiaozhiConfig) { mutableStateOf(state.xiaozhiConfig.otaUrl) }

    val auto = state.automation

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Tutup", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = colors.border)

                // 0. Theme & 3D Pita Character Customizer
                Text("Tema & Karakter 3D Pita", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                PocketCard(radius = 20.dp, padding = 14.dp) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        XiaozhiMascot(
                            state = XiaozhiState.READY,
                            emotion = "happy",
                            size = 96.dp,
                            avatarStyle = state.pitaStyle,
                            avatarColor = state.pitaColor
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Tema Tampilan", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (preset in AppThemePreset.entries) {
                            if (state.themePreset == preset) {
                                PrimaryActionButton(text = preset.label, onClick = {})
                            } else {
                                SecondaryActionButton(text = preset.label, onClick = { onSelectThemePreset(preset) })
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Bentuk 3D Pita", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (style in PitaAvatarStyle.entries) {
                            if (state.pitaStyle == style) {
                                PrimaryActionButton(text = style.label, onClick = {})
                            } else {
                                SecondaryActionButton(text = style.label, onClick = { onSelectPitaStyle(style) })
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Warna Karakter Pita", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (c in PitaAvatarColor.entries) {
                            if (state.pitaColor == c) {
                                PrimaryActionButton(text = c.label, onClick = {})
                            } else {
                                SecondaryActionButton(text = c.label, onClick = { onSelectPitaColor(c) })
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 1. Centralized Automation Modules
                Text("Modul Otomasi", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                SettingSwitchRow(
                    title = "Catat Keuangan Otomatis",
                    subtitle = "Baca notifikasi BCA, BRI, DANA, GoPay, OVO",
                    checked = auto.financeListenerEnabled,
                    onCheckedChange = { onUpdateAutomation(auto.copy(financeListenerEnabled = it)) }
                )
                SettingSwitchRow(
                    title = "Phishing & APK Guard",
                    subtitle = if (state.securityAlerts.isEmpty()) "Deteksi tautan/APK berbahaya" else "${state.securityAlerts.size} peringatan tercatat",
                    checked = auto.phishingGuardEnabled,
                    onCheckedChange = { onUpdateAutomation(auto.copy(phishingGuardEnabled = it)) }
                )
                SettingSwitchRow(
                    title = "Pengingat RAM Menipis",
                    subtitle = "Batas peringatan: ${auto.lowRamThresholdMb} MB",
                    checked = auto.lowRamAlertEnabled,
                    onCheckedChange = { onUpdateAutomation(auto.copy(lowRamAlertEnabled = it)) }
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (mb in listOf(300, 450, 600)) {
                        if (auto.lowRamThresholdMb == mb) {
                            PrimaryActionButton(
                                text = "$mb MB",
                                onClick = {},
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            SecondaryActionButton(
                                text = "$mb MB",
                                onClick = { onUpdateAutomation(auto.copy(lowRamThresholdMb = mb)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                SettingSwitchRow(
                    title = "Sinkronisasi Wi-Fi Saja",
                    subtitle = "Hemat kuota seluler saat sinkron Sheets",
                    checked = auto.wifiOnlySync,
                    onCheckedChange = { onUpdateAutomation(auto.copy(wifiOnlySync = it)) }
                )
                SettingSwitchRow(
                    title = "Pengingat Bersih Harian",
                    subtitle = "Ingatkan pemindaian memori berkala",
                    checked = auto.dailyCleanupReminder,
                    onCheckedChange = { onUpdateAutomation(auto.copy(dailyCleanupReminder = it)) }
                )

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 2. Asisten Pita & Widget
                Text("Asisten Pita & Widget", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    text = "Device ID: ${state.xiaozhiConfig.deviceId}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                SettingSwitchRow(
                    title = "Mode Hands-Free (Auto Dengar)",
                    subtitle = "Otomatis dengar lagi setelah Pita selesai bicara",
                    checked = state.autoListenEnabled,
                    onCheckedChange = { onToggleAutoListen() }
                )
                OutlinedTextField(
                    value = xiaozhiOtaUrl,
                    onValueChange = { xiaozhiOtaUrl = it },
                    label = { Text("Xiaozhi OTA URL") },
                    placeholder = { Text("https://api.tenclass.net/xiaozhi/ota/") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = "Pasang Widget",
                        onClick = onPinWidget,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = "Cek & Sambung",
                        onClick = {
                            onSaveXiaozhiOtaUrl(xiaozhiOtaUrl)
                            onDismiss()
                            onConnectXiaozhi()
                        },
                        modifier = Modifier.weight(1.1f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 3. Google Apps Script Cloud
                Text("Google Apps Script Cloud", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                OutlinedTextField(
                    value = gasUrl,
                    onValueChange = { gasUrl = it },
                    label = { Text("Web App URL") },
                    placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiToken,
                    onValueChange = { apiToken = it },
                    label = { Text("API Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deviceName,
                    onValueChange = { deviceName = it },
                    label = { Text("Nama Perangkat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.cloudTestMessage != null) {
                    Text(
                        text = state.cloudTestMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.cloudTestOk == true) colors.success else colors.danger
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = if (state.isTestingCloud) "Menguji..." else "Tes Cloud",
                        onClick = { onTestConnection(CloudConfig(gasUrl, apiToken, deviceName)) },
                        enabled = !state.isTestingCloud,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = "Simpan",
                        onClick = { onSaveConfig(CloudConfig(gasUrl, apiToken, deviceName)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 4. Laptop Linux Mint
                Text("Laptop Linux Mint", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                OutlinedTextField(
                    value = linuxUrl,
                    onValueChange = { linuxUrl = it },
                    label = { Text("Linux Agent URL") },
                    placeholder = { Text("http://192.168.240.1:8787") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = linuxToken,
                    onValueChange = { linuxToken = it },
                    label = { Text("Linux Token") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (state.linuxTestMessage != null) {
                    Text(
                        text = state.linuxTestMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.linuxTestOk == true) colors.success else colors.danger
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = if (state.isTestingLinux) "Menguji..." else "Tes Laptop",
                        onClick = { onTestLinuxConnection(LinuxAgentConfig(linuxUrl, linuxToken)) },
                        enabled = !state.isTestingLinux,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = "Simpan",
                        onClick = { onSaveLinuxConfig(LinuxAgentConfig(linuxUrl, linuxToken)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 5. System Permissions
                Text("Izin Sistem Android", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                PermissionRow("Mikrofon (Xiaozhi Suara)", state.permissions.recordAudio, onRequestRecordAudio)
                PermissionRow("Penyimpanan (Cleaner & Drive)", state.permissions.storageAccess, onOpenStoragePermission)
                PermissionRow("Akses Penggunaan (RAM Guard)", state.permissions.usageStatsAccess, onOpenUsageAccess)
                PermissionRow("Akses Notifikasi (Saldo & Phishing)", state.permissions.notificationListener, onOpenNotificationAccess)
                PermissionRow("Aksesibilitas (Auto-Hibernate)", state.permissions.accessibilityHibernate, onOpenAccessibilitySettings)
                PermissionRow("Notifikasi Peringatan", state.permissions.postNotifications, onRequestPostNotification)

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 6. In-App Auto-Updater
                Text("Pembaruan Aplikasi", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                val cleanVer = AppUpdater.normalizeVersion(state.appVersionName)
                val upd = state.availableUpdate
                Text(
                    text = when {
                        state.isDownloadingUpdate -> "Mengunduh v${upd?.latestVersion.orEmpty()} (${state.updateDownloadProgress}%)..."
                        upd != null && upd.isNewer -> "Versi terpasang: v$cleanVer · Tersedia v${upd.latestVersion}"
                        else -> "Versi terpasang: v$cleanVer (terbaru)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = if (state.isCheckingUpdate) "Memeriksa..." else "Cek Update",
                        enabled = !state.isCheckingUpdate && !state.isDownloadingUpdate,
                        onClick = onCheckUpdate,
                        modifier = Modifier.weight(1f)
                    )
                    if (upd != null && upd.isNewer) {
                        PrimaryActionButton(
                            text = if (state.isDownloadingUpdate) "${state.updateDownloadProgress}%" else "Update v${upd.latestVersion}",
                            enabled = !state.isDownloadingUpdate,
                            onClick = onDownloadUpdate,
                            modifier = Modifier.weight(1.2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onOpen: () -> Unit) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        if (granted) {
            StatusTag(label = "Aktif", kind = StampKind.SUCCESS)
        } else {
            TextButton(onClick = onOpen) {
                Text("Aktifkan", color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}
