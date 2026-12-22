package com.gunturaa.pocketcare

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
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
import com.gunturaa.pocketcare.ui.PocketCareViewModel
import com.gunturaa.pocketcare.ui.components.MonogramBadge
import com.gunturaa.pocketcare.ui.components.TabGlyph
import com.gunturaa.pocketcare.ui.components.brutalShadow
import com.gunturaa.pocketcare.ui.screens.AutoScreen
import com.gunturaa.pocketcare.ui.screens.HomeScreen
import com.gunturaa.pocketcare.ui.screens.RamScreen
import com.gunturaa.pocketcare.ui.screens.SettingsModal
import com.gunturaa.pocketcare.ui.screens.StorageScreen
import com.gunturaa.pocketcare.ui.screens.VoiceScreen
import com.gunturaa.pocketcare.ui.theme.LocalPocketColors
import com.gunturaa.pocketcare.ui.theme.PocketCareTheme
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private val viewModel: PocketCareViewModel by viewModels()
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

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
        if (granted) launchSpeechRecognizer()
    }

    private val speechRecognizerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.setVoiceListening(false)
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull().orEmpty().trim()
            if (spoken.isNotBlank()) {
                viewModel.submitVoicePrompt(spoken)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)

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

            LaunchedEffect(state.pendingSpeechText) {
                val speakText = state.pendingSpeechText
                if (speakText != null) {
                    speakOut(speakText)
                    viewModel.consumePendingSpeech()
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
                            AppTab.VOICE -> VoiceScreen(
                                state = state,
                                onStartVoiceCapture = { startVoiceInputWithPermission() },
                                onSubmitPrompt = { viewModel.submitVoicePrompt(it) },
                                onToggleAutoSpeak = { viewModel.toggleAutoSpeak() },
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
                            onSaveAiConfig = { viewModel.saveAiConfig(it) },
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

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val idLocale = Locale("id", "ID")
            val res = tts?.setLanguage(idLocale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.getDefault())
            }
            ttsReady = true
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshAll()
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun speakOut(text: String) {
        if (!ttsReady) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pocketcare_tts")
    }

    private fun startVoiceInputWithPermission() {
        if (viewModel.uiState.value.permissions.recordAudio) {
            launchSpeechRecognizer()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun launchSpeechRecognizer() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "id-ID")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bicara ke Xiaozhi (contoh: Putar lagu Tulus / Cek RAM)")
        }
        try {
            viewModel.setVoiceListening(true)
            speechRecognizerLauncher.launch(intent)
        } catch (_: Exception) {
            viewModel.setVoiceListening(false)
            viewModel.submitVoicePrompt("Bantuan perintah suara")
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
                        text = "POCKETCARE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Xiaozhi & Perawatan 3/32",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderBrutalAction(
                    label = if (isDark) "TERANG" else "GELAP",
                    contentDesc = "Ubah tema aplikasi",
                    highlight = false,
                    onClick = onToggleTheme
                )
                HeaderBrutalAction(
                    label = "CLOUD",
                    contentDesc = "Buka pengaturan cloud, linux, dan izin",
                    highlight = true,
                    onClick = onOpenSettings
                )
            }
        }
        HorizontalDivider(color = colors.border, thickness = 2.5.dp)
    }
}

@Composable
private fun HeaderBrutalAction(
    label: String,
    contentDesc: String,
    highlight: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalPocketColors.current
    val bg = if (highlight) colors.accent else colors.surface
    val fg = if (highlight) colors.onAccent else colors.textPrimary

    Box(
        modifier = Modifier
            .padding(end = 2.dp, bottom = 2.dp)
            .brutalShadow(color = colors.shadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 4.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(bg)
            .border(2.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Black,
            color = fg
        )
    }
}

@Composable
private fun PocketBottomBar(
    selected: AppTab,
    onSelect: (AppTab) -> Unit
) {
    val colors = LocalPocketColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
    ) {
        HorizontalDivider(color = colors.border, thickness = 2.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (tab in AppTab.entries) {
                val active = tab == selected
                val bg = if (active) colors.accent else colors.surface
                val fg = if (active) colors.onAccent else colors.textPrimary
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = if (active) 2.dp else 0.dp, bottom = if (active) 2.dp else 0.dp)
                        .then(
                            if (active) {
                                Modifier.brutalShadow(color = colors.shadow, offsetX = 2.dp, offsetY = 2.dp, cornerRadius = 4.dp)
                            } else {
                                Modifier
                            }
                        )
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(bg)
                        .border(if (active) 2.dp else 1.dp, if (active) colors.border else colors.border.copy(alpha = 0.25f), RoundedCornerShape(4.dp))
                        .clickable { onSelect(tab) }
                        .padding(vertical = 6.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        TabGlyph(tab = tab, color = fg)
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Black else FontWeight.Bold,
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
