package com.gunturaa.pocketcare

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.ui.PocketCareViewModel
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.components.XiaozhiMascot
import com.gunturaa.pocketcare.ui.screens.AutoScreen
import com.gunturaa.pocketcare.ui.screens.HomeScreen
import com.gunturaa.pocketcare.ui.screens.RamScreen
import com.gunturaa.pocketcare.ui.screens.SettingsModal
import com.gunturaa.pocketcare.ui.screens.StorageScreen
import com.gunturaa.pocketcare.ui.screens.VoiceScreen
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.PocketCareTheme

class MainActivity : ComponentActivity() {

    private val viewModel: PocketCareViewModel by viewModels()

    private val legacyStoragePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshAll()
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAll()
    }

    private val recordAudioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshAll()
        if (granted) viewModel.startXiaozhiListening()
    }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.sendFileUriToLaptop(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleLaunchIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.snackbarMessage) {
                val msg = state.snackbarMessage
                if (msg != null) {
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearSnackbar()
                }
            }

            PocketCareTheme(darkTheme = state.isDarkTheme) {
                val colors = LocalPocketColors.current
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = colors.bg,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        EditorialTopBar(
                            isDark = state.isDarkTheme,
                            xiaozhiState = state.xiaozhiState,
                            xiaozhiEmotion = state.xiaozhiEmotion,
                            onOpenXiaozhi = { viewModel.selectTab(AppTab.VOICE) },
                            onToggleTheme = { viewModel.toggleTheme() },
                            onOpenSettings = { viewModel.openSettings(true) }
                        )
                    },
                    bottomBar = {
                        EditorialBottomBar(
                            selected = state.selectedTab,
                            onSelect = { viewModel.selectTab(it) }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (state.selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                onStartScan = { viewModel.runStorageScan() },
                                onOpenTab = { viewModel.selectTab(it) },
                                onSyncNow = { viewModel.syncCloudNow() },
                                onOpenSettings = { viewModel.openSettings(true) },
                                onRefreshTelemetry = { viewModel.refreshAll() }
                            )
                            AppTab.STORAGE -> StorageScreen(
                                state = state,
                                onRunScan = { viewModel.runStorageScan() },
                                onSelectCategory = { viewModel.selectStorageCategory(it) },
                                onToggleFile = { viewModel.toggleFileSelection(it) },
                                onDeleteSelected = { viewModel.deleteSelectedFiles() },
                                onOffloadSelected = { deleteLocal -> viewModel.offloadSelectedToDrive(deleteLocal) },
                                onRequestStoragePermission = { requestStoragePermission() },
                                onOpenSystemStorageSettings = { openSystemSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) }
                            )
                            AppTab.RAM -> RamScreen(
                                state = state,
                                onRefreshRam = { viewModel.refreshRecentApps() },
                                onHibernateApp = { pkg, name -> viewModel.launchHibernateForApp(pkg, name) },
                                onSetLowRamThreshold = { mb ->
                                    viewModel.updateAutomationSettings(state.automation.copy(lowRamThresholdMb = mb))
                                },
                                onOpenUsageAccess = { openSystemSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
                                onOpenAccessibilitySettings = { openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                            )
                            AppTab.AUTO -> AutoScreen(
                                state = state,
                                onUpdateSettings = { viewModel.updateAutomationSettings(it) },
                                onOpenNotificationAccess = { openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                                onOpenAddFinance = { viewModel.openAddFinance(true) },
                                onDismissAddFinance = { viewModel.openAddFinance(false) },
                                onSubmitManualFinance = { amt, dir, merchant, cat ->
                                    viewModel.addManualFinance(amt, dir, merchant, cat)
                                },
                                onSyncNow = { viewModel.syncCloudNow() },
                                onExportMonthlyPdf = { viewModel.exportMonthlyPdf() },
                                onPushClipboard = { viewModel.pushClipboardToLaptop() },
                                onPullClipboard = { viewModel.pullClipboardFromLaptop() },
                                onPickFileForLaptop = { filePickerLauncher.launch(arrayOf("*/*")) },
                                onTriggerLaptopAction = { viewModel.triggerLinuxAction(it) }
                            )
                            AppTab.VOICE -> VoiceScreen(
                                state = state,
                                onConnectXiaozhi = { viewModel.connectXiaozhi() },
                                onDisconnectXiaozhi = { viewModel.disconnectXiaozhi() },
                                onStartListening = { startXiaozhiMicWithPermission() },
                                onStopListening = { viewModel.stopXiaozhiListening() },
                                onAbortSpeaking = { viewModel.abortXiaozhiSpeaking() },
                                onToggleAutoListen = { viewModel.toggleAutoListen() },
                                onOpenXiaozhiConsole = { openExternalUrl("https://xiaozhi.me") },
                                onSubmitPrompt = { viewModel.submitVoicePrompt(it) },
                                onClearHistory = { viewModel.clearVoiceHistory() },
                                onOpenSettings = { viewModel.openSettings(true) }
                            )
                        }
                    }

                    if (state.showSettingsModal) {
                        SettingsModal(
                            state = state,
                            onDismiss = { viewModel.openSettings(false) },
                            onSaveConfig = { viewModel.saveCloudConfig(it) },
                            onTestConnection = { viewModel.testCloudConnection(it) },
                            onSaveLinuxConfig = { viewModel.saveLinuxConfig(it) },
                            onTestLinuxConnection = { viewModel.testLinuxConnection(it) },
                            onSaveXiaozhiOtaUrl = { viewModel.saveXiaozhiOtaUrl(it) },
                            onConnectXiaozhi = {
                                viewModel.selectTab(AppTab.VOICE)
                                viewModel.connectXiaozhi()
                            },
                            onOpenStoragePermission = { requestStoragePermission() },
                            onOpenUsageAccess = { openSystemSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
                            onOpenNotificationAccess = { openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                            onOpenAccessibilitySettings = { openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                            onRequestPostNotification = { requestPostNotificationPermission() },
                            onRequestRecordAudio = { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val target = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return
        if (target == "VOICE") {
            viewModel.selectTab(AppTab.VOICE)
        }
    }

    private fun startXiaozhiMicWithPermission() {
        if (viewModel.uiState.value.permissions.recordAudio) {
            viewModel.startXiaozhiListening()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            } catch (_: Exception) {
                openSystemSettings(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
            }
        } else {
            legacyStoragePermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    private fun requestPostNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openSystemSettings(action: String) {
        try {
            startActivity(Intent(action))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
    }
}

@Composable
private fun EditorialTopBar(
    isDark: Boolean,
    xiaozhiState: XiaozhiState,
    xiaozhiEmotion: String,
    onOpenXiaozhi: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "PocketCare",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Signature Hilo-inspired Xiaozhi character pill button in top bar
                Row(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.accent)
                        .clickable(onClick = onOpenXiaozhi)
                        .semantics { contentDescription = "Buka asisten suara Xiaozhi" }
                        .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    XiaozhiMascot(
                        state = xiaozhiState,
                        emotion = xiaozhiEmotion,
                        size = 24.dp,
                        inverted = true
                    )
                    Text(
                        text = "Xiaozhi",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onAccent
                    )
                }

                HeaderSoftPill(
                    label = if (isDark) "Terang" else "Gelap",
                    contentDesc = "Ubah mode terang dan gelap",
                    onClick = onToggleTheme
                )
                HeaderSoftPill(
                    label = "Atur",
                    contentDesc = "Buka pengaturan",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun HeaderSoftPill(
    label: String,
    contentDesc: String,
    onClick: () -> Unit
) {
    val colors = LocalPocketColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceVariant)
            .border(1.dp, colors.border, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary
        )
    }
}

@Composable
private fun EditorialBottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
    ) {
        HorizontalDivider(color = colors.border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (tab in AppTab.entries) {
                val active = tab == selected
                val fg = if (active) colors.textPrimary else colors.textSecondary
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) colors.surfaceVariant else colors.surface)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TabGlyph(tab = tab, color = fg)
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = fg,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
