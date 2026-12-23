package com.gunturaa.pocketcare

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import kotlin.math.sqrt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.gunturaa.pocketcare.core.AppUpdater
import com.gunturaa.pocketcare.core.BiometricLockHelper
import com.gunturaa.pocketcare.core.NowPlayingState
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.ui.PocketCareViewModel
import com.gunturaa.pocketcare.ui.components.BiometricLockScreen
import com.gunturaa.pocketcare.ui.components.BrandDropletGlyph
import com.gunturaa.pocketcare.ui.components.CustomBackgroundLayer
import com.gunturaa.pocketcare.ui.components.MoonGlyph
import com.gunturaa.pocketcare.ui.components.StampKind
import com.gunturaa.pocketcare.ui.components.StatusTag
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.screens.ChatScreen
import com.gunturaa.pocketcare.ui.screens.DeviceHealthScreen
import com.gunturaa.pocketcare.ui.screens.FinanceScreen
import com.gunturaa.pocketcare.ui.screens.HomeScreen
import com.gunturaa.pocketcare.ui.screens.LaptopScreen
import com.gunturaa.pocketcare.ui.screens.MealScreen
import com.gunturaa.pocketcare.ui.screens.OnboardingScreen
import com.gunturaa.pocketcare.ui.screens.RamScreen
import com.gunturaa.pocketcare.ui.screens.SecurityScreen
import com.gunturaa.pocketcare.ui.screens.SettingsModal
import com.gunturaa.pocketcare.ui.screens.StorageScreen
import com.gunturaa.pocketcare.ui.theme.LocalAppLang
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.PocketCareTheme
import com.gunturaa.pocketcare.ui.theme.tr
import com.gunturaa.pocketcare.widget.XiaozhiWidgetProvider
import java.io.File

class MainActivity : FragmentActivity() {

    private val viewModel: PocketCareViewModel by viewModels()
    private var backgroundedAtMs: Long = 0L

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
        if (granted) {
            viewModel.quickTalkXiaozhi()
        } else {
            viewModel.showSnackbar("Izin mikrofon ditolak. Aktifkan Mikrofon di Info Aplikasi.")
            if (!shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
                try {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:$packageName")
                        }
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    private val filePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.sendFileUriToLaptop(uri)
        }
    }

    private val bgPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomBackgroundFromUri(uri)
        }
    }

    private var sensorManager: SensorManager? = null
    private var lastShakeEventMs: Long = 0L
    private var shakeCount: Int = 0
    private var lastShakeTriggerMs: Long = 0L

    private val shakeListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null || !viewModel.uiState.value.shakeToTalkEnabled) return
            val gx = event.values[0] / SensorManager.GRAVITY_EARTH
            val gy = event.values[1] / SensorManager.GRAVITY_EARTH
            val gz = event.values[2] / SensorManager.GRAVITY_EARTH
            val gForce = sqrt((gx * gx + gy * gy + gz * gz).toDouble())
            if (gForce > 2.35) {
                val now = System.currentTimeMillis()
                if (now - lastShakeTriggerMs < 2400L) return
                if (now - lastShakeEventMs > 900L) {
                    shakeCount = 0
                }
                lastShakeEventMs = now
                shakeCount += 1
                if (shakeCount >= 2) {
                    shakeCount = 0
                    lastShakeTriggerMs = now
                    quickTalkWithPermission()
                }
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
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

            LaunchedEffect(state.pendingInstallApkPath) {
                val apkPath = state.pendingInstallApkPath
                if (apkPath != null) {
                    viewModel.consumePendingInstallApk()
                    installDownloadedApk(File(apkPath))
                }
            }

            PocketCareTheme(
                darkTheme = state.isDarkTheme,
                themePreset = state.themePreset,
                appLanguage = state.appLanguage
            ) {
                val colors = LocalPocketColors.current
                val inSubScreen = state.showMealScreen || state.showLaptopScreen || state.showSecurityScreen || state.showHealthScreen

                if (state.showOnboarding) {
                    OnboardingScreen(onStart = { viewModel.completeOnboarding() })
                } else if (state.biometricLockEnabled && state.biometricLockAppWide && !state.isBiometricUnlocked) {
                    BiometricLockScreen(
                        userName = state.userName,
                        scopeLabel = "PocketCare",
                        avatarStyle = state.pitaStyle,
                        avatarColor = state.pitaColor,
                        autoPromptKey = "app_lock",
                        onRequestUnlock = {
                            triggerBiometricUnlock("Buka PocketCare", "Verifikasi sidik jari atau PIN HP")
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.bg)
                    ) {
                        if (state.customBgPath.isNotBlank()) {
                            CustomBackgroundLayer(
                                filePath = state.customBgPath,
                                opacity = state.customBgOpacity
                            )
                        } else if (colors.glowTop.alpha > 0f && !inSubScreen) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                colors.glowTop.copy(alpha = if (colors.isDark) 0.38f else 0.42f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                if (!inSubScreen) {
                                    EditorialTopBar(
                                        isDark = state.isDarkTheme,
                                        onToggleTheme = { viewModel.toggleTheme() },
                                        onOpenHealth = { viewModel.openHealthScreen(true) },
                                        onOpenSettings = { viewModel.openSettings(true) }
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().statusBarsPadding())
                                }
                            },
                            bottomBar = {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val np = state.nowPlaying
                                    if (np.isPlaying || np.isPaused || np.isLoading) {
                                        PersistentMusicBar(
                                            nowPlaying = np,
                                            onTogglePlayPause = { viewModel.toggleBackgroundMusic() },
                                            onCycleSleepTimer = { viewModel.cycleSleepTimer() },
                                            onStop = { viewModel.stopBackgroundMusic() }
                                        )
                                    }
                                    FloatingEditorialDock(
                                        selected = state.selectedTab,
                                        onSelect = { viewModel.selectTab(it) }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when {
                                    state.showMealScreen -> MealScreen(
                                        state = state,
                                        onBack = { viewModel.openMealScreen(false) },
                                        onSaveProfile = { viewModel.saveBulkingProfile(it) },
                                        onLogWeight = { viewModel.logWeight(it) },
                                        onShuffleMenu = { viewModel.shuffleMealPlan() },
                                        onLogMeal = { slotId, food, cal, pro, cost, alsoFin ->
                                            viewModel.logMeal(slotId, food, cal, pro, cost, alsoFin)
                                        },
                                        onDeleteMeal = { viewModel.deleteMeal(it) }
                                    )
                                    state.showLaptopScreen -> LaptopScreen(
                                        state = state,
                                        onBack = { viewModel.openLaptopScreen(false) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onTriggerLaptopAction = { action, extras ->
                                            viewModel.triggerLinuxAction(action, extras)
                                        },
                                        onPushClipboard = { viewModel.pushClipboardToLaptop() },
                                        onPullClipboard = { viewModel.pullClipboardFromLaptop() },
                                        onPickFileForLaptop = { filePickerLauncher.launch(arrayOf("*/*")) }
                                    )
                                    state.showSecurityScreen -> if (state.biometricLockEnabled && !state.isBiometricUnlocked) {
                                        BiometricLockScreen(
                                            userName = state.userName,
                                            scopeLabel = tr("Penjaga Keamanan", "Security Guard"),
                                            avatarStyle = state.pitaStyle,
                                            avatarColor = state.pitaColor,
                                            autoPromptKey = "sec_lock",
                                            onRequestUnlock = {
                                                triggerBiometricUnlock("Buka Penjaga Keamanan", "Verifikasi sidik jari atau PIN HP")
                                            },
                                            onBack = { viewModel.openSecurityScreen(false) }
                                        )
                                    } else {
                                        SecurityScreen(
                                            state = state,
                                            onBack = { viewModel.openSecurityScreen(false) },
                                            onOpenSettings = { viewModel.openSettings(true) },
                                            onUpdateAutomation = { viewModel.updateAutomationSettings(it) }
                                        )
                                    }
                                    state.showHealthScreen -> DeviceHealthScreen(
                                        state = state,
                                        onBack = { viewModel.openHealthScreen(false) },
                                        onOpenSettings = { viewModel.openSettings(true) },
                                        onOpenStorage = { viewModel.openDeviceTab(0, true) },
                                        onOpenRam = { viewModel.openDeviceTab(1, false) },
                                        onOpenSecurity = { viewModel.openSecurityScreen(true) }
                                    )
                                    else -> when (state.selectedTab) {
                                        AppTab.HOME -> HomeScreen(
                                            state = state,
                                            onQuickTalkXiaozhi = { quickTalkWithPermission() },
                                            onDisconnectXiaozhi = { viewModel.disconnectXiaozhi() },
                                            onToggleHideBalance = { viewModel.toggleHideBalance() },
                                            onOpenMealScreen = { viewModel.openMealScreen(true) },
                                            onOpenLaptopScreen = { viewModel.openLaptopScreen(true) },
                                            onOpenSecurityScreen = { viewModel.openSecurityScreen(true) },
                                            onOpenHealthScreen = { viewModel.openHealthScreen(true) },
                                            onOpenDeviceSubTab = { subTab, scan -> viewModel.openDeviceTab(subTab, scan) },
                                            onDownloadUpdate = { viewModel.downloadAndPrepareUpdate() },
                                            onOpenTab = { viewModel.selectTab(it) }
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
                                        AppTab.FINANCE -> if (state.biometricLockEnabled && !state.isBiometricUnlocked) {
                                            BiometricLockScreen(
                                                userName = state.userName,
                                                scopeLabel = tr("Dompet & Saldo", "Wallet & Balances"),
                                                avatarStyle = state.pitaStyle,
                                                avatarColor = state.pitaColor,
                                                autoPromptKey = "fin_lock",
                                                onRequestUnlock = {
                                                    triggerBiometricUnlock("Buka Dompet", "Verifikasi sidik jari atau PIN HP")
                                                }
                                            )
                                        } else {
                                            FinanceScreen(
                                                state = state,
                                                onToggleHideBalance = { viewModel.toggleHideBalance() },
                                                onOpenAddFinance = { viewModel.openAddFinance(true) },
                                                onDismissAddFinance = { viewModel.openAddFinance(false) },
                                                onSubmitManualFinance = { amt, dir, merchant, cat, accId ->
                                                    viewModel.addManualFinance(amt, dir, merchant, cat, accId)
                                                },
                                                onTransferWallets = { fromId, toId, amt ->
                                                    viewModel.transferBetweenWallets(fromId, toId, amt)
                                                },
                                                onUpdateWalletBalance = { accId, amt ->
                                                    viewModel.updateWalletBalance(accId, amt)
                                                },
                                                onSyncNow = { viewModel.syncCloudNow() },
                                                onExportMonthlyPdf = { viewModel.exportMonthlyPdf() },
                                                onOpenSecurity = { viewModel.openSecurityScreen(true) }
                                            )
                                        }
                                        AppTab.CHAT -> ChatScreen(
                                            state = state,
                                            onQuickTalk = { quickTalkWithPermission() },
                                            onConnectXiaozhi = { viewModel.connectXiaozhi() },
                                            onRefreshConnection = { viewModel.refreshXiaozhiConnection() },
                                            onDisconnectXiaozhi = { viewModel.disconnectXiaozhi() },
                                            onToggleAutoListen = { viewModel.toggleAutoListen() },
                                            onOpenXiaozhiConsole = { openExternalUrl("https://xiaozhi.me") },
                                            onSubmitPrompt = { viewModel.submitVoicePrompt(it) },
                                            onClearHistory = { viewModel.clearVoiceHistory() },
                                            onPinWidget = { pinXiaozhiWidget() },
                                            onOpenCleanup = { viewModel.openDeviceTab(0, true) },
                                            onHibernateTopApp = { pkg, name -> viewModel.launchHibernateForApp(pkg, name) }
                                        )
                                    }
                                }
                            }

                            if (state.showSettingsModal) {
                                SettingsModal(
                                    state = state,
                                    onDismiss = { viewModel.openSettings(false) },
                                    onToggleTheme = { viewModel.toggleTheme() },
                                    onSelectLanguage = { viewModel.setAppLanguage(it) },
                                    onSaveUserName = { viewModel.setUserName(it) },
                                    onSelectThemePreset = { viewModel.setThemePreset(it) },
                                    onSelectPitaStyle = { viewModel.setPitaStyle(it) },
                                    onSelectPitaColor = { viewModel.setPitaColor(it) },
                                    onPickCustomBackground = { bgPickerLauncher.launch(arrayOf("image/*")) },
                                    onClearCustomBackground = { viewModel.clearCustomBackground() },
                                    onChangeCustomBackgroundOpacity = { viewModel.setCustomBackgroundOpacity(it) },
                                    onToggleShakeToTalk = { viewModel.toggleShakeToTalk() },
                                    onRequestToggleBiometric = { wantEnable ->
                                        BiometricLockHelper.authenticate(
                                            activity = this@MainActivity,
                                            title = if (wantEnable) "Aktifkan Kunci Biometrik" else "Matikan Kunci Biometrik",
                                            subtitle = "Verifikasi sidik jari atau PIN HP untuk melanjutkan",
                                            onSuccess = { viewModel.setBiometricLockEnabled(wantEnable) },
                                            onError = { err -> viewModel.showSnackbar(err) }
                                        )
                                    },
                                    onToggleBiometricAppWide = { viewModel.setBiometricLockAppWide(it) },
                                    onLockNow = {
                                        viewModel.openSettings(false)
                                        viewModel.lockBiometricSession()
                                        if (!state.biometricLockAppWide) {
                                            viewModel.selectTab(AppTab.FINANCE)
                                        }
                                    },
                                    onUpdateAutomation = { viewModel.updateAutomationSettings(it) },
                                    onToggleAutoListen = { viewModel.toggleAutoListen() },
                                    onPinWidget = { pinXiaozhiWidget() },
                                    onSaveConfig = { viewModel.saveCloudConfig(it) },
                                    onTestConnection = { viewModel.testCloudConnection(it) },
                                    onSyncCloudNow = { viewModel.syncCloudNow() },
                                    onRestoreFromCloud = { viewModel.restoreFromCloud() },
                                    onSaveLinuxConfig = { viewModel.saveLinuxConfig(it) },
                                    onTestLinuxConnection = { viewModel.testLinuxConnection(it) },
                                    onSaveXiaozhiOtaUrl = { viewModel.saveXiaozhiOtaUrl(it) },
                                    onConnectXiaozhi = {
                                        viewModel.selectTab(AppTab.CHAT)
                                        viewModel.connectXiaozhi()
                                    },
                                    onOpenStoragePermission = { requestStoragePermission() },
                                    onOpenUsageAccess = { openSystemSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
                                    onOpenNotificationAccess = { openSystemSettings(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) },
                                    onOpenAccessibilitySettings = { openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                                    onRequestPostNotification = { requestPostNotificationPermission() },
                                    onRequestRecordAudio = { recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                                    onCheckUpdate = { viewModel.checkForUpdates(manual = true) },
                                    onDownloadUpdate = { viewModel.downloadAndPrepareUpdate() },
                                    onReplayOnboarding = { viewModel.openOnboarding() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onStart() {
        super.onStart()
        if (backgroundedAtMs > 0L && (System.currentTimeMillis() - backgroundedAtMs) > 5_000L) {
            viewModel.lockBiometricSession()
        }
        backgroundedAtMs = 0L
    }

    override fun onStop() {
        super.onStop()
        backgroundedAtMs = System.currentTimeMillis()
    }

    private fun triggerBiometricUnlock(title: String, subtitle: String) {
        BiometricLockHelper.authenticate(
            activity = this,
            title = title,
            subtitle = subtitle,
            onSuccess = { viewModel.markBiometricUnlocked() },
            onError = { err -> viewModel.showSnackbar(err) }
        )
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
        val sm = sensorManager ?: (getSystemService(Context.SENSOR_SERVICE) as? SensorManager).also { sensorManager = it }
        sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let { accel ->
            sm.registerListener(shakeListener, accel, SensorManager.SENSOR_DELAY_UI)
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager?.unregisterListener(shakeListener)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val target = intent.getStringExtra(EXTRA_OPEN_TAB)
        if (target == "VOICE" || target == "CHAT") {
            viewModel.selectTab(AppTab.CHAT)
        }
        if (intent.getBooleanExtra(EXTRA_REQUEST_MIC, false)) {
            quickTalkWithPermission()
        }
    }

    private fun quickTalkWithPermission() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.quickTalkXiaozhi()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun pinXiaozhiWidget() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(AppWidgetManager::class.java)
            if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
                val provider = ComponentName(this, XiaozhiWidgetProvider::class.java)
                val ok = mgr.requestPinAppWidget(provider, null, null)
                if (ok) {
                    viewModel.showSnackbar("Konfirmasi pemasangan Widget Pita di layar utama.")
                    return
                }
            }
        }
        viewModel.showSnackbar("Tekan lama layar utama HP > Widget > pilih Pita Suara.")
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    private fun installDownloadedApk(apkFile: File) {
        if (!apkFile.exists()) {
            viewModel.showSnackbar("File update tidak ditemukan.")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            viewModel.showSnackbar("Aktifkan izin 'Instal aplikasi tidak dikenal' untuk PocketCare, lalu ketuk Update lagi.")
            try {
                startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:$packageName")
                    )
                )
            } catch (_: Exception) {
            }
            return
        }
        try {
            startActivity(AppUpdater.createInstallIntent(this, apkFile))
        } catch (e: Exception) {
            viewModel.showSnackbar("Gagal membuka installer: ${e.message ?: "kesalahan sistem"}")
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
        const val EXTRA_REQUEST_MIC = "extra_request_mic"
    }
}

@Composable
private fun PersistentMusicBar(
    nowPlaying: NowPlayingState,
    onTogglePlayPause: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onStop: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF0E0E11))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (nowPlaying.isLoading) tr("Memuat musik...", "Loading music...") else nowPlaying.title.ifBlank { tr("Musik Pita", "Pita Music") },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        nowPlaying.isLoading -> tr("Menyiapkan audio latar belakang", "Preparing background audio")
                        nowPlaying.isPaused -> tr("Dijeda · Aktif di latar belakang", "Paused · Active in background")
                        nowPlaying.sleepTimerMinutes > 0 -> tr("Diputar · Mati dalam ${nowPlaying.sleepTimerMinutes}m", "Playing · Stops in ${nowPlaying.sleepTimerMinutes}m")
                        else -> tr("Sedang diputar · Tetap bunyi di Home", "Playing · Keeps playing on Home")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA09FA6),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!nowPlaying.isLoading) {
                StatusTag(
                    label = if (nowPlaying.sleepTimerMinutes > 0) "${nowPlaying.sleepTimerMinutes}m" else "Timer",
                    kind = if (nowPlaying.sleepTimerMinutes > 0) StampKind.WARNING else StampKind.NEUTRAL,
                    modifier = Modifier.clickable(onClick = onCycleSleepTimer)
                )
                StatusTag(
                    label = if (nowPlaying.isPaused) tr("Lanjut", "Play") else "Pause",
                    kind = StampKind.SUCCESS,
                    modifier = Modifier.clickable(onClick = onTogglePlayPause)
                )
            }
            StatusTag(
                label = "Stop",
                kind = StampKind.DANGER,
                modifier = Modifier.clickable(onClick = onStop)
            )
        }
    }
}

@Composable
private fun EditorialTopBar(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = LocalPocketColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = "PocketCare",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.6).sp,
                color = colors.textPrimary
            )
            BrandDropletGlyph(
                color = colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClick = onOpenHealth)
                    .semantics { contentDescription = "Device Health" },
                contentAlignment = Alignment.Center
            ) {
                Text("+", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClick = onToggleTheme)
                    .semantics { contentDescription = "Toggle theme" },
                contentAlignment = Alignment.Center
            ) {
                if (isDark) SunGlyph(color = colors.textPrimary)
                else MoonGlyph(color = colors.textPrimary, modifier = Modifier.size(16.dp))
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClick = onOpenSettings)
                    .semantics { contentDescription = "Settings" },
                contentAlignment = Alignment.Center
            ) {
                Text("···", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
            }
        }
    }
}

@Composable
private fun SunGlyph(color: Color) {
    Canvas(modifier = Modifier.size(17.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.095f, cap = StrokeCap.Round)
        drawCircle(color = color, radius = w * 0.21f, center = Offset(w * 0.5f, h * 0.5f), style = stroke)
        for (a in 0 until 8) {
            val rad = Math.toRadians(a * 45.0)
            val sx = w * 0.5f + (w * 0.31f * kotlin.math.cos(rad)).toFloat()
            val sy = h * 0.5f + (h * 0.31f * kotlin.math.sin(rad)).toFloat()
            val ex = w * 0.5f + (w * 0.42f * kotlin.math.cos(rad)).toFloat()
            val ey = h * 0.5f + (h * 0.42f * kotlin.math.sin(rad)).toFloat()
            drawLine(color, Offset(sx, sy), Offset(ex, ey), strokeWidth = w * 0.085f, cap = StrokeCap.Round)
        }
    }
}

@Composable
private fun FloatingEditorialDock(
    selected: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    val lang = LocalAppLang.current
    val dockBg = if (colors.isDark) Color(0xFF141418) else Color(0xFF0C0C0E)
    val dockBorder = if (colors.isDark) Color(0xFF282832) else Color.Transparent

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(dockBg)
                .border(1.dp, dockBorder, RoundedCornerShape(32.dp))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (tab in AppTab.entries) {
                val active = tab == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            TabGlyph(
                                tab = tab,
                                color = if (active) Color(0xFF0C0C0E) else Color(0xFF8C8C96),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = tab.labelFor(lang),
                            fontSize = 10.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) Color.White else Color(0xFF8C8C96),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
