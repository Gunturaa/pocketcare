package com.gunturaa.pocketcare.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.GasResponse
import com.gunturaa.pocketcare.data.MealEntry
import com.gunturaa.pocketcare.data.PocketCareDb
import com.gunturaa.pocketcare.data.PocketCarePrefs
import com.gunturaa.pocketcare.data.VoiceMessage
import com.gunturaa.pocketcare.data.WalletCatalog
import com.gunturaa.pocketcare.data.XiaozhiConfig
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.service.HibernateSession
import com.gunturaa.pocketcare.widget.PocketCareWidgetProvider
import com.gunturaa.pocketcare.widget.XiaozhiWidgetProvider
import com.gunturaa.pocketcare.worker.CloudSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

data class XiaozhiSessionSnapshot(
    val config: XiaozhiConfig = XiaozhiConfig(PocketCarePrefs.DEFAULT_XIAOZHI_OTA, "", "", "", ""),
    val state: XiaozhiState = XiaozhiState.DISCONNECTED,
    val emotion: String = "",
    val autoListenEnabled: Boolean = false,
    val activationCode: String? = null,
    val activationMessage: String? = null,
    val error: String? = null,
    val messages: List<VoiceMessage> = emptyList(),
    val isProcessing: Boolean = false
)

/**
 * Process-wide singleton managing Xiaozhi AI voice sessions.
 * Shared seamlessly between MainActivity/ViewModel and the Home Screen Widget Foreground Service,
 * so users can talk to Xiaozhi directly from the home screen without opening the app.
 */
object XiaozhiSessionManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var client: XiaozhiClient? = null

    @Volatile
    var onDataChanged: (() -> Unit)? = null

    @Volatile
    var onStateUpdatedForService: ((XiaozhiState, String?) -> Unit)? = null

    @Volatile
    private var lastMcpMusicTriggerMs: Long = 0L

    @Volatile
    private var lastMcpFinanceTriggerMs: Long = 0L

    @Volatile
    private var lastUserSpokenText: String = ""

    @Volatile
    private var lastUserSpokenAtMs: Long = 0L

    private val _snapshot = MutableStateFlow(XiaozhiSessionSnapshot())
    val snapshot: StateFlow<XiaozhiSessionSnapshot> = _snapshot.asStateFlow()

    fun ensureInitialized(context: Context) {
        val ctx = context.applicationContext
        if (appContext != null && client != null) return
        synchronized(this) {
            if (appContext != null && client != null) return
            appContext = ctx
            val prefs = PocketCarePrefs(ctx)
            val otaClient = XiaozhiOtaClient()
            _snapshot.update { it.copy(config = prefs.getXiaozhiConfig()) }

            client = XiaozhiClient(
                onStateChanged = { nextState ->
                    _snapshot.update {
                        it.copy(
                            state = nextState,
                            // Clear errors only when actively starting a new connection or recording,
                            // never on READY fallback so mic initialization errors remain visible.
                            error = if (nextState == XiaozhiState.CONNECTING || nextState == XiaozhiState.LISTENING) null else it.error,
                            activationCode = if (nextState == XiaozhiState.READY) null else it.activationCode
                        )
                    }
                    notifyExternalListeners(ctx)
                },
                onEmotionChanged = { emotion ->
                    _snapshot.update { it.copy(emotion = emotion) }
                },
                onTranscript = { isUser, text, tag ->
                    appendMessage(isUser = isUser, text = text, actionTag = if (tag == "Xiaozhi") "Pita" else tag)
                    notifyExternalListeners(ctx)
                    if (isUser) {
                        lastUserSpokenText = text
                        lastUserSpokenAtMs = System.currentTimeMillis()
                        scheduleSttFallbackIfNeeded(ctx, text)
                    }
                },
                onError = { err ->
                    _snapshot.update { it.copy(error = err) }
                    notifyExternalListeners(ctx)
                },
                onExecuteMcpTool = { name, args ->
                    executeMcpTool(ctx, name, args)
                },
                onRefreshConfig = {
                    val current = prefs.getXiaozhiConfig()
                    val ota = otaClient.checkOta(current)
                    if (ota.ok && ota.activationCode == null && ota.wsUrl.isNotBlank()) {
                        val fresh = current.copy(wsUrl = ota.wsUrl, wsToken = ota.wsToken)
                        prefs.saveXiaozhiConfig(fresh)
                        _snapshot.update { it.copy(config = fresh) }
                        fresh
                    } else {
                        null
                    }
                }
            )
        }
    }

    fun saveOtaUrl(context: Context, otaUrl: String) {
        ensureInitialized(context)
        val prefs = PocketCarePrefs(context.applicationContext)
        val current = prefs.getXiaozhiConfig()
        val updated = current.copy(otaUrl = otaUrl.trim().ifBlank { PocketCarePrefs.DEFAULT_XIAOZHI_OTA })
        prefs.saveXiaozhiConfig(updated)
        _snapshot.update { it.copy(config = prefs.getXiaozhiConfig()) }
    }

    fun connect(context: Context, startListeningOnReady: Boolean = false) {
        ensureInitialized(context)
        val ctx = context.applicationContext
        val prefs = PocketCarePrefs(ctx)
        val otaClient = XiaozhiOtaClient()

        scope.launch {
            _snapshot.update {
                it.copy(
                    state = XiaozhiState.CHECKING_OTA,
                    error = null,
                    activationCode = null,
                    activationMessage = null
                )
            }
            notifyExternalListeners(ctx)

            val currentCfg = prefs.getXiaozhiConfig()
            val otaRes = otaClient.checkOta(currentCfg)

            if (!otaRes.ok) {
                _snapshot.update {
                    it.copy(
                        state = XiaozhiState.DISCONNECTED,
                        error = otaRes.error ?: "Gagal cek Xiaozhi OTA."
                    )
                }
                notifyExternalListeners(ctx)
                return@launch
            }

            val updatedCfg = currentCfg.copy(wsUrl = otaRes.wsUrl, wsToken = otaRes.wsToken)
            prefs.saveXiaozhiConfig(updatedCfg)
            _snapshot.update { it.copy(config = updatedCfg) }

            if (otaRes.activationCode != null) {
                _snapshot.update {
                    it.copy(
                        state = XiaozhiState.AWAITING_ACTIVATION,
                        activationCode = otaRes.activationCode,
                        activationMessage = otaRes.activationMessage
                            ?: "Buka xiaozhi.me, tambahkan perangkat baru, lalu masukkan kode 6 digit ini."
                    )
                }
                notifyExternalListeners(ctx)
                return@launch
            }

            val xz = client ?: return@launch
            xz.autoListenEnabled = _snapshot.value.autoListenEnabled
            xz.connect(updatedCfg, startListeningOnReady = startListeningOnReady)
        }
    }

    fun toggleTalkFromWidget(context: Context) {
        ensureInitialized(context)
        val current = _snapshot.value.state
        when (current) {
            XiaozhiState.LISTENING -> stopListening(context)
            XiaozhiState.READY, XiaozhiState.SPEAKING -> startListening(context)
            XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> {
                // Already connecting; ensure mic starts as soon as hello completes.
                client?.startListening()
            }
            XiaozhiState.DISCONNECTED, XiaozhiState.AWAITING_ACTIVATION -> {
                connect(context, startListeningOnReady = true)
            }
        }
    }

    fun startListening(context: Context) {
        ensureInitialized(context)
        val xz = client ?: return
        if (!xz.isConnected() && _snapshot.value.state == XiaozhiState.DISCONNECTED) {
            val cfg = PocketCarePrefs(context.applicationContext).getXiaozhiConfig()
            if (cfg.wsUrl.isNotBlank()) {
                xz.autoListenEnabled = _snapshot.value.autoListenEnabled
                xz.connect(cfg, startListeningOnReady = true)
            } else {
                connect(context, startListeningOnReady = true)
            }
            return
        }
        xz.startListening()
    }

    fun stopListening(context: Context) {
        ensureInitialized(context)
        client?.stopListening(sendStopEvent = true)
    }

    fun abortSpeaking(context: Context) {
        ensureInitialized(context)
        client?.abortSpeaking()
        if (_snapshot.value.state == XiaozhiState.SPEAKING) {
            _snapshot.update { it.copy(state = XiaozhiState.READY) }
            notifyExternalListeners(context.applicationContext)
        }
    }

    fun disconnect(context: Context) {
        ensureInitialized(context)
        client?.disconnect()
        _snapshot.update { it.copy(state = XiaozhiState.DISCONNECTED, emotion = "", error = null) }
        notifyExternalListeners(context.applicationContext)
    }

    fun forceReconnect(context: Context) {
        ensureInitialized(context)
        client?.disconnect(silent = true)
        _snapshot.update { it.copy(state = XiaozhiState.DISCONNECTED, emotion = "", error = null) }
        connect(context, startListeningOnReady = false)
    }

    fun toggleAutoListen(context: Context): Boolean {
        ensureInitialized(context)
        val next = !_snapshot.value.autoListenEnabled
        client?.autoListenEnabled = next
        _snapshot.update { it.copy(autoListenEnabled = next) }
        return next
    }

    fun clearHistory() {
        _snapshot.update { it.copy(messages = emptyList()) }
    }

    fun submitPrompt(context: Context, rawText: String) {
        ensureInitialized(context)
        val ctx = context.applicationContext
        val prompt = rawText.trim()
        if (prompt.isBlank()) return

        appendMessage(isUser = true, text = prompt, actionTag = null)

        val intent = VoiceCommandRouter.route(prompt)
        if (intent is VoiceIntent.FreeChat) {
            val xz = client ?: return
            if (xz.isConnected()) {
                xz.sendTextUtterance(prompt)
            } else {
                val cfg = PocketCarePrefs(ctx).getXiaozhiConfig()
                if (cfg.wsUrl.isNotBlank()) {
                    xz.autoListenEnabled = _snapshot.value.autoListenEnabled
                    xz.connect(cfg, sendTextOnReady = prompt)
                } else {
                    appendMessage(
                        isUser = false,
                        text = "Ketuk karakter Xiaozhi untuk menyambung terlebih dahulu.",
                        actionTag = null
                    )
                }
            }
            return
        }

        scope.launch {
            _snapshot.update { it.copy(isProcessing = true) }
            val (tag, reply) = executeLocalIntent(ctx, intent, prompt)
            appendMessage(isUser = false, text = reply, actionTag = tag)
            _snapshot.update { it.copy(isProcessing = false) }
            notifyExternalListeners(ctx)
            onDataChanged?.invoke()
        }
    }

    private fun executeLocalIntent(ctx: Context, intent: VoiceIntent, rawPrompt: String): Pair<String, String> {
        val prefs = PocketCarePrefs(ctx)
        val linuxClient = LinuxAgentClient()
        val monitor = DeviceMonitor(ctx)
        val linuxCfg = prefs.getLinuxAgentConfig()

        return when (intent) {
            is VoiceIntent.PlayMusic -> {
                if (intent.targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "play_music", mapOf("query" to intent.query))
                    "Linux" to res.message
                } else {
                    client?.prepareForExternalMedia()
                    val msg = AndroidMediaController.playMusicOnPhone(ctx, intent.query)
                    "Musik" to msg
                }
            }
            is VoiceIntent.MediaControl -> {
                if (intent.targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "media_${intent.command}")
                    "Linux" to res.message
                } else {
                    "Musik" to AndroidMediaController.dispatchMediaKey(ctx, intent.command)
                }
            }
            is VoiceIntent.SetVolume -> {
                if (intent.targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "set_volume", mapOf("value" to intent.percent))
                    "Linux" to res.message
                } else {
                    "Volume" to AndroidMediaController.setPhoneVolume(ctx, intent.percent)
                }
            }
            is VoiceIntent.CheckStatus -> {
                if (intent.targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "system_status")
                    "Linux" to res.message
                } else {
                    val tel = monitor.readTelemetry()
                    "Perangkat" to "RAM bebas ${ByteFormatter.formatBytes(tel.ramAvailBytes)} dari ${ByteFormatter.formatBytes(tel.ramTotalBytes)}, " +
                        "storage bebas ${ByteFormatter.formatBytes(tel.storageAvailBytes)}, baterai ${tel.batteryPercent}%."
                }
            }
            is VoiceIntent.RecordFinance -> {
                recordFinanceFromVoice(ctx, intent.amount, intent.direction, intent.merchant, intent.category, rawPrompt, intent.accountId)
            }
            is VoiceIntent.LinuxAction -> {
                val extras = if (intent.appName.isNotBlank()) mapOf("app" to intent.appName) else emptyMap()
                val res = linuxClient.sendAction(linuxCfg, intent.action, extras, timeoutMs = 12_000)
                "Linux" to res.message
            }
            is VoiceIntent.DailySummary -> {
                "Rekap" to computeDailySummaryText(ctx)
            }
            is VoiceIntent.SetTimer -> {
                mainHandler.post { AndroidUtilityController.setTimer(ctx, intent.minutes, intent.label) }
                "Timer" to "Timer ${intent.minutes} menit dipasang."
            }
            is VoiceIntent.SetAlarm -> {
                mainHandler.post { AndroidUtilityController.setAlarm(ctx, intent.hour, intent.minute, intent.label) }
                "Alarm" to "Alarm pukul %02d:%02d dipasang.".format(intent.hour, intent.minute)
            }
            is VoiceIntent.ClipboardSync -> {
                if (intent.toLaptop) {
                    val txt = AndroidUtilityController.readPhoneClipboard(ctx)
                    if (txt.isBlank()) {
                        "Clipboard" to "Clipboard HP kosong."
                    } else {
                        val res = linuxClient.sendAction(linuxCfg, "clipboard_set", mapOf("text" to txt))
                        "Clipboard" to res.message
                    }
                } else {
                    val res = linuxClient.sendAction(linuxCfg, "clipboard_get")
                    if (res.ok) {
                        val clip = try { JSONObject(res.rawJson).optString("clipboard", "") } catch (_: Exception) { "" }
                        if (clip.isNotBlank()) {
                            mainHandler.post { AndroidUtilityController.writePhoneClipboard(ctx, clip) }
                            "Clipboard" to "Clipboard laptop disalin ke HP."
                        } else {
                            "Clipboard" to "Clipboard laptop kosong."
                        }
                    } else {
                        "Clipboard" to res.message
                    }
                }
            }
            is VoiceIntent.FreeChat -> "" to ""
        }
    }

    private fun executeMcpTool(ctx: Context, name: String, args: JSONObject): Pair<Boolean, String> {
        val prefs = PocketCarePrefs(ctx)
        val linuxClient = LinuxAgentClient()
        val monitor = DeviceMonitor(ctx)
        val linuxCfg = prefs.getLinuxAgentConfig()
        val targetLaptop = args.optString("target", "phone").equals("laptop", ignoreCase = true)

        val (ok, result) = when (name) {
            "play_music", "android_play_youtube" -> {
                lastMcpMusicTriggerMs = System.currentTimeMillis()
                val query = args.optString("query", "")
                if (targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "play_music", mapOf("query" to query))
                    res.ok to res.message
                } else {
                    client?.prepareForExternalMedia()
                    val msg = AndroidMediaController.playMusicOnPhone(ctx, query)
                    true to msg
                }
            }
            "control_media" -> {
                val cmd = args.optString("command", "play_pause")
                if (targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "media_$cmd")
                    res.ok to res.message
                } else {
                    true to AndroidMediaController.dispatchMediaKey(ctx, cmd)
                }
            }
            "set_volume" -> {
                val pct = args.optInt("percent", 50)
                if (targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "set_volume", mapOf("value" to pct))
                    res.ok to res.message
                } else {
                    true to AndroidMediaController.setPhoneVolume(ctx, pct)
                }
            }
            "get_device_status" -> {
                if (targetLaptop) {
                    val res = linuxClient.sendAction(linuxCfg, "system_status")
                    res.ok to res.message
                } else {
                    val tel = monitor.readTelemetry()
                    true to "RAM bebas ${ByteFormatter.formatBytes(tel.ramAvailBytes)} dari ${ByteFormatter.formatBytes(tel.ramTotalBytes)}, " +
                        "storage bebas ${ByteFormatter.formatBytes(tel.storageAvailBytes)}, baterai ${tel.batteryPercent}%."
                }
            }
            "record_finance" -> {
                lastMcpFinanceTriggerMs = System.currentTimeMillis()
                val amount = args.optLong("amount", 0L)
                val direction = args.optString("direction", "OUT").uppercase()
                val merchant = args.optString("merchant", "Transaksi Pita")
                val category = args.optString("category", "Suara")
                val account = args.optString("account", "").trim()
                if (amount <= 0L) {
                    false to "Nominal Rupiah tidak valid."
                } else {
                    val (_, msg) = recordFinanceFromVoice(ctx, amount, direction, merchant, category, "MCP Pita", account)
                    true to msg
                }
            }
            "control_linux" -> {
                val action = args.optString("action", "")
                val app = args.optString("app", "")
                val extras = if (app.isNotBlank()) mapOf("app" to app) else emptyMap()
                val res = linuxClient.sendAction(linuxCfg, action, extras)
                res.ok to res.message
            }
            "get_daily_summary" -> true to computeDailySummaryText(ctx)
            "set_alarm_or_timer" -> {
                val kind = args.optString("type", "timer").lowercase()
                val label = args.optString("label", "Xiaozhi")
                if (kind == "alarm") {
                    val h = args.optInt("hour", 7)
                    val m = args.optInt("minute", 0)
                    mainHandler.post { AndroidUtilityController.setAlarm(ctx, h, m, label) }
                    true to "Alarm pukul %02d:%02d dipasang.".format(h, m)
                } else {
                    val mins = args.optInt("minutes", 5)
                    mainHandler.post { AndroidUtilityController.setTimer(ctx, mins, label) }
                    true to "Timer $mins menit dipasang."
                }
            }
            "sync_clipboard_linux" -> {
                val dir = args.optString("direction", "to_laptop")
                if (dir == "from_laptop") {
                    val res = linuxClient.sendAction(linuxCfg, "clipboard_get")
                    val clip = try { JSONObject(res.rawJson).optString("clipboard", "") } catch (_: Exception) { "" }
                    if (res.ok && clip.isNotBlank()) {
                        mainHandler.post { AndroidUtilityController.writePhoneClipboard(ctx, clip) }
                        true to "Clipboard laptop disalin ke HP."
                    } else {
                        false to res.message
                    }
                } else {
                    val text = args.optString("text", "").ifBlank { AndroidUtilityController.readPhoneClipboard(ctx) }
                    if (text.isBlank()) false to "Clipboard HP kosong."
                    else {
                        val res = linuxClient.sendAction(linuxCfg, "clipboard_set", mapOf("text" to text))
                        res.ok to res.message
                    }
                }
            }
            "laptop_quick_action" -> {
                val act = args.optString("action", "")
                val res = linuxClient.sendAction(linuxCfg, act, timeoutMs = 12_000)
                res.ok to res.message
            }
            "log_meal" -> {
                val food = args.optString("food", "").trim()
                val calories = args.optInt("calories", 500).coerceIn(50, 3000)
                val proteinG = args.optInt("protein_g", 18).coerceIn(0, 200)
                val costRp = args.optLong("cost_rp", 0L).coerceAtLeast(0L)
                val slot = args.optString("slot", "CUSTOM").uppercase()
                if (food.isBlank()) {
                    false to "Nama makanan tidak boleh kosong."
                } else {
                    val db = PocketCareDb(ctx)
                    val iso = ByteFormatter.formatIsoNow()
                    val dateIso = iso.substring(0, 10)
                    db.insertMeal(
                        MealEntry(
                            id = UUID.randomUUID().toString(),
                            dateIso = dateIso,
                            timestamp = iso,
                            slotId = slot,
                            foodName = food,
                            calories = calories,
                            proteinG = proteinG,
                            costRp = costRp
                        )
                    )
                    if (costRp > 0L) {
                        recordFinanceFromVoice(ctx, costRp, "OUT", food, "Makan & Minum", "Bulking Xiaozhi")
                    }
                    val meals = db.listMealsForDate(dateIso)
                    val profile = prefs.getBulkingProfile()
                    val targetCal = BulkingPlanner.computeTargetCalories(profile)
                    val eatenCal = meals.sumOf { it.calories }
                    val costNote = if (costRp > 0L) " Biaya ${ByteFormatter.formatRupiah(costRp)} juga masuk Keuangan." else ""
                    true to "Tercatat $food ($calories kkal, ${proteinG}g protein). Total hari ini $eatenCal dari $targetCal kkal.$costNote"
                }
            }
            "get_meal_status" -> {
                val db = PocketCareDb(ctx)
                val dateIso = ByteFormatter.formatIsoNow().substring(0, 10)
                val meals = db.listMealsForDate(dateIso)
                val profile = prefs.getBulkingProfile()
                val targetCal = BulkingPlanner.computeTargetCalories(profile)
                val targetPro = BulkingPlanner.computeTargetProteinG(profile)
                val eatenCal = meals.sumOf { it.calories }
                val eatenPro = meals.sumOf { it.proteinG }
                val sisa = (targetCal - eatenCal).coerceAtLeast(0)
                true to "Hari ini sudah masuk $eatenCal dari target $targetCal kkal (sisa $sisa kkal) dan protein ${eatenPro}g dari ${targetPro}g."
            }
            "toggle_flashlight" -> {
                val enable = args.optBoolean("on", true)
                AndroidUtilityController.setFlashlight(ctx, enable)
            }
            "open_phone_app_or_whatsapp" -> {
                val waTarget = args.optString("whatsapp_target", "")
                val waMsg = args.optString("message", "")
                val app = args.optString("app", "")
                if (waTarget.isNotBlank() || waMsg.isNotBlank()) {
                    mainHandler.post { AndroidUtilityController.openWhatsAppDraft(ctx, waTarget, waMsg) }
                    true to "Membuka WhatsApp siap kirim pesan."
                } else {
                    var res = false to "Sebutkan nama aplikasi."
                    mainHandler.post { AndroidUtilityController.openInstalledApp(ctx, app) }
                    res = true to "Membuka aplikasi $app."
                    res
                }
            }
            "hibernate_ram_apps" -> {
                val apps = monitor.listRecentHeavyApps()
                val target = apps.firstOrNull()
                if (target == null) {
                    false to "Tidak ada aplikasi latar terdeteksi atau izin Usage Access belum aktif."
                } else {
                    val perms = monitor.checkPermissions()
                    if (perms.accessibilityHibernate) {
                        HibernateSession.arm(durationMs = 10_000L)
                    }
                    mainHandler.post {
                        try {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.parse("package:${target.packageName}")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            ctx.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                    true to "Menidurkan ${target.appName} untuk melegakan RAM."
                }
            }
            "get_weather" -> {
                val city = args.optString("city", "Yogyakarta")
                WeatherClient.fetchWeatherSummary(city)
            }
            "get_wallet_balances" -> {
                val queryAcc = args.optString("account", "").trim()
                val db = PocketCareDb(ctx)
                val entries = db.listFinance(500)
                val balances = WalletCatalog.ALL.map { spec ->
                    val base = prefs.getWalletBaseBalance(spec.id)
                    val baseTs = prefs.getWalletUpdatedAt(spec.id)
                    val delta = entries.filter {
                        WalletCatalog.matchAccountId(it.sourceApp) == spec.id && (baseTs.isBlank() || it.timestamp > baseTs)
                    }.sumOf { e ->
                        when (e.direction) {
                            "IN", "TRANSFER_IN" -> e.amount
                            "OUT", "TRANSFER_OUT" -> -e.amount
                            else -> 0L
                        }
                    }
                    spec to (base + delta).coerceAtLeast(0L)
                }
                if (queryAcc.isNotBlank()) {
                    val accId = WalletCatalog.matchAccountId(queryAcc)
                    val matched = balances.firstOrNull { it.first.id == accId }
                    if (matched != null) {
                        true to "Saldo ${matched.first.name} saat ini ${ByteFormatter.formatRupiah(matched.second)}."
                    } else {
                        false to "Dompet $queryAcc tidak ditemukan."
                    }
                } else {
                    val total = balances.sumOf { it.second }
                    val activeStr = balances.filter { it.second > 0L }.joinToString(", ") { "${it.first.name} ${ByteFormatter.formatRupiah(it.second)}" }
                    val detail = if (activeStr.isNotBlank()) " Rincian: $activeStr." else ""
                    true to "Total saldo semua dompet ${ByteFormatter.formatRupiah(total)}.$detail"
                }
            }
            "transfer_wallet" -> {
                val fromId = WalletCatalog.matchAccountId(args.optString("from_account", ""))
                val toId = WalletCatalog.matchAccountId(args.optString("to_account", ""))
                val amount = args.optLong("amount", 0L)
                if (amount <= 0L || fromId == toId) {
                    false to "Akun asal, akun tujuan, atau nominal transfer tidak valid."
                } else {
                    val db = PocketCareDb(ctx)
                    val iso = ByteFormatter.formatIsoNow()
                    val fromName = WalletCatalog.displayName(fromId)
                    val toName = WalletCatalog.displayName(toId)
                    db.insertFinance(FinanceEntry(UUID.randomUUID().toString(), iso, "TRANSFER_OUT", amount, "Transfer ke $toName", fromName, "Transfer", "Pita Voice", true))
                    db.insertFinance(FinanceEntry(UUID.randomUUID().toString(), iso, "TRANSFER_IN", amount, "Transfer dari $fromName", toName, "Transfer", "Pita Voice", true))
                    CloudSyncWorker.enqueueImmediate(ctx, prefs.getAutomationSettings().wifiOnlySync)
                    true to "Berhasil transfer ${ByteFormatter.formatRupiah(amount)} dari $fromName ke $toName."
                }
            }
            "log_weight" -> {
                val kg = args.optDouble("weight_kg", 0.0).toFloat()
                if (kg !in 25f..200f) {
                    false to "Berat badan tidak valid (harus antara 25 sampai 200 kg)."
                } else {
                    val db = PocketCareDb(ctx)
                    val dateIso = ByteFormatter.formatIsoNow().substring(0, 10)
                    db.insertWeightLog(dateIso, kg)
                    val profile = prefs.getBulkingProfile()
                    prefs.saveBulkingProfile(profile.copy(currentWeightKg = kg))
                    CloudSyncWorker.enqueueImmediate(ctx, prefs.getAutomationSettings().wifiOnlySync)
                    val diff = (profile.targetWeightKg - kg).coerceAtLeast(0f)
                    true to "Berat badan ${"%.1f".format(kg)} kg dicatat. Sisa ${"%.1f".format(diff)} kg lagi menuju target ${"%.1f".format(profile.targetWeightKg)} kg."
                }
            }
            "set_music_sleep_timer" -> {
                val mins = args.optInt("minutes", 30).coerceIn(0, 180)
                val msg = BackgroundMusicPlayer.setSleepTimer(ctx, mins)
                true to msg
            }
            "start_focus_pomodoro" -> {
                val mins = args.optInt("minutes", 25).coerceIn(5, 120)
                val playLofi = args.optBoolean("play_lofi", true)
                mainHandler.post { AndroidUtilityController.setTimer(ctx, mins, "Fokus Pomodoro Pita") }
                if (playLofi) {
                    client?.prepareForExternalMedia()
                    AndroidMediaController.playMusicOnPhone(ctx, "lofi hip hop study beats")
                }
                true to "Mode Fokus $mins menit dimulai${if (playLofi) " dengan musik lofi di latar belakang" else ""}."
            }
            "manage_notes" -> {
                val db = PocketCareDb(ctx)
                val act = args.optString("action", "list").lowercase()
                when (act) {
                    "add" -> {
                        val content = args.optString("content", "").trim()
                        if (content.isBlank()) false to "Isi catatan kosong."
                        else {
                            db.insertNote(ByteFormatter.formatIsoNow(), content)
                            CloudSyncWorker.enqueueImmediate(ctx, prefs.getAutomationSettings().wifiOnlySync)
                            true to "Catatan disimpan: $content"
                        }
                    }
                    "delete" -> {
                        val q = args.optString("query", "").trim()
                        val deleted = db.deleteNoteByQuery(q)
                        if (deleted > 0) {
                            CloudSyncWorker.enqueueImmediate(ctx, prefs.getAutomationSettings().wifiOnlySync)
                            true to "Berhasil menghapus $deleted catatan yang cocok dengan '$q'."
                        } else false to "Catatan dengan kata '$q' tidak ditemukan."
                    }
                    else -> {
                        val notes = db.listNotes(10)
                        if (notes.isEmpty()) true to "Belum ada catatan tersimpan di memori Pita."
                        else true to "Catatan kamu (${notes.size}): " + notes.mapIndexed { i, p -> "${i + 1}. ${p.second}" }.joinToString("; ")
                    }
                }
            }
            "get_daily_briefing" -> {
                val city = args.optString("city", "Yogyakarta")
                val (_, weather) = WeatherClient.fetchWeatherSummary(city)
                val tel = monitor.readTelemetry()
                val db = PocketCareDb(ctx)
                val dateIso = ByteFormatter.formatIsoNow().substring(0, 10)
                val meals = db.listMealsForDate(dateIso)
                val profile = prefs.getBulkingProfile()
                val targetCal = BulkingPlanner.computeTargetCalories(profile)
                val eatenCal = meals.sumOf { it.calories }
                val notes = db.listNotes(3)
                val noteStr = if (notes.isEmpty()) "Tidak ada catatan mendesak." else "Catatan aktif: ${notes.joinToString(", ") { it.second }}."
                val finance = computeDailySummaryText(ctx)
                true to "Briefing kamu: $weather $finance Kalori bulking $eatenCal dari $targetCal kkal. HP: RAM bebas ${ByteFormatter.formatBytes(tel.ramAvailBytes)}, storage bebas ${ByteFormatter.formatBytes(tel.storageAvailBytes)}, baterai ${tel.batteryPercent}%. $noteStr"
            }
            "laptop_power_and_display" -> {
                val act = args.optString("action", "").lowercase()
                val value = args.optInt("value", 60)
                val res = when (act) {
                    "set_brightness" -> linuxClient.sendAction(linuxCfg, "set_brightness", mapOf("value" to value))
                    "shutdown_timer" -> linuxClient.sendAction(linuxCfg, "shutdown_timer", mapOf("minutes" to value))
                    "cancel_shutdown" -> linuxClient.sendAction(linuxCfg, "cancel_shutdown")
                    else -> GasResponse(false, "Aksi $act tidak dikenal.")
                }
                res.ok to res.message
            }
            else -> false to "Tool $name tidak tersedia."
        }

        appendMessage(isUser = false, text = result, actionTag = null)
        notifyExternalListeners(ctx)
        onDataChanged?.invoke()
        return ok to result
    }

    fun computeDailySummaryText(ctx: Context): String {
        val prefs = PocketCarePrefs(ctx)
        val db = PocketCareDb(ctx)
        val gasClient = GasClient()
        val cfg = prefs.getCloudConfig()
        if (cfg.isConfigured) {
            val res = gasClient.fetchDailySummary(cfg)
            if (res.ok) {
                try {
                    val data = JSONObject(res.rawJson).optJSONObject("data")
                    if (data != null) {
                        val out = data.optLong("totalOut", 0L)
                        val inc = data.optLong("totalIn", 0L)
                        val count = data.optInt("txCount", 0)
                        val limit = data.optLong("dailyBudgetLimit", 0L)
                        val budgetNote = if (limit > 0 && out > limit) " Melebihi batas harian ${ByteFormatter.formatRupiah(limit)}." else ""
                        return "Hari ini: pengeluaran ${ByteFormatter.formatRupiah(out)}, pemasukan ${ByteFormatter.formatRupiah(inc)} ($count transaksi).$budgetNote"
                    }
                } catch (_: Exception) {
                }
            }
        }
        val todayPrefix = ByteFormatter.formatIsoNow().substring(0, 10)
        val entries = db.listFinance(100).filter { it.timestamp.startsWith(todayPrefix) }
        val totalOut = entries.filter { it.direction != "IN" }.sumOf { it.amount }
        val totalIn = entries.filter { it.direction == "IN" }.sumOf { it.amount }
        return "Hari ini: pengeluaran ${ByteFormatter.formatRupiah(totalOut)}, pemasukan ${ByteFormatter.formatRupiah(totalIn)} (${entries.size} transaksi)."
    }

    private fun resolveVoiceWalletId(
        prefs: PocketCarePrefs,
        db: PocketCareDb,
        explicitAccount: String?,
        merchant: String,
        rawNote: String
    ): String {
        val recentSpeech = if ((System.currentTimeMillis() - lastUserSpokenAtMs) <= 15_000L) lastUserSpokenText else ""
        val detected = WalletCatalog.detectMentionedAccountId(explicitAccount.orEmpty())
            ?: WalletCatalog.detectMentionedAccountId(merchant)
            ?: WalletCatalog.detectMentionedAccountId(rawNote)
            ?: WalletCatalog.detectMentionedAccountId(recentSpeech)
        if (detected != null) return detected

        val wallets = WalletBalanceCalculator.compute(prefs, db.listFinance(200))
        val tunai = wallets.firstOrNull { it.id == "TUNAI" }
        if (tunai != null && tunai.isConfigured && tunai.balance > 0L) {
            return "TUNAI"
        }
        val activeHighest = wallets
            .filter { it.isConfigured && it.balance > 0L }
            .maxByOrNull { it.balance }
        if (activeHighest != null) {
            return activeHighest.id
        }
        val anyConfigured = wallets.firstOrNull { it.isConfigured }
        return anyConfigured?.id ?: "TUNAI"
    }

    private fun recordFinanceFromVoice(
        ctx: Context,
        amount: Long,
        direction: String,
        merchant: String,
        category: String,
        rawNote: String,
        explicitAccount: String? = null
    ): Pair<String, String> {
        val db = PocketCareDb(ctx)
        val prefs = PocketCarePrefs(ctx)
        val iso = ByteFormatter.formatIsoNow()
        val resolvedAccountId = resolveVoiceWalletId(prefs, db, explicitAccount, merchant, rawNote)
        val walletName = WalletCatalog.displayName(resolvedAccountId)
        val entry = FinanceEntry(
            id = UUID.randomUUID().toString(),
            timestamp = iso,
            direction = direction,
            amount = amount,
            merchant = merchant,
            sourceApp = walletName,
            category = category,
            rawNote = rawNote.take(200),
            synced = false
        )
        db.insertFinance(entry)
        val updatedWallet = WalletBalanceCalculator.compute(prefs, db.listFinance(200))
            .firstOrNull { it.id == resolvedAccountId }
        val label = if (direction == "IN") "pemasukan" else "pengeluaran"
        db.logActivity(iso, "Pita", "Catat $label $walletName (${ByteFormatter.formatRupiah(amount)})", merchant)
        CloudSyncWorker.enqueueImmediate(ctx, prefs.getAutomationSettings().wifiOnlySync)
        val balanceSuffix = if (updatedWallet != null && updatedWallet.isConfigured) {
            " Sisa saldo $walletName sekarang ${ByteFormatter.formatRupiah(updatedWallet.balance)}."
        } else {
            ""
        }
        return "Sheets" to "Tercatat $label ${ByteFormatter.formatRupiah(amount)} untuk $merchant dari $walletName.$balanceSuffix"
    }

    private fun scheduleSttFallbackIfNeeded(ctx: Context, spokenText: String) {
        val intent = VoiceCommandRouter.route(spokenText)
        val isMusic = intent is VoiceIntent.PlayMusic || intent is VoiceIntent.MediaControl
        val isFinance = intent is VoiceIntent.RecordFinance
        if (!isMusic && !isFinance) return
        val triggerAt = System.currentTimeMillis()
        scope.launch {
            kotlinx.coroutines.delay(if (isFinance) 2500 else 1500)
            if (isMusic && lastMcpMusicTriggerMs >= triggerAt) return@launch
            if (isFinance && lastMcpFinanceTriggerMs >= triggerAt) return@launch
            val (tag, reply) = executeLocalIntent(ctx, intent, spokenText)
            if (reply.isNotBlank()) {
                appendMessage(isUser = false, text = reply, actionTag = tag.ifBlank { if (isFinance) "Dompet" else "Musik" })
                notifyExternalListeners(ctx)
                onDataChanged?.invoke()
            }
        }
    }

    private fun appendMessage(isUser: Boolean, text: String, actionTag: String?) {
        val msg = VoiceMessage(
            id = UUID.randomUUID().toString(),
            isUser = isUser,
            text = text,
            actionTag = actionTag,
            timestamp = ByteFormatter.formatIsoNow()
        )
        _snapshot.update { it.copy(messages = (it.messages + msg).takeLast(50)) }
    }

    private fun notifyExternalListeners(ctx: Context) {
        val snap = _snapshot.value
        val lastLine = snap.messages.lastOrNull()?.text
        onStateUpdatedForService?.invoke(snap.state, lastLine)
        mainHandler.post {
            XiaozhiWidgetProvider.updateAll(ctx)
            PocketCareWidgetProvider.updateAll(ctx)
        }
    }
}
