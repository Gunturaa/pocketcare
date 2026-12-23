package com.gunturaa.pocketcare.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.util.Base64
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gunturaa.pocketcare.core.AndroidUtilityController
import com.gunturaa.pocketcare.core.AppUpdateInfo
import com.gunturaa.pocketcare.core.AppUpdater
import com.gunturaa.pocketcare.core.BackgroundMusicPlayer
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.DeviceMonitor
import com.gunturaa.pocketcare.core.GasClient
import com.gunturaa.pocketcare.core.LinuxAgentClient
import com.gunturaa.pocketcare.core.NowPlayingState
import com.gunturaa.pocketcare.core.StorageScanner
import com.gunturaa.pocketcare.core.WalletBalanceCalculator
import com.gunturaa.pocketcare.core.XiaozhiSessionManager
import com.gunturaa.pocketcare.data.ActivityLogEntry
import com.gunturaa.pocketcare.data.AppLanguage
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.AppThemePreset
import com.gunturaa.pocketcare.data.AutomationSettings
import com.gunturaa.pocketcare.data.BackgroundAppInfo
import com.gunturaa.pocketcare.data.BulkingProfile
import com.gunturaa.pocketcare.data.CloudConfig
import com.gunturaa.pocketcare.data.DeviceTelemetry
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.LinuxAgentConfig
import com.gunturaa.pocketcare.data.MealEntry
import com.gunturaa.pocketcare.data.PermissionStatus
import com.gunturaa.pocketcare.data.PitaAvatarColor
import com.gunturaa.pocketcare.data.PitaAvatarStyle
import com.gunturaa.pocketcare.data.PocketCareDb
import com.gunturaa.pocketcare.data.PocketCarePrefs
import com.gunturaa.pocketcare.data.SecurityAlert
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.data.StorageScanResult
import com.gunturaa.pocketcare.data.VoiceMessage
import com.gunturaa.pocketcare.data.WalletAccount
import com.gunturaa.pocketcare.data.WalletCatalog
import com.gunturaa.pocketcare.data.WeightLogEntry
import com.gunturaa.pocketcare.data.XiaozhiConfig
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.service.HibernateSession
import com.gunturaa.pocketcare.worker.CloudSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class PocketUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val deviceSubTab: Int = 0,
    val isDarkTheme: Boolean = false,
    val themePreset: AppThemePreset = AppThemePreset.MONOKROM,
    val appLanguage: AppLanguage = AppLanguage.ID,
    val hideBalance: Boolean = false,
    val userName: String = "Guntur",
    val pitaStyle: PitaAvatarStyle = PitaAvatarStyle.DROPLET,
    val pitaColor: PitaAvatarColor = PitaAvatarColor.AUTO,
    val customBgPath: String = "",
    val customBgOpacity: Float = 0.45f,
    val shakeToTalkEnabled: Boolean = true,
    val biometricLockEnabled: Boolean = false,
    val biometricLockAppWide: Boolean = false,
    val isBiometricUnlocked: Boolean = false,
    val nowPlaying: NowPlayingState = NowPlayingState(),
    val telemetry: DeviceTelemetry? = null,
    val permissions: PermissionStatus = PermissionStatus(false, false, false, false, false, false),
    val cloudConfig: CloudConfig = CloudConfig("", "", "Android"),
    val automation: AutomationSettings = AutomationSettings(true, true, true, 450, false, true),
    val freedBytesTotal: Long = 0L,
    val pendingSyncCount: Int = 0,
    val activityLogs: List<ActivityLogEntry> = emptyList(),
    val isScanningStorage: Boolean = false,
    val storageError: String? = null,
    val scanResult: StorageScanResult? = null,
    val selectedCategory: StorageCategory? = null,
    val selectedFilePaths: Set<String> = emptySet(),
    val isOffloading: Boolean = false,
    val isLoadingApps: Boolean = false,
    val recentApps: List<BackgroundAppInfo> = emptyList(),
    val financeEntries: List<FinanceEntry> = emptyList(),
    val walletAccounts: List<WalletAccount> = emptyList(),
    val securityAlerts: List<SecurityAlert> = emptyList(),
    val isSyncingCloud: Boolean = false,
    val isTestingCloud: Boolean = false,
    val cloudTestMessage: String? = null,
    val cloudTestOk: Boolean? = null,
    val linuxConfig: LinuxAgentConfig = LinuxAgentConfig("", ""),
    val isTestingLinux: Boolean = false,
    val isRunningLinuxAction: Boolean = false,
    val linuxTestMessage: String? = null,
    val linuxTestOk: Boolean? = null,
    val xiaozhiConfig: XiaozhiConfig = XiaozhiConfig(PocketCarePrefs.DEFAULT_XIAOZHI_OTA, "", "", "", ""),
    val xiaozhiState: XiaozhiState = XiaozhiState.DISCONNECTED,
    val xiaozhiEmotion: String = "",
    val autoListenEnabled: Boolean = false,
    val xiaozhiActivationCode: String? = null,
    val xiaozhiActivationMessage: String? = null,
    val xiaozhiError: String? = null,
    val voiceMessages: List<VoiceMessage> = emptyList(),
    val isVoiceProcessing: Boolean = false,
    val showSettingsModal: Boolean = false,
    val showAddFinanceModal: Boolean = false,
    val showMealScreen: Boolean = false,
    val showLaptopScreen: Boolean = false,
    val showSecurityScreen: Boolean = false,
    val showHealthScreen: Boolean = false,
    val showOnboarding: Boolean = false,
    val bulkingProfile: BulkingProfile = BulkingProfile(),
    val todayMeals: List<MealEntry> = emptyList(),
    val weightLogs: List<WeightLogEntry> = emptyList(),
    val appVersionName: String = "2.2.0",
    val availableUpdate: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Int = 0,
    val pendingInstallApkPath: String? = null,
    val snackbarMessage: String? = null
)

class PocketCareViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PocketCarePrefs(application)
    private val db = PocketCareDb(application)
    private val monitor = DeviceMonitor(application)
    private val scanner = StorageScanner()
    private val gasClient = GasClient()
    private val linuxClient = LinuxAgentClient()

    private val _uiState = MutableStateFlow(
        PocketUiState(
            isDarkTheme = prefs.isDarkTheme,
            themePreset = prefs.themePreset,
            appLanguage = prefs.appLanguage,
            hideBalance = prefs.hideBalance,
            userName = prefs.userName,
            pitaStyle = prefs.pitaStyle,
            pitaColor = prefs.pitaColor,
            customBgPath = prefs.customBgPath,
            customBgOpacity = prefs.customBgOpacity,
            shakeToTalkEnabled = prefs.shakeToTalkEnabled,
            biometricLockEnabled = prefs.biometricLockEnabled,
            biometricLockAppWide = prefs.biometricLockAppWide,
            isBiometricUnlocked = !prefs.biometricLockEnabled,
            cloudConfig = prefs.getCloudConfig(),
            linuxConfig = prefs.getLinuxAgentConfig(),
            xiaozhiConfig = prefs.getXiaozhiConfig(),
            automation = prefs.getAutomationSettings(),
            freedBytesTotal = prefs.getFreedBytesTotal(),
            appVersionName = readInstalledVersionName(application),
            showOnboarding = !prefs.onboardingCompleted
        )
    )
    val uiState: StateFlow<PocketUiState> = _uiState.asStateFlow()

    init {
        XiaozhiSessionManager.ensureInitialized(application)
        XiaozhiSessionManager.onDataChanged = { refreshAll() }
        viewModelScope.launch {
            BackgroundMusicPlayer.nowPlaying.collect { np ->
                _uiState.update { it.copy(nowPlaying = np) }
            }
        }
        viewModelScope.launch {
            XiaozhiSessionManager.snapshot.collect { snap ->
                _uiState.update { prev ->
                    val newErr = snap.error
                    val showErrToast = newErr != null && newErr != prev.xiaozhiError
                    prev.copy(
                        xiaozhiConfig = snap.config,
                        xiaozhiState = snap.state,
                        xiaozhiEmotion = snap.emotion,
                        autoListenEnabled = snap.autoListenEnabled,
                        xiaozhiActivationCode = snap.activationCode,
                        xiaozhiActivationMessage = snap.activationMessage,
                        xiaozhiError = newErr,
                        voiceMessages = snap.messages,
                        isVoiceProcessing = snap.isProcessing,
                        snackbarMessage = if (showErrToast) newErr else prev.snackbarMessage
                    )
                }
            }
        }
        refreshAll()
        checkForUpdates(manual = false)
    }

    private fun readInstalledVersionName(app: Application): String {
        return try {
            val pInfo = app.packageManager.getPackageInfo(app.packageName, 0)
            pInfo.versionName ?: "2.2.0"
        } catch (_: Exception) {
            "2.2.0"
        }
    }

    fun checkForUpdates(manual: Boolean = true) {
        if (_uiState.value.isCheckingUpdate || _uiState.value.isDownloadingUpdate) return
        val app = getApplication<Application>()
        val currentVersion = _uiState.value.appVersionName
        val isDebugBuild = app.packageName.endsWith(".debug")

        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            val info = withContext(Dispatchers.IO) {
                AppUpdater.checkLatestRelease(currentVersion, isDebugBuild)
            }
            _uiState.update { prev ->
                val msg = when {
                    !manual -> prev.snackbarMessage
                    info == null -> "Gagal memeriksa update. Pastikan internet aktif."
                    info.isNewer -> "Update v${info.latestVersion} tersedia!"
                    else -> "PocketCare sudah versi terbaru (v${AppUpdater.normalizeVersion(currentVersion)})."
                }
                prev.copy(
                    isCheckingUpdate = false,
                    availableUpdate = info,
                    snackbarMessage = msg
                )
            }
        }
    }

    fun downloadAndPrepareUpdate() {
        val info = _uiState.value.availableUpdate ?: return
        if (_uiState.value.isDownloadingUpdate) return
        val app = getApplication<Application>()

        viewModelScope.launch {
            _uiState.update { it.copy(isDownloadingUpdate = true, updateDownloadProgress = 0) }
            val apkFile = withContext(Dispatchers.IO) {
                AppUpdater.downloadApk(app, info.apkUrl, info.apkName) { pct ->
                    _uiState.update { it.copy(updateDownloadProgress = pct) }
                }
            }
            if (apkFile != null) {
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 100,
                        pendingInstallApkPath = apkFile.absolutePath
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isDownloadingUpdate = false,
                        snackbarMessage = "Gagal mengunduh file update. Coba lagi."
                    )
                }
            }
        }
    }

    fun consumePendingInstallApk() {
        _uiState.update { it.copy(pendingInstallApkPath = null) }
    }

    override fun onCleared() {
        XiaozhiSessionManager.onDataChanged = null
        super.onCleared()
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            val telemetry = withContext(Dispatchers.IO) { monitor.readTelemetry() }
            val perms = withContext(Dispatchers.IO) { monitor.checkPermissions() }
            val logs = withContext(Dispatchers.IO) { db.listActivityLogs(20) }
            val finance = withContext(Dispatchers.IO) { db.listFinance(200) }
            val wallets = withContext(Dispatchers.IO) { computeWallets(finance) }
            val alerts = withContext(Dispatchers.IO) { db.listSecurityAlerts(20) }
            val pending = withContext(Dispatchers.IO) { db.pendingSyncCount() }
            val todayDate = ByteFormatter.formatIsoNow().substring(0, 10)
            val meals = withContext(Dispatchers.IO) { db.listMealsForDate(todayDate) }
            val weights = withContext(Dispatchers.IO) { db.listWeightLogs(14) }
            val bulkProfile = prefs.getBulkingProfile()

            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    permissions = perms,
                    activityLogs = logs,
                    financeEntries = finance,
                    walletAccounts = wallets,
                    securityAlerts = alerts,
                    pendingSyncCount = pending,
                    bulkingProfile = bulkProfile,
                    todayMeals = meals,
                    weightLogs = weights,
                    freedBytesTotal = prefs.getFreedBytesTotal()
                )
            }
            if (perms.usageStatsAccess) {
                refreshRecentApps()
            }
        }
    }

    private fun computeWallets(entries: List<FinanceEntry>): List<WalletAccount> =
        WalletBalanceCalculator.compute(prefs, entries)

    fun updateWalletBalance(accountId: String, amount: Long) {
        val iso = ByteFormatter.formatIsoNow()
        prefs.setWalletBaseBalance(accountId, amount, iso)
        CloudSyncWorker.enqueueImmediate(getApplication(), _uiState.value.automation.wifiOnlySync)
        _uiState.update {
            it.copy(snackbarMessage = "Saldo ${WalletCatalog.displayName(accountId)} diperbarui & disinkronkan ke Sheets.")
        }
        refreshAll()
    }

    fun selectTab(tab: AppTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                showMealScreen = false,
                showLaptopScreen = false,
                showSecurityScreen = false,
                showHealthScreen = false
            )
        }
        if (tab == AppTab.RAM) {
            refreshRecentApps()
        }
    }

    fun openDeviceTab(subTab: Int, triggerScan: Boolean = false) {
        val target = if (subTab == 1) AppTab.RAM else AppTab.STORAGE
        _uiState.update {
            it.copy(
                selectedTab = target,
                deviceSubTab = subTab.coerceIn(0, 1),
                showMealScreen = false,
                showLaptopScreen = false,
                showSecurityScreen = false,
                showHealthScreen = false
            )
        }
        if (target == AppTab.RAM) {
            refreshRecentApps()
        } else if (triggerScan) {
            runStorageScan()
        }
    }

    fun openMealScreen(show: Boolean) {
        _uiState.update {
            it.copy(
                showMealScreen = show,
                showLaptopScreen = false,
                showSecurityScreen = false,
                showHealthScreen = false
            )
        }
    }

    fun openLaptopScreen(show: Boolean) {
        _uiState.update {
            it.copy(
                showLaptopScreen = show,
                showMealScreen = false,
                showSecurityScreen = false,
                showHealthScreen = false
            )
        }
    }

    fun openSecurityScreen(show: Boolean) {
        _uiState.update {
            it.copy(
                showSecurityScreen = show,
                showMealScreen = false,
                showLaptopScreen = false,
                showHealthScreen = false
            )
        }
    }

    fun openHealthScreen(show: Boolean) {
        _uiState.update {
            it.copy(
                showHealthScreen = show,
                showMealScreen = false,
                showLaptopScreen = false,
                showSecurityScreen = false
            )
        }
        if (show) refreshAll()
    }

    fun completeOnboarding() {
        prefs.onboardingCompleted = true
        _uiState.update { it.copy(showOnboarding = false) }
    }

    fun openOnboarding() {
        _uiState.update { it.copy(showOnboarding = true, showSettingsModal = false) }
    }

    fun refreshXiaozhiConnection() {
        XiaozhiSessionManager.forceReconnect(getApplication())
        _uiState.update { it.copy(snackbarMessage = "Menyegarkan koneksi Pita...") }
    }

    fun toggleShakeToTalk() {
        val next = !prefs.shakeToTalkEnabled
        prefs.shakeToTalkEnabled = next
        _uiState.update {
            it.copy(
                shakeToTalkEnabled = next,
                snackbarMessage = if (next) "Goyang HP untuk bicara Pita aktif." else "Goyang HP dimatikan."
            )
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        prefs.biometricLockEnabled = enabled
        _uiState.update {
            it.copy(
                biometricLockEnabled = enabled,
                isBiometricUnlocked = true,
                snackbarMessage = if (enabled) "Kunci sidik jari / PIN diaktifkan." else "Kunci biometrik dimatikan."
            )
        }
    }

    fun setBiometricLockAppWide(appWide: Boolean) {
        prefs.biometricLockAppWide = appWide
        _uiState.update {
            it.copy(
                biometricLockAppWide = appWide,
                snackbarMessage = if (appWide) "Seluruh aplikasi dikunci saat dibuka." else "Kunci biometrik hanya untuk Dompet & Keamanan."
            )
        }
    }

    fun markBiometricUnlocked() {
        _uiState.update { it.copy(isBiometricUnlocked = true) }
    }

    fun lockBiometricSession() {
        if (prefs.biometricLockEnabled) {
            _uiState.update { it.copy(isBiometricUnlocked = false) }
        }
    }

    fun setCustomBackgroundOpacity(opacity: Float) {
        val clamped = opacity.coerceIn(0.15f, 0.85f)
        prefs.customBgOpacity = clamped
        _uiState.update { it.copy(customBgOpacity = clamped) }
    }

    fun clearCustomBackground() {
        val old = prefs.customBgPath
        if (old.isNotBlank()) {
            try { File(old).delete() } catch (_: Exception) {}
        }
        prefs.customBgPath = ""
        _uiState.update { it.copy(customBgPath = "", snackbarMessage = "Background kustom dihapus.") }
    }

    fun setCustomBackgroundFromUri(uri: Uri) {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val resultPath = withContext(Dispatchers.IO) {
                try {
                    val mime = ctx.contentResolver.getType(uri).orEmpty().lowercase()
                    val ext = when {
                        mime.contains("gif") -> "gif"
                        mime.contains("webp") -> "webp"
                        mime.contains("png") -> "png"
                        else -> "jpg"
                    }
                    // Clean up old custom background files
                    ctx.filesDir.listFiles()?.filter { it.name.startsWith("custom_bg_") }?.forEach {
                        try { it.delete() } catch (_: Exception) {}
                    }
                    val dest = File(ctx.filesDir, "custom_bg_${System.currentTimeMillis()}.$ext")
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (dest.exists() && dest.length() > 0L) dest.absolutePath else null
                } catch (_: Exception) {
                    null
                }
            }
            if (resultPath != null) {
                prefs.customBgPath = resultPath
                _uiState.update {
                    it.copy(
                        customBgPath = resultPath,
                        snackbarMessage = "Background kustom diterapkan."
                    )
                }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Gagal memuat gambar/GIF.") }
            }
        }
    }

    fun saveBulkingProfile(profile: BulkingProfile) {
        prefs.saveBulkingProfile(profile)
        _uiState.update {
            it.copy(
                bulkingProfile = prefs.getBulkingProfile(),
                snackbarMessage = "Target makan & BB diperbarui."
            )
        }
    }

    fun shuffleMealPlan() {
        val current = prefs.getBulkingProfile()
        val next = current.copy(menuVariant = (current.menuVariant + 1) % 3)
        prefs.saveBulkingProfile(next)
        _uiState.update { it.copy(bulkingProfile = next) }
    }

    fun logMeal(
        slotId: String,
        foodName: String,
        calories: Int,
        proteinG: Int,
        costRp: Long,
        alsoLogFinance: Boolean
    ) {
        viewModelScope.launch {
            val iso = ByteFormatter.formatIsoNow()
            val dateIso = iso.substring(0, 10)
            withContext(Dispatchers.IO) {
                db.insertMeal(
                    MealEntry(
                        id = UUID.randomUUID().toString(),
                        dateIso = dateIso,
                        timestamp = iso,
                        slotId = slotId,
                        foodName = foodName,
                        calories = calories,
                        proteinG = proteinG,
                        costRp = costRp
                    )
                )
                db.logActivity(iso, "Makan", foodName, "$calories kkal · ${proteinG}g protein")
            }
            if (alsoLogFinance && costRp > 0L) {
                addManualFinance(costRp, "OUT", foodName, "Makan & Minum", "TUNAI")
            } else {
                CloudSyncWorker.enqueueImmediate(getApplication(), _uiState.value.automation.wifiOnlySync)
                _uiState.update { it.copy(snackbarMessage = "+$calories kkal tercatat ($foodName).") }
                refreshAll()
            }
        }
    }

    fun deleteMeal(id: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.deleteMeal(id) }
            refreshAll()
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        prefs.isDarkTheme = next
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun setThemePreset(preset: AppThemePreset) {
        prefs.themePreset = preset
        _uiState.update { it.copy(themePreset = preset) }
    }

    fun setPitaStyle(style: PitaAvatarStyle) {
        prefs.pitaStyle = style
        _uiState.update { it.copy(pitaStyle = style) }
    }

    fun setPitaColor(color: PitaAvatarColor) {
        prefs.pitaColor = color
        _uiState.update { it.copy(pitaColor = color) }
    }

    fun setAppLanguage(lang: AppLanguage) {
        prefs.appLanguage = lang
        _uiState.update { it.copy(appLanguage = lang) }
    }

    fun toggleHideBalance() {
        val next = !_uiState.value.hideBalance
        prefs.hideBalance = next
        _uiState.update { it.copy(hideBalance = next) }
    }

    fun setUserName(name: String) {
        prefs.userName = name
        _uiState.update { it.copy(userName = prefs.userName, snackbarMessage = "Nama tersimpan.") }
    }

    fun transferBetweenWallets(fromAccountId: String, toAccountId: String, amount: Long) {
        if (amount <= 0L || fromAccountId == toAccountId) return
        viewModelScope.launch {
            val iso = ByteFormatter.formatIsoNow()
            val fromName = WalletCatalog.displayName(fromAccountId)
            val toName = WalletCatalog.displayName(toAccountId)
            withContext(Dispatchers.IO) {
                db.insertFinance(
                    FinanceEntry(
                        id = UUID.randomUUID().toString(),
                        timestamp = iso,
                        direction = "TRANSFER_OUT",
                        amount = amount,
                        merchant = "Transfer ke $toName",
                        sourceApp = fromName,
                        category = "Transfer",
                        rawNote = "Transfer internal $fromName -> $toName",
                        synced = true
                    )
                )
                db.insertFinance(
                    FinanceEntry(
                        id = UUID.randomUUID().toString(),
                        timestamp = iso,
                        direction = "TRANSFER_IN",
                        amount = amount,
                        merchant = "Transfer dari $fromName",
                        sourceApp = toName,
                        category = "Transfer",
                        rawNote = "Transfer internal $fromName -> $toName",
                        synced = true
                    )
                )
                db.logActivity(iso, "Finance", "Transfer $fromName -> $toName", ByteFormatter.formatRupiah(amount))
            }
            CloudSyncWorker.enqueueImmediate(getApplication(), _uiState.value.automation.wifiOnlySync)
            _uiState.update {
                it.copy(snackbarMessage = "Transfer ${ByteFormatter.formatRupiah(amount)} ($fromName -> $toName) berhasil.")
            }
            refreshAll()
        }
    }

    fun logWeight(weightKg: Float) {
        val clamped = weightKg.coerceIn(25f, 200f)
        viewModelScope.launch {
            val dateIso = ByteFormatter.formatIsoNow().substring(0, 10)
            withContext(Dispatchers.IO) {
                db.insertWeightLog(dateIso, clamped)
            }
            val updated = prefs.getBulkingProfile().copy(currentWeightKg = clamped)
            prefs.saveBulkingProfile(updated)
            CloudSyncWorker.enqueueImmediate(getApplication(), _uiState.value.automation.wifiOnlySync)
            _uiState.update {
                it.copy(
                    bulkingProfile = updated,
                    snackbarMessage = "Berat badan tercatat: $clamped kg."
                )
            }
            refreshAll()
        }
    }

    fun cycleSleepTimer() {
        val current = _uiState.value.nowPlaying.sleepTimerMinutes
        val next = when (current) {
            0 -> 15
            15 -> 30
            30 -> 60
            else -> 0
        }
        val msg = BackgroundMusicPlayer.setSleepTimer(getApplication(), next)
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun toggleBackgroundMusic() {
        val msg = BackgroundMusicPlayer.togglePlayPause(getApplication())
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun stopBackgroundMusic() {
        val msg = BackgroundMusicPlayer.stop(getApplication())
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun toggleAutoListen() {
        val next = XiaozhiSessionManager.toggleAutoListen(getApplication())
        _uiState.update {
            it.copy(
                snackbarMessage = if (next) "Mode Hands-Free aktif." else "Mode Manual aktif."
            )
        }
    }

    fun openSettings(show: Boolean) {
        _uiState.update {
            it.copy(
                showSettingsModal = show,
                cloudTestMessage = null,
                cloudTestOk = null,
                linuxTestMessage = null,
                linuxTestOk = null
            )
        }
    }

    fun openAddFinance(show: Boolean) {
        _uiState.update { it.copy(showAddFinanceModal = show) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun selectStorageCategory(category: StorageCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun toggleFileSelection(path: String) {
        _uiState.update { state ->
            val next = if (state.selectedFilePaths.contains(path)) {
                state.selectedFilePaths - path
            } else {
                state.selectedFilePaths + path
            }
            state.copy(selectedFilePaths = next)
        }
    }

    fun runStorageScan() {
        val perms = monitor.checkPermissions()
        if (!perms.storageAccess) {
            _uiState.update {
                it.copy(
                    permissions = perms,
                    storageError = "Aktifkan izin penyimpanan terlebih dahulu agar pemindaian bisa berjalan."
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isScanningStorage = true, storageError = null, selectedFilePaths = emptySet()) }
            try {
                val result = withContext(Dispatchers.IO) { scanner.scanStorage() }
                withContext(Dispatchers.IO) {
                    db.logActivity(
                        ByteFormatter.formatIsoNow(),
                        "Storage",
                        "Pemindaian selesai (${result.files.size} file)",
                        "Hemat ${ByteFormatter.formatBytes(result.totalReclaimableBytes)}"
                    )
                }
                _uiState.update {
                    it.copy(
                        isScanningStorage = false,
                        scanResult = result,
                        snackbarMessage = "Ditemukan ${result.files.size} file (${ByteFormatter.formatBytes(result.totalReclaimableBytes)})"
                    )
                }
                refreshAll()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanningStorage = false,
                        storageError = "Gagal memindai penyimpanan: ${e.message ?: "kesalahan tidak diketahui"}"
                    )
                }
            }
        }
    }

    fun deleteSelectedFiles() {
        val paths = _uiState.value.selectedFilePaths
        if (paths.isEmpty()) return

        viewModelScope.launch {
            val (deletedCount, freedBytes) = withContext(Dispatchers.IO) { scanner.deleteFiles(paths) }
            if (freedBytes > 0L) {
                prefs.addFreedBytes(freedBytes)
                withContext(Dispatchers.IO) {
                    db.logActivity(
                        ByteFormatter.formatIsoNow(),
                        "Storage",
                        "Hapus $deletedCount file",
                        "Hemat ${ByteFormatter.formatBytes(freedBytes)}"
                    )
                }
            }
            val updatedScan = _uiState.value.scanResult?.let { prev ->
                prev.copy(files = prev.files.filterNot { paths.contains(it.path) })
            }
            _uiState.update {
                it.copy(
                    scanResult = updatedScan,
                    selectedFilePaths = emptySet(),
                    snackbarMessage = if (deletedCount > 0) {
                        "Terhapus $deletedCount file (${ByteFormatter.formatBytes(freedBytes)})"
                    } else {
                        "Tidak ada file yang terhapus."
                    }
                )
            }
            refreshAll()
        }
    }

    fun offloadSelectedToDrive(deleteLocalAfterUpload: Boolean) {
        val state = _uiState.value
        val config = state.cloudConfig
        if (!config.isConfigured) {
            _uiState.update { it.copy(snackbarMessage = "Atur URL & Token Google Apps Script di Pengaturan dulu.") }
            return
        }
        val selectedFiles = state.scanResult?.files?.filter { state.selectedFilePaths.contains(it.path) }.orEmpty()
        if (selectedFiles.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isOffloading = true) }
            var uploadedCount = 0
            var freedBytes = 0L
            var firstError: String? = null
            val removedPaths = mutableSetOf<String>()

            withContext(Dispatchers.IO) {
                for (file in selectedFiles) {
                    val res = gasClient.offloadFile(config, file)
                    if (res.ok) {
                        uploadedCount++
                        if (deleteLocalAfterUpload) {
                            val f = File(file.path)
                            if (f.exists() && f.delete()) {
                                freedBytes += file.sizeBytes
                                removedPaths += file.path
                            }
                        }
                    } else if (firstError == null) {
                        firstError = res.error
                    }
                }
                if (freedBytes > 0L) prefs.addFreedBytes(freedBytes)
                if (uploadedCount > 0) {
                    db.logActivity(ByteFormatter.formatIsoNow(), "Cloud", "Offload $uploadedCount file ke Drive", "Hemat ${ByteFormatter.formatBytes(freedBytes)}")
                }
            }

            val updatedScan = _uiState.value.scanResult?.let { prev ->
                prev.copy(files = prev.files.filterNot { removedPaths.contains(it.path) })
            }
            val msg = when {
                uploadedCount == selectedFiles.size && deleteLocalAfterUpload ->
                    "Offload $uploadedCount file selesai, hemat ${ByteFormatter.formatBytes(freedBytes)}"
                uploadedCount == selectedFiles.size ->
                    "Unggah $uploadedCount file ke Google Drive berhasil"
                uploadedCount > 0 ->
                    "Berhasil $uploadedCount/${selectedFiles.size} file: ${firstError.orEmpty()}"
                else ->
                    "Gagal offload: ${firstError ?: "periksa koneksi & ukuran file (maks 12 MB)"}"
            }

            _uiState.update {
                it.copy(
                    isOffloading = false,
                    scanResult = updatedScan,
                    selectedFilePaths = emptySet(),
                    snackbarMessage = msg
                )
            }
            refreshAll()
        }
    }

    fun refreshRecentApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingApps = true) }
            val perms = withContext(Dispatchers.IO) { monitor.checkPermissions() }
            val apps = if (perms.usageStatsAccess) {
                withContext(Dispatchers.IO) { monitor.listRecentHeavyApps() }
            } else {
                emptyList()
            }
            val telemetry = withContext(Dispatchers.IO) { monitor.readTelemetry() }
            _uiState.update {
                it.copy(
                    isLoadingApps = false,
                    permissions = perms,
                    recentApps = apps,
                    telemetry = telemetry
                )
            }
        }
    }

    fun launchHibernateForApp(packageName: String, appName: String) {
        val ctx = getApplication<Application>()
        val perms = monitor.checkPermissions()
        if (perms.accessibilityHibernate) {
            HibernateSession.arm(durationMs = 10_000L)
        }
        viewModelScope.launch(Dispatchers.IO) {
            db.logActivity(ByteFormatter.formatIsoNow(), "RAM", "Istirahatkan $appName", "Info Aplikasi")
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    fun addManualFinance(
        amount: Long,
        direction: String,
        merchant: String,
        category: String,
        accountId: String = "TUNAI"
    ) {
        if (amount <= 0L || merchant.isBlank()) return
        viewModelScope.launch {
            val iso = ByteFormatter.formatIsoNow()
            val accountName = WalletCatalog.displayName(accountId)
            val entry = FinanceEntry(
                id = UUID.randomUUID().toString(),
                timestamp = iso,
                direction = direction,
                amount = amount,
                merchant = merchant.trim(),
                sourceApp = accountName,
                category = category.trim().ifBlank { "Umum" },
                rawNote = "Input manual ($accountName)",
                synced = false
            )
            withContext(Dispatchers.IO) {
                db.insertFinance(entry)
                val sign = if (direction == "IN") "+" else "-"
                db.logActivity(iso, "Finance", "$accountName ($sign${ByteFormatter.formatRupiah(amount)})", merchant.trim())
            }
            CloudSyncWorker.enqueueImmediate(getApplication(), _uiState.value.automation.wifiOnlySync)
            _uiState.update {
                it.copy(
                    showAddFinanceModal = false,
                    snackbarMessage = "Transaksi $accountName tersimpan & masuk antrean Sheets."
                )
            }
            refreshAll()
        }
    }

    fun updateAutomationSettings(updated: AutomationSettings) {
        prefs.saveAutomationSettings(updated)
        CloudSyncWorker.schedulePeriodic(getApplication(), updated.wifiOnlySync)
        _uiState.update { it.copy(automation = updated) }
    }

    fun saveCloudConfig(config: CloudConfig) {
        prefs.saveCloudConfig(config)
        _uiState.update { it.copy(cloudConfig = prefs.getCloudConfig(), snackbarMessage = "Pengaturan cloud tersimpan.") }
    }

    fun testCloudConnection(draftConfig: CloudConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingCloud = true, cloudTestMessage = null, cloudTestOk = null) }
            val res = withContext(Dispatchers.IO) { gasClient.ping(draftConfig) }
            _uiState.update { it.copy(isTestingCloud = false, cloudTestOk = res.ok, cloudTestMessage = res.message) }
        }
    }

    fun exportMonthlyPdf() {
        val config = _uiState.value.cloudConfig
        if (!config.isConfigured) {
            _uiState.update { it.copy(snackbarMessage = "Atur Google Apps Script di Pengaturan dulu.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true) }
            val res = withContext(Dispatchers.IO) { gasClient.exportMonthlyPdf(config) }
            val msg = if (res.ok) "Laporan PDF Bulanan disimpan ke Google Drive." else "Gagal ekspor PDF: ${res.message}"
            _uiState.update { it.copy(isSyncingCloud = false, snackbarMessage = msg) }
        }
    }

    fun syncCloudNow() {
        val config = _uiState.value.cloudConfig
        if (!config.isConfigured) {
            _uiState.update { it.copy(snackbarMessage = "Isi URL & Token Google Apps Script di Pengaturan dulu.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true) }
            val summary = withContext(Dispatchers.IO) {
                var financeSynced = 0
                var alertsSynced = 0
                val pendingFinance = db.listUnsyncedFinance(50)
                if (pendingFinance.isNotEmpty()) {
                    val (ok, ids) = gasClient.syncFinanceBatch(config, pendingFinance)
                    if (ok && ids.isNotEmpty()) {
                        db.markFinanceSynced(ids)
                        financeSynced = ids.size
                    }
                }
                val pendingAlerts = db.listUnsyncedSecurityAlerts(20)
                for (alert in pendingAlerts) {
                    if (gasClient.sendSecurityAlert(config, alert)) {
                        db.markSecurityAlertSynced(alert.id)
                        alertsSynced++
                    }
                }
                val allFinance = db.listFinance(200)
                val wallets = WalletBalanceCalculator.compute(prefs, allFinance)
                val weights = db.listWeightLogs(60)
                val meals = db.listRecentMeals(60)
                val notes = db.listNoteEntries(40)
                val snapRes = gasClient.syncSnapshot(config, wallets, weights, meals, notes)
                val activeWalletCount = wallets.count { it.isConfigured || it.balance > 0L || it.txCount > 0 }

                val tel = monitor.readTelemetry()
                val telOk = gasClient.sendTelemetry(config, tel, prefs.getFreedBytesTotal())
                if (financeSynced > 0 || alertsSynced > 0 || snapRes.ok || telOk) {
                    val detail = "$financeSynced transaksi · $activeWalletCount dompet"
                    db.logActivity(ByteFormatter.formatIsoNow(), "Cloud", "Sinkronisasi cloud selesai", detail)
                    if (snapRes.ok) {
                        "Sinkron selesai ($financeSynced transaksi, $activeWalletCount dompet ke Sheets)"
                    } else {
                        "Transaksi sinkron ($financeSynced). Update Code.gs ke v2.0 agar saldo dompet ikut masuk Sheets."
                    }
                } else {
                    "Sinkron gagal. Periksa koneksi & token Apps Script."
                }
            }
            _uiState.update { it.copy(isSyncingCloud = false, snackbarMessage = summary) }
            refreshAll()
        }
    }

    fun restoreFromCloud() {
        val config = _uiState.value.cloudConfig
        if (!config.isConfigured) {
            _uiState.update { it.copy(snackbarMessage = "Isi URL & Token Google Apps Script di Pengaturan dulu.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncingCloud = true) }
            val msg = withContext(Dispatchers.IO) {
                val (res, snap) = gasClient.pullSnapshot(config)
                if (!res.ok || snap == null) {
                    return@withContext "Gagal pulihkan cloud: ${res.message}"
                }
                val nowIso = ByteFormatter.formatIsoNow()
                var walletRestored = 0
                for (w in snap.wallets) {
                    if (w.isConfigured || w.balance > 0L) {
                        prefs.setWalletBaseBalance(w.id, w.balance, w.updatedAt.ifBlank { nowIso })
                        walletRestored++
                    }
                }
                for (f in snap.finance) {
                    db.insertFinance(f)
                }
                for (wt in snap.weights) {
                    db.insertWeightLog(wt.dateIso, wt.weightKg)
                }
                val latestWeight = snap.weights.lastOrNull()?.weightKg
                if (latestWeight != null && latestWeight > 25f) {
                    prefs.saveBulkingProfile(prefs.getBulkingProfile().copy(currentWeightKg = latestWeight))
                }
                for (m in snap.meals) {
                    db.insertMeal(m)
                }
                db.mergeRestoredNotes(snap.notes)
                db.logActivity(
                    nowIso,
                    "Cloud",
                    "Pulihkan data dari Google Sheets",
                    "$walletRestored dompet · ${snap.finance.size} transaksi · ${snap.weights.size} BB"
                )
                "Data pulih dari Sheets: $walletRestored dompet, ${snap.finance.size} transaksi, ${snap.weights.size} BB, ${snap.notes.size} catatan."
            }
            _uiState.update { it.copy(isSyncingCloud = false, snackbarMessage = msg) }
            refreshAll()
        }
    }

    fun saveLinuxConfig(config: LinuxAgentConfig) {
        prefs.saveLinuxAgentConfig(config)
        _uiState.update { it.copy(linuxConfig = prefs.getLinuxAgentConfig(), snackbarMessage = "Pengaturan Laptop Linux tersimpan.") }
    }

    fun testLinuxConnection(draftConfig: LinuxAgentConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingLinux = true, linuxTestMessage = null, linuxTestOk = null) }
            val res = withContext(Dispatchers.IO) { linuxClient.ping(draftConfig) }
            _uiState.update { it.copy(isTestingLinux = false, linuxTestOk = res.ok, linuxTestMessage = res.message) }
        }
    }

    fun triggerLinuxAction(action: String, extras: Map<String, Any> = emptyMap()) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningLinuxAction = true) }
            val res = withContext(Dispatchers.IO) {
                linuxClient.sendAction(_uiState.value.linuxConfig, action, extras, timeoutMs = 12_000)
            }
            if (res.ok) {
                withContext(Dispatchers.IO) {
                    db.logActivity(ByteFormatter.formatIsoNow(), "Linux", "Aksi laptop berhasil", res.message)
                }
            }
            _uiState.update { it.copy(isRunningLinuxAction = false, snackbarMessage = res.message) }
            refreshAll()
        }
    }

    fun pushClipboardToLaptop() {
        val text = AndroidUtilityController.readPhoneClipboard(getApplication())
        if (text.isBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Clipboard HP sedang kosong.") }
            return
        }
        triggerLinuxAction("clipboard_set", mapOf("text" to text))
    }

    fun pullClipboardFromLaptop() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningLinuxAction = true) }
            val res = withContext(Dispatchers.IO) {
                linuxClient.sendAction(_uiState.value.linuxConfig, "clipboard_get")
            }
            val msg = if (res.ok) {
                val clip = try { JSONObject(res.rawJson).optString("clipboard", "") } catch (_: Exception) { "" }
                if (clip.isNotBlank()) {
                    AndroidUtilityController.writePhoneClipboard(getApplication(), clip)
                    "Clipboard laptop disalin ke HP."
                } else {
                    "Clipboard laptop kosong."
                }
            } else {
                res.message
            }
            _uiState.update { it.copy(isRunningLinuxAction = false, snackbarMessage = msg) }
        }
    }

    fun sendFileUriToLaptop(uri: Uri) {
        val ctx = getApplication<Application>()
        viewModelScope.launch {
            _uiState.update { it.copy(isRunningLinuxAction = true) }
            val msg = withContext(Dispatchers.IO) {
                try {
                    var fileName = "file_${System.currentTimeMillis()}"
                    ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                        val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (c.moveToFirst() && nameIdx >= 0) {
                            fileName = c.getString(nameIdx) ?: fileName
                        }
                    }
                    val bytes = ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@withContext "Gagal membaca file dari HP."
                    if (bytes.size > 15 * 1024 * 1024) {
                        return@withContext "Batas kirim file langsung adalah 15 MB."
                    }
                    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                    val res = linuxClient.sendAction(
                        _uiState.value.linuxConfig,
                        "upload_file",
                        mapOf("fileName" to fileName, "base64Data" to encoded),
                        timeoutMs = 30_000
                    )
                    if (res.ok) {
                        db.logActivity(ByteFormatter.formatIsoNow(), "Linux", "Kirim file ke laptop", fileName)
                    }
                    res.message
                } catch (e: Exception) {
                    "Gagal mengirim file: ${e.message ?: e.javaClass.simpleName}"
                }
            }
            _uiState.update { it.copy(isRunningLinuxAction = false, snackbarMessage = msg) }
            refreshAll()
        }
    }

    fun saveXiaozhiOtaUrl(otaUrl: String) {
        XiaozhiSessionManager.saveOtaUrl(getApplication(), otaUrl)
        _uiState.update { it.copy(snackbarMessage = "URL server Xiaozhi tersimpan.") }
    }

    fun connectXiaozhi() {
        XiaozhiSessionManager.connect(getApplication(), startListeningOnReady = false)
    }

    fun quickTalkXiaozhi() {
        XiaozhiSessionManager.toggleTalkFromWidget(getApplication())
    }

    fun disconnectXiaozhi() {
        XiaozhiSessionManager.disconnect(getApplication())
    }

    fun startXiaozhiListening() {
        XiaozhiSessionManager.startListening(getApplication())
    }

    fun stopXiaozhiListening() {
        XiaozhiSessionManager.stopListening(getApplication())
    }

    fun abortXiaozhiSpeaking() {
        XiaozhiSessionManager.abortSpeaking(getApplication())
    }

    fun clearVoiceHistory() {
        XiaozhiSessionManager.clearHistory()
    }

    fun submitVoicePrompt(rawText: String) {
        XiaozhiSessionManager.submitPrompt(getApplication(), rawText)
    }
}
