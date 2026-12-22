package com.gunturaa.pocketcare.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.DeviceMonitor
import com.gunturaa.pocketcare.core.GasClient
import com.gunturaa.pocketcare.core.StorageScanner
import com.gunturaa.pocketcare.data.ActivityLogEntry
import com.gunturaa.pocketcare.data.AppTab
import com.gunturaa.pocketcare.data.AutomationSettings
import com.gunturaa.pocketcare.data.BackgroundAppInfo
import com.gunturaa.pocketcare.data.CloudConfig
import com.gunturaa.pocketcare.data.DeviceTelemetry
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.PermissionStatus
import com.gunturaa.pocketcare.data.PocketCareDb
import com.gunturaa.pocketcare.data.PocketCarePrefs
import com.gunturaa.pocketcare.data.SecurityAlert
import com.gunturaa.pocketcare.data.StorageCategory
import com.gunturaa.pocketcare.data.StorageScanResult
import com.gunturaa.pocketcare.service.HibernateSession
import com.gunturaa.pocketcare.worker.CloudSyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class PocketUiState(
    val selectedTab: AppTab = AppTab.HOME,
    val isDarkTheme: Boolean = false,
    val telemetry: DeviceTelemetry? = null,
    val permissions: PermissionStatus = PermissionStatus(false, false, false, false, false),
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
    val securityAlerts: List<SecurityAlert> = emptyList(),
    val isSyncingCloud: Boolean = false,
    val isTestingCloud: Boolean = false,
    val cloudTestMessage: String? = null,
    val cloudTestOk: Boolean? = null,
    val showSettingsModal: Boolean = false,
    val showAddFinanceModal: Boolean = false,
    val snackbarMessage: String? = null
)

class PocketCareViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PocketCarePrefs(application)
    private val db = PocketCareDb(application)
    private val monitor = DeviceMonitor(application)
    private val scanner = StorageScanner()
    private val gasClient = GasClient()

    private val _uiState = MutableStateFlow(
        PocketUiState(
            isDarkTheme = prefs.isDarkTheme,
            cloudConfig = prefs.getCloudConfig(),
            automation = prefs.getAutomationSettings(),
            freedBytesTotal = prefs.getFreedBytesTotal()
        )
    )
    val uiState: StateFlow<PocketUiState> = _uiState.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        viewModelScope.launch {
            val telemetry = withContext(Dispatchers.IO) { monitor.readTelemetry() }
            val perms = withContext(Dispatchers.IO) { monitor.checkPermissions() }
            val logs = withContext(Dispatchers.IO) { db.listActivityLogs(20) }
            val finance = withContext(Dispatchers.IO) { db.listFinance(40) }
            val alerts = withContext(Dispatchers.IO) { db.listSecurityAlerts(20) }
            val pending = withContext(Dispatchers.IO) { db.pendingSyncCount() }

            _uiState.update {
                it.copy(
                    telemetry = telemetry,
                    permissions = perms,
                    activityLogs = logs,
                    financeEntries = finance,
                    securityAlerts = alerts,
                    pendingSyncCount = pending,
                    freedBytesTotal = prefs.getFreedBytesTotal()
                )
            }
            if (perms.usageStatsAccess) {
                refreshRecentApps()
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        if (tab == AppTab.RAM) {
            refreshRecentApps()
        }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        prefs.isDarkTheme = next
        _uiState.update { it.copy(isDarkTheme = next) }
    }

    fun openSettings(show: Boolean) {
        _uiState.update { it.copy(showSettingsModal = show, cloudTestMessage = null, cloudTestOk = null) }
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

    fun clearFileSelection() {
        _uiState.update { it.copy(selectedFilePaths = emptySet()) }
    }

    fun runStorageScan() {
        val perms = monitor.checkPermissions()
        if (!perms.storageAccess) {
            _uiState.update {
                it.copy(
                    permissions = perms,
                    storageError = "Izin akses penyimpanan belum diberikan. Aktifkan izin dulu agar pemindaian bisa membaca folder unduhan, WhatsApp, dan duplikat."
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
                        "Pemindaian selesai (${result.files.size} temuan)",
                        "Potensi hemat ${ByteFormatter.formatBytes(result.totalReclaimableBytes)} dari ${result.scannedCount} file"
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
                        "Hapus $deletedCount file lokal",
                        "Berhasil mengosongkan ${ByteFormatter.formatBytes(freedBytes)}"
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
                        "Berhasil menghapus $deletedCount file (${ByteFormatter.formatBytes(freedBytes)})"
                    } else {
                        "Tidak ada file yang berhasil dihapus. Periksa izin penyimpanan."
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
            _uiState.update { it.copy(snackbarMessage = "Atur URL & Token Google Apps Script di Pengaturan Cloud terlebih dahulu.") }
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
                    val note = if (deleteLocalAfterUpload) {
                        "Lokal dihapus, hemat ${ByteFormatter.formatBytes(freedBytes)}"
                    } else {
                        "Salinan lokal tetap dipertahankan"
                    }
                    db.logActivity(
                        ByteFormatter.formatIsoNow(),
                        "Cloud",
                        "Offload $uploadedCount file ke Google Drive",
                        note
                    )
                }
            }

            val updatedScan = _uiState.value.scanResult?.let { prev ->
                prev.copy(files = prev.files.filterNot { removedPaths.contains(it.path) })
            }
            val msg = when {
                uploadedCount == selectedFiles.size && deleteLocalAfterUpload ->
                    "Offload $uploadedCount file ke Drive selesai, lokal dihemat ${ByteFormatter.formatBytes(freedBytes)}"
                uploadedCount == selectedFiles.size ->
                    "Berhasil unggah $uploadedCount file ke Google Drive"
                uploadedCount > 0 ->
                    "Berhasil $uploadedCount/${selectedFiles.size} file. Sebagian gagal: ${firstError.orEmpty()}"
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
            db.logActivity(
                ByteFormatter.formatIsoNow(),
                "RAM",
                "Istirahatkan $appName",
                if (perms.accessibilityHibernate) "Auto-Hibernate aktif" else "Dibuka manual ke Info Aplikasi"
            )
        }
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    fun addManualFinance(amount: Long, direction: String, merchant: String, category: String) {
        if (amount <= 0L || merchant.isBlank()) return
        viewModelScope.launch {
            val iso = ByteFormatter.formatIsoNow()
            val entry = FinanceEntry(
                id = UUID.randomUUID().toString(),
                timestamp = iso,
                direction = direction,
                amount = amount,
                merchant = merchant.trim(),
                sourceApp = "Manual",
                category = category.trim().ifBlank { "Umum" },
                rawNote = "Input manual PocketCare",
                synced = false
            )
            withContext(Dispatchers.IO) {
                db.insertFinance(entry)
                val sign = if (direction == "IN") "+" else "-"
                db.logActivity(
                    iso,
                    "Finance",
                    "Catat manual ($sign${ByteFormatter.formatRupiah(amount)})",
                    merchant.trim()
                )
            }
            val wifiOnly = _uiState.value.automation.wifiOnlySync
            CloudSyncWorker.enqueueImmediate(getApplication(), wifiOnly)
            _uiState.update {
                it.copy(
                    showAddFinanceModal = false,
                    snackbarMessage = "Transaksi tersimpan lokal & masuk antrean sinkronisasi."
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
        _uiState.update {
            it.copy(
                cloudConfig = prefs.getCloudConfig(),
                snackbarMessage = "Pengaturan cloud tersimpan."
            )
        }
    }

    fun testCloudConnection(draftConfig: CloudConfig) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingCloud = true, cloudTestMessage = null, cloudTestOk = null) }
            val res = withContext(Dispatchers.IO) { gasClient.ping(draftConfig) }
            _uiState.update {
                it.copy(
                    isTestingCloud = false,
                    cloudTestOk = res.ok,
                    cloudTestMessage = res.message
                )
            }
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
                val tel = monitor.readTelemetry()
                val telOk = gasClient.sendTelemetry(config, tel, prefs.getFreedBytesTotal())
                if (financeSynced > 0 || alertsSynced > 0 || telOk) {
                    db.logActivity(
                        ByteFormatter.formatIsoNow(),
                        "Cloud",
                        "Sinkronisasi cloud berhasil",
                        "Keuangan: $financeSynced, Keamanan: $alertsSynced"
                    )
                    "Sinkron selesai ($financeSynced transaksi, $alertsSynced alert)"
                } else {
                    "Sinkron gagal. Periksa koneksi internet dan token Apps Script."
                }
            }
            _uiState.update { it.copy(isSyncingCloud = false, snackbarMessage = summary) }
            refreshAll()
        }
    }
}
