package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.gunturaa.pocketcare.core.AppUpdater
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.AppThemePreset
import com.gunturaa.pocketcare.data.AutomationSettings
import com.gunturaa.pocketcare.data.CloudConfig
import com.gunturaa.pocketcare.data.LinuxAgentConfig
import com.gunturaa.pocketcare.data.PitaAvatarColor
import com.gunturaa.pocketcare.data.PitaAvatarStyle
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.EditorialEyebrow
import com.gunturaa.pocketcare.ui.components.PocketCard
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.tr

@Composable
fun SettingsModal(
    state: PocketUiState,
    onDismiss: () -> Unit,
    onToggleTheme: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSaveUserName: (String) -> Unit,
    onSelectThemePreset: (AppThemePreset) -> Unit,
    onSelectPitaStyle: (PitaAvatarStyle) -> Unit,
    onSelectPitaColor: (PitaAvatarColor) -> Unit,
    onPickCustomBackground: () -> Unit,
    onClearCustomBackground: () -> Unit,
    onChangeCustomBackgroundOpacity: (Float) -> Unit,
    onToggleShakeToTalk: () -> Unit,
    onRequestToggleBiometric: (Boolean) -> Unit,
    onToggleBiometricAppWide: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onUpdateAutomation: (AutomationSettings) -> Unit,
    onToggleAutoListen: () -> Unit,
    onPinWidget: () -> Unit,
    onSaveConfig: (CloudConfig) -> Unit,
    onTestConnection: (CloudConfig) -> Unit,
    onSyncCloudNow: () -> Unit,
    onRestoreFromCloud: () -> Unit,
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
    onDownloadUpdate: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    val colors = LocalPocketColors.current
    var editingProfile by remember { mutableStateOf(false) }
    var userNameInput by remember(state.userName) { mutableStateOf(state.userName) }
    var gasUrl by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.gasUrl) }
    var apiToken by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.apiToken) }
    var deviceName by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.deviceName) }

    var linuxUrl by remember(state.linuxConfig) { mutableStateOf(state.linuxConfig.agentUrl) }
    var linuxToken by remember(state.linuxConfig) { mutableStateOf(state.linuxConfig.token) }
    var xiaozhiOtaUrl by remember(state.xiaozhiConfig) { mutableStateOf(state.xiaozhiConfig.otaUrl) }

    val auto = state.automation
    val tel = state.telemetry
    val deviceSpecSummary = if (tel != null) {
        "HP ${ByteFormatter.formatBytes(tel.ramTotalBytes)} RAM, ${ByteFormatter.formatBytes(tel.storageTotalBytes)} storage"
    } else {
        state.cloudConfig.deviceName
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colors.bg
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header ("PENGATURAN" / "Atur sesukamu." exact match to 10-pengaturan.webp!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EditorialEyebrow(text = tr("PENGATURAN", "SETTINGS"))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(tr("Tutup", "Close"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                }

                Text(
                    text = tr("Atur\nsesukamu.", "Customize\nyour way."),
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )

                // 1. Profile Card (exact match to 10-pengaturan.webp!)
                PocketCard(
                    radius = 22.dp,
                    padding = 16.dp,
                    modifier = Modifier.clickable { editingProfile = !editingProfile }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceVariant)
                                .border(1.dp, colors.border, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.userName.take(1).uppercase(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = colors.textPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                            Text(deviceSpecSummary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        }
                        Text(">", color = colors.textSecondary, fontWeight = FontWeight.Bold)
                    }
                    if (editingProfile) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = userNameInput,
                                onValueChange = { userNameInput = it },
                                label = { Text(tr("Nama panggilan", "Nickname")) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            PrimaryActionButton(
                                text = tr("Simpan", "Save"),
                                onClick = {
                                    onSaveUserName(userNameInput)
                                    editingProfile = false
                                }
                            )
                        }
                    }
                }

                // 2. TAMPILAN Group (exact match to 10-pengaturan.webp!)
                EditorialEyebrow(text = tr("TAMPILAN", "APPEARANCE"))
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Tema", "Theme"), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceVariant)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            MiniSegmentPill(tr("Terang", "Light"), !state.isDarkTheme) { if (state.isDarkTheme) onToggleTheme() }
                            MiniSegmentPill(tr("Gelap", "Dark"), state.isDarkTheme) { if (!state.isDarkTheme) onToggleTheme() }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = colors.border)
                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Bahasa aplikasi", "App language"), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceVariant)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (lang in AppLanguage.entries) {
                                MiniSegmentPill(lang.label, state.appLanguage == lang) { onSelectLanguage(lang) }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.border)
                    Spacer(Modifier.height(14.dp))

                    // Compact 3D Pita Character & Palette Customizer
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        XiaozhiMascot(
                            state = XiaozhiState.READY,
                            emotion = "happy",
                            size = 64.dp,
                            avatarStyle = state.pitaStyle,
                            avatarColor = state.pitaColor
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(tr("Palet & Karakter Pita", "Palette & Pita Character"), style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (preset in AppThemePreset.entries) {
                                    MiniSegmentPill(preset.label, state.themePreset == preset) { onSelectThemePreset(preset) }
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (style in PitaAvatarStyle.entries) {
                                    MiniSegmentPill(style.label, state.pitaStyle == style) { onSelectPitaStyle(style) }
                                }
                            }
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (c in PitaAvatarColor.entries) {
                                    MiniSegmentPill(c.label, state.pitaColor == c) { onSelectPitaColor(c) }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = colors.border)
                    Spacer(Modifier.height(14.dp))

                    // Custom App Background (JPG / PNG / WebP / Animated GIF!)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = tr("Background Aplikasi (Gambar / GIF)", "App Background (Image / GIF)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (state.customBgPath.isNotBlank()) {
                                tr("Background kustom aktif (JPG, PNG, WebP, atau GIF bergerak).", "Custom background active (JPG, PNG, WebP, or animated GIF).")
                            } else {
                                tr("Pasang foto atau GIF bergerak di latar belakang aplikasi.", "Set a photo or animated GIF behind the app.")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrimaryActionButton(
                                text = tr("Pilih Gambar / GIF", "Pick Image / GIF"),
                                onClick = onPickCustomBackground,
                                modifier = Modifier.weight(1.3f)
                            )
                            if (state.customBgPath.isNotBlank()) {
                                SecondaryActionButton(
                                    text = tr("Hapus", "Remove"),
                                    danger = true,
                                    onClick = onClearCustomBackground,
                                    modifier = Modifier.weight(0.7f)
                                )
                            }
                        }
                        if (state.customBgPath.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("Kejelasan Background", "Background Visibility"), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                Text("${(state.customBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                            }
                            Slider(
                                value = state.customBgOpacity,
                                onValueChange = onChangeCustomBackgroundOpacity,
                                valueRange = 0.15f..0.85f
                            )
                        }
                    }
                }

                // 2B. PRIVASI & KUNCI BIOMETRIK
                EditorialEyebrow(text = tr("PRIVASI & KUNCI BIOMETRIK", "PRIVACY & BIOMETRIC LOCK"))
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = tr("Kunci Sidik Jari / PIN", "Fingerprint / PIN Lock"),
                            subtitle = tr("Lindungi tab Dompet & Penjaga Keamanan dengan biometrik HP", "Protect Wallet & Security tabs using device biometrics"),
                            checked = state.biometricLockEnabled,
                            onCheckedChange = { onRequestToggleBiometric(it) }
                        )
                        if (state.biometricLockEnabled) {
                            HorizontalDivider(color = colors.border)
                            SettingSwitchRow(
                                title = tr("Kunci Seluruh Aplikasi", "Lock Entire App"),
                                subtitle = tr("Minta sidik jari / PIN setiap kali membuka PocketCare", "Require biometrics every time PocketCare opens"),
                                checked = state.biometricLockAppWide,
                                onCheckedChange = { onToggleBiometricAppWide(it) }
                            )
                            SecondaryActionButton(
                                text = tr("Kunci Sekarang (Tes Kunci)", "Lock Now (Test)"),
                                onClick = onLockNow,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3. OTOMASI Group (exact match to 10-pengaturan.webp!)
                EditorialEyebrow(text = tr("OTOMASI", "AUTOMATION"))
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = tr("Catat keuangan otomatis", "Auto expense tracking"),
                            subtitle = tr("Dari notifikasi e-wallet dan bank", "From e-wallet and bank notifications"),
                            checked = auto.financeListenerEnabled,
                            onCheckedChange = { onUpdateAutomation(auto.copy(financeListenerEnabled = it)) }
                        )
                        HorizontalDivider(color = colors.border)
                        SettingSwitchRow(
                            title = tr("Penjaga phishing", "Phishing guard"),
                            subtitle = tr("Pindai lampiran dan tautan chat", "Scan chat attachments and links"),
                            checked = auto.phishingGuardEnabled,
                            onCheckedChange = { onUpdateAutomation(auto.copy(phishingGuardEnabled = it)) }
                        )
                        HorizontalDivider(color = colors.border)
                        SettingSwitchRow(
                            title = tr("Offload ke Google Drive (Wi-Fi)", "Google Drive sync (Wi-Fi only)"),
                            subtitle = tr("Hemat kuota seluler saat sinkron", "Save mobile data when syncing"),
                            checked = auto.wifiOnlySync,
                            onCheckedChange = { onUpdateAutomation(auto.copy(wifiOnlySync = it)) }
                        )
                        HorizontalDivider(color = colors.border)
                        SettingSwitchRow(
                            title = tr("Pengingat RAM menipis", "Low RAM alert"),
                            subtitle = tr("Peringatkan saat RAM bebas < ${auto.lowRamThresholdMb} MB", "Alert when free RAM < ${auto.lowRamThresholdMb} MB"),
                            checked = auto.lowRamAlertEnabled,
                            onCheckedChange = { onUpdateAutomation(auto.copy(lowRamAlertEnabled = it)) }
                        )
                        HorizontalDivider(color = colors.border)
                        SettingSwitchRow(
                            title = tr("Ringkasan harian", "Daily reminder"),
                            subtitle = tr("Ingatkan pembersihan berkala", "Remind periodic storage cleanup"),
                            checked = auto.dailyCleanupReminder,
                            onCheckedChange = { onUpdateAutomation(auto.copy(dailyCleanupReminder = it)) }
                        )
                    }
                }

                // 4. IZIN Group (exact match to 10-pengaturan.webp with Aktif • / Belum aktif • pills!)
                EditorialEyebrow(text = tr("IZIN", "PERMISSIONS"))
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionRow(tr("Akses notifikasi", "Notification access"), state.permissions.notificationListener, onOpenNotificationAccess)
                        HorizontalDivider(color = colors.border)
                        PermissionRow(tr("Statistik penggunaan", "Usage statistics"), state.permissions.usageStatsAccess, onOpenUsageAccess)
                        HorizontalDivider(color = colors.border)
                        PermissionRow(tr("Aksesibilitas hibernasi", "Hibernate accessibility"), state.permissions.accessibilityHibernate, onOpenAccessibilitySettings)
                        HorizontalDivider(color = colors.border)
                        PermissionRow(tr("Mikrofon (Pita Suara)", "Microphone (Pita Voice)"), state.permissions.recordAudio, onRequestRecordAudio)
                        HorizontalDivider(color = colors.border)
                        PermissionRow(tr("Penyimpanan (Cleaner)", "Storage access"), state.permissions.storageAccess, onOpenStoragePermission)
                        HorizontalDivider(color = colors.border)
                        PermissionRow(tr("Notifikasi peringatan", "Alert notifications"), state.permissions.postNotifications, onRequestPostNotification)
                    }
                }

                // 5. Pita Voice, GAS Cloud, Linux Mint Agent & Auto-Updater (all 100% preserved!)
                EditorialEyebrow(text = tr("ASISTEN PITA & WIDGET", "PITA ASSISTANT & WIDGET"))
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Device ID: ${state.xiaozhiConfig.deviceId}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        SettingSwitchRow(
                            title = tr("Mode Hands-Free (Auto Dengar)", "Hands-Free Mode"),
                            subtitle = tr("Otomatis dengar lagi setelah Pita selesai bicara", "Auto-listen after Pita finishes speaking"),
                            checked = state.autoListenEnabled,
                            onCheckedChange = { onToggleAutoListen() }
                        )
                        SettingSwitchRow(
                            title = tr("Goyang HP untuk Bicara Pita", "Shake-to-Talk with Pita"),
                            subtitle = tr("Goyang HP 2x saat aplikasi terbuka untuk langsung bicara", "Shake phone twice while app is open to talk"),
                            checked = state.shakeToTalkEnabled,
                            onCheckedChange = { onToggleShakeToTalk() }
                        )
                        OutlinedTextField(value = xiaozhiOtaUrl, onValueChange = { xiaozhiOtaUrl = it }, label = { Text("Xiaozhi OTA URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(text = tr("Pasang Widget", "Pin Widget"), onClick = onPinWidget, modifier = Modifier.weight(1f))
                            PrimaryActionButton(
                                text = tr("Sambung", "Connect"),
                                onClick = {
                                    onSaveXiaozhiOtaUrl(xiaozhiOtaUrl)
                                    onDismiss()
                                    onConnectXiaozhi()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                EditorialEyebrow(text = "GOOGLE APPS SCRIPT CLOUD")
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = gasUrl, onValueChange = { gasUrl = it }, label = { Text("Web App URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = apiToken, onValueChange = { apiToken = it }, label = { Text("API Token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = deviceName, onValueChange = { deviceName = it }, label = { Text(tr("Nama Perangkat", "Device Name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        if (state.cloudTestMessage != null) {
                            Text(state.cloudTestMessage, style = MaterialTheme.typography.bodySmall, color = if (state.cloudTestOk == true) colors.success else colors.danger)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(text = if (state.isTestingCloud) "..." else tr("Tes Cloud", "Test Cloud"), enabled = !state.isTestingCloud, onClick = { onTestConnection(CloudConfig(gasUrl, apiToken, deviceName)) }, modifier = Modifier.weight(1f))
                            PrimaryActionButton(text = tr("Simpan", "Save"), onClick = { onSaveConfig(CloudConfig(gasUrl, apiToken, deviceName)) }, modifier = Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(
                                text = if (state.isSyncingCloud) "..." else tr("Sinkron Sheets", "Sync Sheets"),
                                enabled = !state.isSyncingCloud,
                                onClick = onSyncCloudNow,
                                modifier = Modifier.weight(1f)
                            )
                            SecondaryActionButton(
                                text = if (state.isSyncingCloud) "..." else tr("Pulihkan Cloud", "Restore Cloud"),
                                enabled = !state.isSyncingCloud,
                                onClick = onRestoreFromCloud,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = tr(
                                "Sinkron otomatis ke Sheets: Saldo Dompet (Wallets), Transaksi, Berat Badan, Makan, dan Catatan Pita.",
                                "Auto-syncs to Sheets: Wallet Balances, Transactions, Weights, Meals, and Pita Notes."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }

                EditorialEyebrow(text = "LAPTOP LINUX MINT")
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(value = linuxUrl, onValueChange = { linuxUrl = it }, label = { Text("Linux Agent URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = linuxToken, onValueChange = { linuxToken = it }, label = { Text("Linux Token") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        if (state.linuxTestMessage != null) {
                            Text(state.linuxTestMessage, style = MaterialTheme.typography.bodySmall, color = if (state.linuxTestOk == true) colors.success else colors.danger)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(text = if (state.isTestingLinux) "..." else tr("Tes Laptop", "Test Laptop"), enabled = !state.isTestingLinux, onClick = { onTestLinuxConnection(LinuxAgentConfig(linuxUrl, linuxToken)) }, modifier = Modifier.weight(1f))
                            PrimaryActionButton(text = tr("Simpan", "Save"), onClick = { onSaveLinuxConfig(LinuxAgentConfig(linuxUrl, linuxToken)) }, modifier = Modifier.weight(1f))
                        }
                    }
                }

                EditorialEyebrow(text = tr("PEMBARUAN APLIKASI", "APP UPDATES"))
                PocketCard(radius = 22.dp, padding = 16.dp) {
                    val cleanVer = AppUpdater.normalizeVersion(state.appVersionName)
                    val upd = state.availableUpdate
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = when {
                                state.isDownloadingUpdate -> tr("Mengunduh v${upd?.latestVersion.orEmpty()} (${state.updateDownloadProgress}%)...", "Downloading v${upd?.latestVersion.orEmpty()} (${state.updateDownloadProgress}%)...")
                                upd != null && upd.isNewer -> tr("Versi terpasang: v$cleanVer · Tersedia v${upd.latestVersion}", "Installed: v$cleanVer · Available v${upd.latestVersion}")
                                else -> tr("Versi terpasang: v$cleanVer (terbaru)", "Installed: v$cleanVer (up to date)")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SecondaryActionButton(text = if (state.isCheckingUpdate) "..." else tr("Cek Update", "Check Update"), enabled = !state.isCheckingUpdate && !state.isDownloadingUpdate, onClick = onCheckUpdate, modifier = Modifier.weight(1f))
                            if (upd != null && upd.isNewer) {
                                PrimaryActionButton(text = if (state.isDownloadingUpdate) "${state.updateDownloadProgress}%" else "Update v${upd.latestVersion}", enabled = !state.isDownloadingUpdate, onClick = onDownloadUpdate, modifier = Modifier.weight(1.2f))
                            }
                        }
                        TextButton(onClick = onReplayOnboarding, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Text(tr("Lihat Layar Pengenalan", "Replay Onboarding"), color = colors.textSecondary)
                        }
                    }
                }

                // Cute editorial footer (exact match to 10-pengaturan.webp!)
                Text(
                    text = tr(
                        "PocketCare v${AppUpdater.normalizeVersion(state.appVersionName)}, dibuat untuk\nHP kentang kesayangan",
                        "PocketCare v${AppUpdater.normalizeVersion(state.appVersionName)}, crafted for\nbeloved everyday phones"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniSegmentPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(if (selected) colors.accent else colors.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) colors.onAccent else colors.textSecondary
        )
    }
}

@Composable
private fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (granted) colors.successBg else colors.warningBg)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (granted) tr("Aktif •", "Active •") else tr("Belum aktif •", "Inactive •"),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (granted) colors.success else colors.warning
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(">", color = colors.textSecondary)
    }
}
