package com.gunturaa.pocketcare.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import com.gunturaa.pocketcare.data.CloudConfig
import com.gunturaa.pocketcare.data.LinuxAgentConfig
import com.gunturaa.pocketcare.ui.PocketUiState
import com.gunturaa.pocketcare.ui.components.PrimaryActionButton
import com.gunturaa.pocketcare.ui.components.SecondaryActionButton
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors

@Composable
fun SettingsModal(
    state: PocketUiState,
    onDismiss: () -> Unit,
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
    onRequestRecordAudio: () -> Unit
) {
    val colors = LocalPocketColors.current
    var gasUrl by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.gasUrl) }
    var apiToken by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.apiToken) }
    var deviceName by remember(state.cloudConfig) { mutableStateOf(state.cloudConfig.deviceName) }

    var linuxUrl by remember(state.linuxConfig) { mutableStateOf(state.linuxConfig.agentUrl) }
    var linuxToken by remember(state.linuxConfig) { mutableStateOf(state.linuxConfig.token) }

    var xiaozhiOtaUrl by remember(state.xiaozhiConfig) { mutableStateOf(state.xiaozhiConfig.otaUrl) }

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

                Text("Xiaozhi AI (Tanpa ESP32)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                Text(
                    text = "Device ID: ${state.xiaozhiConfig.deviceId}",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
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
                        text = "Simpan URL",
                        onClick = { onSaveXiaozhiOtaUrl(xiaozhiOtaUrl) },
                        modifier = Modifier.weight(1f)
                    )
                    PrimaryActionButton(
                        text = "Cek & Sambung",
                        onClick = {
                            onSaveXiaozhiOtaUrl(xiaozhiOtaUrl)
                            onDismiss()
                            onConnectXiaozhi()
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.border)
                Spacer(Modifier.height(2.dp))

                Text("Google Apps Script Cloud", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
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

                Text("Kontrol Laptop Linux Mint", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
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

                Text("Izin Sistem Android", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                PermissionRow("Mikrofon (Xiaozhi Suara)", state.permissions.recordAudio, onRequestRecordAudio)
                PermissionRow("Akses Penyimpanan (Cleaner & Offload)", state.permissions.storageAccess, onOpenStoragePermission)
                PermissionRow("Akses Penggunaan (RAM Guard)", state.permissions.usageStatsAccess, onOpenUsageAccess)
                PermissionRow("Akses Notifikasi (Finance & Phishing)", state.permissions.notificationListener, onOpenNotificationAccess)
                PermissionRow("Aksesibilitas (Auto-Hibernate)", state.permissions.accessibilityHibernate, onOpenAccessibilitySettings)
                PermissionRow("Notifikasi Peringatan", state.permissions.postNotifications, onRequestPostNotification)
            }
        }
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
