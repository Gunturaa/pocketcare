package com.gunturaa.pocketcare

import android.Manifest
import android.annotation.SuppressLint
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.gunturaa.pocketcare.core.AppUpdater
import com.gunturaa.pocketcare.core.BackgroundMusicPlayer
import com.gunturaa.pocketcare.data.AppTab
import java.io.File
import com.gunturaa.pocketcare.ui.PocketCareViewModel
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.screens.ChatScreen
import com.gunturaa.pocketcare.ui.screens.DeviceScreen
import com.gunturaa.pocketcare.ui.screens.FinanceScreen
import com.gunturaa.pocketcare.ui.screens.HomeScreen
import com.gunturaa.pocketcare.ui.screens.LaptopScreen
import com.gunturaa.pocketcare.ui.screens.MealScreen
import com.gunturaa.pocketcare.ui.screens.SettingsModal
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.PocketCareTheme
import com.gunturaa.pocketcare.widget.XiaozhiWidgetProvider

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
                themePreset = state.themePreset
            ) {
                val colors = LocalPocketColors.current
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = colors.bg,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        EditorialTopBar(
                            isDark = state.isDarkTheme,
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
                        // Hidden in-app YouTube audio player host so music plays out of phone speaker without opening YouTube app.
                        HiddenYouTubeAudioHost(
                            videoId = state.nowPlaying.videoId,
                            playSeq = state.nowPlaying.playCommandSeq
                        )

                        if (state.showMealScreen) {
                            MealScreen(
                                state = state,
                                onBack = { viewModel.openMealScreen(false) },
                                onSaveProfile = { viewModel.saveBulkingProfile(it) },
                                onShuffleMenu = { viewModel.shuffleMealPlan() },
                                onLogMeal = { slotId, food, cal, pro, cost, alsoFin ->
                                    viewModel.logMeal(slotId, food, cal, pro, cost, alsoFin)
                                },
                                onDeleteMeal = { viewModel.deleteMeal(it) }
                            )
                        } else when (state.selectedTab) {
                            AppTab.HOME -> HomeScreen(
                                state = state,
                                onQuickTalkXiaozhi = { quickTalkWithPermission() },
                                onDisconnectXiaozhi = { viewModel.disconnectXiaozhi() },
                                onOpenMealScreen = { viewModel.openMealScreen(true) },
                                onDownloadUpdate = { viewModel.downloadAndPrepareUpdate() },
                                onToggleMusic = { viewModel.toggleBackgroundMusic() },
                                onStopMusic = { viewModel.stopBackgroundMusic() },
                                onOpenTab = { viewModel.selectTab(it) }
                            )
                            AppTab.FINANCE -> FinanceScreen(
                                state = state,
                                onOpenAddFinance = { viewModel.openAddFinance(true) },
                                onDismissAddFinance = { viewModel.openAddFinance(false) },
                                onSubmitManualFinance = { amt, dir, merchant, cat, accId ->
                                    viewModel.addManualFinance(amt, dir, merchant, cat, accId)
                                },
                                onUpdateWalletBalance = { accId, amt ->
                                    viewModel.updateWalletBalance(accId, amt)
                                },
                                onSyncNow = { viewModel.syncCloudNow() },
                                onExportMonthlyPdf = { viewModel.exportMonthlyPdf() }
                            )
                            AppTab.LAPTOP -> LaptopScreen(
                                state = state,
                                onOpenSettings = { viewModel.openSettings(true) },
                                onTriggerLaptopAction = { action, extras ->
                                    viewModel.triggerLinuxAction(action, extras)
                                },
                                onPushClipboard = { viewModel.pushClipboardToLaptop() },
                                onPullClipboard = { viewModel.pullClipboardFromLaptop() },
                                onPickFileForLaptop = { filePickerLauncher.launch(arrayOf("*/*")) }
                            )
                            AppTab.CHAT -> ChatScreen(
                                state = state,
                                onQuickTalk = { quickTalkWithPermission() },
                                onConnectXiaozhi = { viewModel.connectXiaozhi() },
                                onDisconnectXiaozhi = { viewModel.disconnectXiaozhi() },
                                onToggleAutoListen = { viewModel.toggleAutoListen() },
                                onOpenXiaozhiConsole = { openExternalUrl("https://xiaozhi.me") },
                                onSubmitPrompt = { viewModel.submitVoicePrompt(it) },
                                onClearHistory = { viewModel.clearVoiceHistory() },
                                onPinWidget = { pinXiaozhiWidget() }
                            )
                            AppTab.DEVICE -> DeviceScreen(
                                state = state,
                                onRunScan = { viewModel.runStorageScan() },
                                onSelectCategory = { viewModel.selectStorageCategory(it) },
                                onToggleFile = { viewModel.toggleFileSelection(it) },
                                onDeleteSelected = { viewModel.deleteSelectedFiles() },
                                onOffloadSelected = { deleteLocal -> viewModel.offloadSelectedToDrive(deleteLocal) },
                                onRequestStoragePermission = { requestStoragePermission() },
                                onOpenSystemStorageSettings = { openSystemSettings(Settings.ACTION_INTERNAL_STORAGE_SETTINGS) },
                                onRefreshRam = { viewModel.refreshRecentApps() },
                                onHibernateApp = { pkg, name -> viewModel.launchHibernateForApp(pkg, name) },
                                onSetLowRamThreshold = { mb ->
                                    viewModel.updateAutomationSettings(state.automation.copy(lowRamThresholdMb = mb))
                                },
                                onOpenUsageAccess = { openSystemSettings(Settings.ACTION_USAGE_ACCESS_SETTINGS) },
                                onOpenAccessibilitySettings = { openSystemSettings(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
                            )
                        }
                    }

                    if (state.showSettingsModal) {
                        SettingsModal(
                            state = state,
                            onDismiss = { viewModel.openSettings(false) },
                            onSelectThemePreset = { viewModel.setThemePreset(it) },
                            onSelectPitaStyle = { viewModel.setPitaStyle(it) },
                            onSelectPitaColor = { viewModel.setPitaColor(it) },
                            onUpdateAutomation = { viewModel.updateAutomationSettings(it) },
                            onToggleAutoListen = { viewModel.toggleAutoListen() },
                            onPinWidget = { pinXiaozhiWidget() },
                            onSaveConfig = { viewModel.saveCloudConfig(it) },
                            onTestConnection = { viewModel.testCloudConnection(it) },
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
                            onDownloadUpdate = { viewModel.downloadAndPrepareUpdate() }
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
                    viewModel.showSnackbar("Konfirmasi pemasangan Widget Xiaozhi di layar utama.")
                    return
                }
            }
        }
        viewModel.showSnackbar("Tekan lama layar utama HP > Widget > pilih Xiaozhi Suara.")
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun HiddenYouTubeAudioHost(
    videoId: String,
    playSeq: Long
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    DisposableEffect(Unit) {
        BackgroundMusicPlayer.onWebViewCommand = { cmd ->
            mainHandler.post {
                val wv = webViewRef ?: return@post
                when (cmd) {
                    "PAUSE" -> wv.evaluateJavascript(
                        "(function(){var v=document.querySelector('video');if(v)v.pause();})();",
                        null
                    )
                    "PLAY" -> wv.evaluateJavascript(
                        "(function(){var v=document.querySelector('video');if(v){v.muted=false;v.volume=1.0;v.play();}})();",
                        null
                    )
                    "STOP" -> {
                        wv.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.pause();})();", null)
                        wv.loadUrl("about:blank")
                    }
                }
            }
        }
        onDispose {
            BackgroundMusicPlayer.onWebViewCommand = null
            webViewRef?.loadUrl("about:blank")
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    LaunchedEffect(videoId, playSeq) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (videoId.isBlank()) {
            wv.loadUrl("about:blank")
        } else {
            wv.onResume()
            wv.loadUrl("https://m.youtube.com/watch?v=$videoId")
        }
    }

    AndroidView(
        modifier = Modifier
            .size(2.dp)
            .alpha(0.01f),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.userAgentString =
                    "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val scheme = request?.url?.scheme?.lowercase() ?: return false
                        // Block intent:// or vnd.youtube: so Android NEVER opens the external YouTube app.
                        return scheme != "http" && scheme != "https"
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (url.isNullOrBlank() || url == "about:blank") return
                        val autoPlayJs = """
                            (function(){
                              var tries = 0;
                              var timer = setInterval(function(){
                                tries++;
                                var v = document.querySelector('video');
                                if (v) {
                                  v.muted = false;
                                  v.volume = 1.0;
                                  if (v.paused) {
                                    var p = v.play();
                                    if (p && p.catch) p.catch(function(){});
                                  }
                                }
                                var unmute = document.querySelector('.ytp-unmute, button[aria-label*="Unmute"], button[aria-label*="suara"]');
                                if (unmute) unmute.click();
                                var playBtn = document.querySelector('button.ytp-large-play-button, button[aria-label="Play"], button[aria-label="Putar"]');
                                if (playBtn && (!v || v.paused)) playBtn.click();
                                if ((v && !v.paused && !v.muted) || tries > 20) clearInterval(timer);
                              }, 400);
                            })();
                        """.trimIndent()
                        view?.evaluateJavascript(autoPlayJs, null)
                    }
                }
                webViewRef = this
                if (videoId.isNotBlank()) {
                    loadUrl("https://m.youtube.com/watch?v=$videoId")
                }
            }
        }
    )
}

@Composable
private fun EditorialTopBar(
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
                .padding(horizontal = 20.dp, vertical = 14.dp),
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
                HeaderSoftPill(
                    label = if (isDark) "Terang" else "Gelap",
                    contentDesc = "Ubah mode terang dan gelap",
                    onClick = onToggleTheme
                )
                HeaderSoftPill(
                    label = "Atur",
                    contentDesc = "Buka semua pengaturan",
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
            .padding(horizontal = 14.dp, vertical = 10.dp),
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
                .padding(horizontal = 8.dp, vertical = 8.dp),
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
                            fontSize = 11.5.sp,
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
