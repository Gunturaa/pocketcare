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
import com.gunturaa.pocketcare.data.AppLanguage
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
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun SettingsModal(
    state: PocketUiState,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveUserName: (String) -> Unit,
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
    var userNameInput by remember(state.userName) { mutableStateOf(state.userName) }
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
                        text = tr("Pengaturan", "Settings"),
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.textPrimary
                    )
                    TextButton(onClick = onDismiss) {
                        Text(tr("Tutup", "Close"), color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }

                HorizontalDivider(color = colors.border)

                // 0. Language & Profile
                Text(tr("Bahasa & Profil", "Language & Profile"), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                PocketCard(radius = 20.dp, padding = 14.dp) {
                    Text(tr("Bahasa Aplikasi", "App Language"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (lang in AppLanguage.entries) {
                            if (state.appLanguage == lang) {
                                PrimaryActionButton(
                                    text = lang.label,
                                    onClick = {},
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                SecondaryActionButton(
                                    text = lang.label,
                                    onClick = { onSelectLanguage(lang) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(tr("Nama Panggilan (Sapaan Beranda)", "Nickname (Home Greeting)"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = userNameInput,
                            onValueChange = { userNameInput = it },
                            placeholder = { Text("Guntur") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        PrimaryActionButton(
                            text = tr("Simpan", "Save"),
                            onClick = { onSaveUserName(userNameInput) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 1. Theme & 3D Pita Character Customizer
                Text(tr("Tema & Karakter 3D Pita", "Theme & 3D Pita Character"), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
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
                    Text(tr("Tema Tampilan", "Color Theme"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                    Text(tr("Bentuk 3D Pita", "3D Pita Shape"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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
                    Text(tr("Warna Karakter Pita", "Pita Accent Color"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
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

                // 2. Centralized Automation Modules
                Text(tr("Modul Otomasi", "Automation Modules"), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                SettingSwitchRow(
                    title = tr("Catat Keuangan Otomatis", "Auto Expense Tracking"),
                    subtitle = tr("Baca notifikasi BCA, BRI, DANA, GoPay, OVO", "Read BCA, BRI, DANA, GoPay, OVO alerts"),
                    checked = auto.financeListenerEnabled,
                    onCheckedChange = { onUpdateAutomation(auto.copy(financeListenerEnabled = it)) }
                )
                SettingSwitchRow(
                    title = "Phishing & APK Guard",
                    subtitle = if (state.securityAlerts.isEmpty()) {
                        tr("Deteksi tautan/APK berbahaya", "Detect suspicious links or APKs")
                    } else {
                        tr("${state.securityAlerts.size} peringatan tercatat", "${state.securityAlerts.size} alerts logged")
                    },
                    checked = auto.phishingGuardEnabled,
                    onCheckedChange = { onUpdateAutomation(auto.copy(phishingGuardEnabled = it)) }
                )
                SettingSwitchRow(
                    title = tr("Pengingat RAM Menipis", "Low RAM Alert"),
                    subtitle = tr("Batas peringatan: ${auto.lowRamThresholdMb} MB", "Alert threshold: ${auto.lowRamThresholdMb} MB"),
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
                    title = tr("Sinkronisasi Wi-Fi Saja", "Wi-Fi Only Sync"),
                    subtitle = tr("Hemat kuota seluler saat sinkron Sheets", "Save mobile data when syncing Sheets"),
                    checked = auto.wifiOnlySync,
                    onCheckedChange = { onUpdateAutomation(auto.copy(wifiOnlySync = it)) }
                )
                SettingSwitchRow(
                    title = tr("Pengingat Bersih Harian", "Daily Cleanup Reminder"),
                    subtitle = tr("Ingatkan pemindaian memori berkala", "Remind to scan storage periodically"),
                    checked = auto.dailyCleanupReminder,
                    onCheckedChange = { onUpdateAutomation(auto.copy(dailyCleanupReminder = it)) }
                )

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 3. Asisten Pita & Widget
                Text(tr("Asisten Pita & Widget", "Pita Assistant & Widget"), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(
                    text = "Device ID: ${state.xiaozhiConfig.deviceId}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                SettingSwitchRow(
                    title = tr("Mode Hands-Free (Auto Dengar)", "Hands-Free Mode (Auto Listen)"),
                    subtitle = tr("Otomatis dengar lagi setelah Pita selesai bicara", "Listen automatically after Pita finishes speaking"),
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
                        text = tr("Pasang Widget", "Pin Widget"),
                        onClick = onPinWidget,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = tr("Cek & Sambung", "Check & Connect"),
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

                // 4. Google Apps Script Cloud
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
                    label = { Text(tr("Nama Perangkat", "Device Name")) },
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
                        text = if (state.isTestingCloud) tr("Menguji...", "Testing...") else tr("Tes Cloud", "Test Cloud"),
                        onClick = { onTestConnection(CloudConfig(gasUrl, apiToken, deviceName)) },
                        enabled = !state.isTestingCloud,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        onClick = { onSaveConfig(CloudConfig(gasUrl, apiToken, deviceName)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 5. Laptop Linux Mint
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
                        text = if (state.isTestingLinux) tr("Menguji...", "Testing...") else tr("Tes Laptop", "Test Laptop"),
                        onClick = { onTestLinuxConnection(LinuxAgentConfig(linuxUrl, linuxToken)) },
                        enabled = !state.isTestingLinux,
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = tr("Simpan", "Save"),
                        onClick = { onSaveLinuxConfig(LinuxAgentConfig(linuxUrl, linuxToken)) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 6. System Permissions
                Text(tr("Izin Sistem Android", "Android System Permissions"), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                PermissionRow(tr("Mikrofon (Pita Suara)", "Microphone (Pita Voice)"), state.permissions.recordAudio, onRequestRecordAudio)
                PermissionRow(tr("Penyimpanan (Cleaner & Drive)", "Storage (Cleaner & Drive)"), state.permissions.storageAccess, onOpenStoragePermission)
                PermissionRow(tr("Akses Penggunaan (RAM Guard)", "Usage Access (RAM Guard)"), state.permissions.usageStatsAccess, onOpenUsageAccess)
                PermissionRow(tr("Akses Notifikasi (Saldo & Phishing)", "Notification Access (Finance & Guard)"), state.permissions.notificationListener, onOpenNotificationAccess)
                PermissionRow(tr("Aksesibilitas (Auto-Hibernate)", "Accessibility (Auto-Hibernate)"), state.permissions.accessibilityHibernate, onOpenAccessibilitySettings)
                PermissionRow(tr("Notifikasi Peringatan", "Alert Notifications"), state.permissions.postNotifications, onRequestPostNotification)

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                // 7. In-App Auto-Updater
                Text(tr("Pembaruan Aplikasi", "App Updates"), style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                val cleanVer = AppUpdater.normalizeVersion(state.appVersionName)
                val upd = state.availableUpdate
                Text(
                    text = when {
                        state.isDownloadingUpdate -> tr("Mengunduh v${upd?.latestVersion.orEmpty()} (${state.updateDownloadProgress}%)...", "Downloading v${upd?.latestVersion.orEmpty()} (${state.updateDownloadProgress}%)...")
                        upd != null && upd.isNewer -> tr("Versi terpasang: v$cleanVer · Tersedia v${upd.latestVersion}", "Installed: v$cleanVer · Available v${upd.latestVersion}")
                        else -> tr("Versi terpasang: v$cleanVer (terbaru)", "Installed: v$cleanVer (up to date)")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryActionButton(
                        text = if (state.isCheckingUpdate) tr("Memeriksa...", "Checking...") else tr("Cek Update", "Check Update"),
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
            StatusTag(label = tr("Aktif", "Active"), kind = StampKind.SUCCESS)
        } else {
            TextButton(onClick = onOpen) {
                Text(tr("Aktifkan", "Enable"), color = colors.textPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}
