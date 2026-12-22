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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.ui.PocketCareViewModel
import com.gunturaa.pocketcare.ui.components.MonogramBadge
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.screens.AutoScreen
import com.gunturaa.pocketcare.ui.screens.HomeScreen
import com.gunturaa.pocketcare.ui.screens.RamScreen
import com.gunturaa.pocketcare.ui.screens.SettingsModal
import com.gunturaa.pocketcare.ui.screens.StorageScreen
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                        PocketTopBar(
                            isDark = state.isDarkTheme,
                            onToggleTheme = { viewModel.toggleTheme() },
                            onOpenSettings = { viewModel.openSettings(true) }
                        )
                    },
                    bottomBar = {
                        PocketBottomBar(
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
                                onSyncNow = { viewModel.syncCloudNow() }
                            )
                        }
                    }

                    if (state.showSettingsModal) {
                        SettingsModal(
                            state = state,
                            onDismiss = { viewModel.openSettings(false) },
                            onSaveConfig = { viewModel.saveCloudConfig(it) },
                            onTestConnection = { viewModel.testCloudConnection(it) },
                            onOpenStoragePermission = { requestStoragePermission() },
                            onOpenUsageAccess = { openSystemSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
                            onOpenNotificationAccess = { openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                            onOpenAccessibilitySettings = { openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                            onRequestPostNotification = { requestPostNotificationPermission() }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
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
}

@Composable
private fun PocketTopBar(
    isDark: Boolean,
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MonogramBadge()
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "PocketCare",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Otomasi & Perawatan 3/32",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderPillAction(
                    label = if (isDark) "Terang" else "Gelap",
                    contentDesc = "Ubah tema aplikasi",
                    onClick = onToggleTheme
                )
                HeaderPillAction(
                    label = "Cloud",
                    contentDesc = "Buka pengaturan cloud dan izin",
                    onClick = onOpenSettings
                )
            }
        }
        HorizontalDivider(color = colors.border, thickness = 1.dp)
    }
}

@Composable
private fun HeaderPillAction(
    label: String,
    contentDesc: String,
    onClick: () -> Unit
) {
    val colors = LocalPocketColors.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .semantics { contentDescription = contentDesc }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary
            )
        }
    }
}

@Composable
private fun PocketBottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    Surface(
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            for (tab in AppTab.entries) {
                val active = tab == selected
                val tint = if (active) colors.accent else colors.textSecondary
                val activeFillAlpha = if (colors.isDark) 0.14f else 0.10f
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) colors.accent.copy(alpha = activeFillAlpha) else colors.surface)
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    TabGlyph(tab = tab, color = tint)
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                        color = tint
                    )
                }
            }
        }
    }
}
