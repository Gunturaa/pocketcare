package com.gunturaa.pocketcare.data

import android.content.Context
import android.os.Build

class PocketCarePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("pocketcare_prefs", Context.MODE_PRIVATE)

    init {
        if (!prefs.getBoolean(KEY_UI_MIGRATED_V4, false)) {
            prefs.edit()
                .putBoolean(KEY_DARK_THEME, false)
                .putString(KEY_THEME_PRESET, AppThemePreset.MONOKROM.id)
                .putString(KEY_PITA_STYLE, PitaAvatarStyle.DROPLET.id)
                .putString(KEY_PITA_COLOR, PitaAvatarColor.AUTO.id)
                .putBoolean(KEY_UI_MIGRATED_V4, true)
                .apply()
        }
    }

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var themePreset: AppThemePreset
        get() = AppThemePreset.fromId(prefs.getString(KEY_THEME_PRESET, AppThemePreset.MONOKROM.id))
        set(value) = prefs.edit().putString(KEY_THEME_PRESET, value.id).apply()

    var pitaStyle: PitaAvatarStyle
        get() = PitaAvatarStyle.fromId(prefs.getString(KEY_PITA_STYLE, PitaAvatarStyle.DROPLET.id))
        set(value) = prefs.edit().putString(KEY_PITA_STYLE, value.id).apply()

    var pitaColor: PitaAvatarColor
        get() = PitaAvatarColor.fromId(prefs.getString(KEY_PITA_COLOR, PitaAvatarColor.AUTO.id))
        set(value) = prefs.edit().putString(KEY_PITA_COLOR, value.id).apply()

    var appLanguage: AppLanguage
        get() = AppLanguage.fromCode(prefs.getString(KEY_APP_LANG, AppLanguage.ID.code))
        set(value) = prefs.edit().putString(KEY_APP_LANG, value.code).apply()

    var hideBalance: Boolean
        get() = prefs.getBoolean(KEY_HIDE_BALANCE, false)
        set(value) = prefs.edit().putBoolean(KEY_HIDE_BALANCE, value).apply()

    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "Guntur")?.ifBlank { "Guntur" } ?: "Guntur"
        set(value) = prefs.edit().putString(KEY_USER_NAME, value.trim().ifBlank { "Guntur" }).apply()

    var onboardingCompleted: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDING_DONE, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDING_DONE, value).apply()

    var customBgPath: String
        get() = prefs.getString(KEY_CUSTOM_BG_PATH, "") ?: ""
        set(value) = prefs.edit().putString(KEY_CUSTOM_BG_PATH, value).apply()

    var customBgOpacity: Float
        get() = prefs.getFloat(KEY_CUSTOM_BG_OPACITY, 0.45f).coerceIn(0.15f, 0.85f)
        set(value) = prefs.edit().putFloat(KEY_CUSTOM_BG_OPACITY, value.coerceIn(0.15f, 0.85f)).apply()

    var shakeToTalkEnabled: Boolean
        get() = prefs.getBoolean(KEY_SHAKE_TO_TALK, true)
        set(value) = prefs.edit().putBoolean(KEY_SHAKE_TO_TALK, value).apply()

    var biometricLockEnabled: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_LOCK, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_LOCK, value).apply()

    var biometricLockAppWide: Boolean
        get() = prefs.getBoolean(KEY_BIOMETRIC_APP_WIDE, false)
        set(value) = prefs.edit().putBoolean(KEY_BIOMETRIC_APP_WIDE, value).apply()

    fun getCloudConfig(): CloudConfig = CloudConfig(
        gasUrl = prefs.getString(KEY_GAS_URL, "") ?: "",
        apiToken = prefs.getString(KEY_API_TOKEN, "") ?: "",
        deviceName = prefs.getString(KEY_DEVICE_NAME, "${Build.MANUFACTURER} ${Build.MODEL}") ?: "Android"
    )

    fun saveCloudConfig(config: CloudConfig) {
        prefs.edit()
            .putString(KEY_GAS_URL, config.gasUrl.trim())
            .putString(KEY_API_TOKEN, config.apiToken.trim())
            .putString(KEY_DEVICE_NAME, config.deviceName.trim().ifBlank { Build.MODEL })
            .apply()
    }

    fun getAutomationSettings(): AutomationSettings = AutomationSettings(
        financeListenerEnabled = prefs.getBoolean(KEY_FINANCE_ENABLED, true),
        phishingGuardEnabled = prefs.getBoolean(KEY_PHISHING_ENABLED, true),
        lowRamAlertEnabled = prefs.getBoolean(KEY_LOW_RAM_ALERT, true),
        lowRamThresholdMb = prefs.getInt(KEY_LOW_RAM_THRESHOLD_MB, 450),
        wifiOnlySync = prefs.getBoolean(KEY_WIFI_ONLY_SYNC, false),
        dailyCleanupReminder = prefs.getBoolean(KEY_DAILY_REMINDER, true)
    )

    fun saveAutomationSettings(settings: AutomationSettings) {
        prefs.edit()
            .putBoolean(KEY_FINANCE_ENABLED, settings.financeListenerEnabled)
            .putBoolean(KEY_PHISHING_ENABLED, settings.phishingGuardEnabled)
            .putBoolean(KEY_LOW_RAM_ALERT, settings.lowRamAlertEnabled)
            .putInt(KEY_LOW_RAM_THRESHOLD_MB, settings.lowRamThresholdMb)
            .putBoolean(KEY_WIFI_ONLY_SYNC, settings.wifiOnlySync)
            .putBoolean(KEY_DAILY_REMINDER, settings.dailyCleanupReminder)
            .apply()
    }

    fun addFreedBytes(bytes: Long) {
        val current = prefs.getLong(KEY_FREED_BYTES_TOTAL, 0L)
        prefs.edit().putLong(KEY_FREED_BYTES_TOTAL, current + bytes.coerceAtLeast(0L)).apply()
    }

    fun getFreedBytesTotal(): Long = prefs.getLong(KEY_FREED_BYTES_TOTAL, 0L)

    fun getLinuxAgentConfig(): LinuxAgentConfig = LinuxAgentConfig(
        agentUrl = prefs.getString(KEY_LINUX_URL, "") ?: "",
        token = prefs.getString(KEY_LINUX_TOKEN, "") ?: ""
    )

    fun saveLinuxAgentConfig(config: LinuxAgentConfig) {
        prefs.edit()
            .putString(KEY_LINUX_URL, config.agentUrl.trim().trimEnd('/'))
            .putString(KEY_LINUX_TOKEN, config.token.trim())
            .apply()
    }

    fun getXiaozhiConfig(): XiaozhiConfig {
        var devId = prefs.getString(KEY_XZ_DEVICE_ID, "") ?: ""
        if (devId.isBlank()) {
            devId = generateVirtualMac()
            prefs.edit().putString(KEY_XZ_DEVICE_ID, devId).apply()
        }
        var cliId = prefs.getString(KEY_XZ_CLIENT_ID, "") ?: ""
        if (cliId.isBlank()) {
            cliId = java.util.UUID.randomUUID().toString()
            prefs.edit().putString(KEY_XZ_CLIENT_ID, cliId).apply()
        }
        return XiaozhiConfig(
            otaUrl = prefs.getString(KEY_XZ_OTA_URL, DEFAULT_XIAOZHI_OTA) ?: DEFAULT_XIAOZHI_OTA,
            deviceId = devId,
            clientId = cliId,
            wsUrl = prefs.getString(KEY_XZ_WS_URL, "") ?: "",
            wsToken = prefs.getString(KEY_XZ_WS_TOKEN, "") ?: ""
        )
    }

    fun saveXiaozhiConfig(config: XiaozhiConfig) {
        prefs.edit()
            .putString(KEY_XZ_OTA_URL, config.otaUrl.trim().ifBlank { DEFAULT_XIAOZHI_OTA })
            .putString(KEY_XZ_DEVICE_ID, config.deviceId.trim())
            .putString(KEY_XZ_CLIENT_ID, config.clientId.trim())
            .putString(KEY_XZ_WS_URL, config.wsUrl.trim())
            .putString(KEY_XZ_WS_TOKEN, config.wsToken.trim())
            .apply()
    }

    fun getWalletBaseBalance(accountId: String): Long =
        prefs.getLong("${KEY_WALLET_BASE_PREFIX}${accountId.uppercase()}", 0L)

    fun isWalletConfigured(accountId: String): Boolean =
        prefs.contains("${KEY_WALLET_BASE_PREFIX}${accountId.uppercase()}")

    fun getWalletUpdatedAt(accountId: String): String =
        prefs.getString("${KEY_WALLET_TS_PREFIX}${accountId.uppercase()}", "") ?: ""

    fun setWalletBaseBalance(accountId: String, amount: Long, updatedAtIso: String) {
        val key = accountId.uppercase()
        prefs.edit()
            .putLong("${KEY_WALLET_BASE_PREFIX}$key", amount.coerceAtLeast(0L))
            .putString("${KEY_WALLET_TS_PREFIX}$key", updatedAtIso)
            .apply()
    }

    fun getBulkingProfile(): BulkingProfile = BulkingProfile(
        currentWeightKg = prefs.getFloat(KEY_BULK_WEIGHT_KG, 52f),
        targetWeightKg = prefs.getFloat(KEY_BULK_TARGET_KG, 62f),
        heightCm = prefs.getInt(KEY_BULK_HEIGHT_CM, 170),
        dailyBudgetRp = prefs.getInt(KEY_BULK_BUDGET_RP, 50_000),
        menuVariant = prefs.getInt(KEY_BULK_VARIANT, 0)
    )

    fun saveBulkingProfile(profile: BulkingProfile) {
        prefs.edit()
            .putFloat(KEY_BULK_WEIGHT_KG, profile.currentWeightKg.coerceIn(25f, 200f))
            .putFloat(KEY_BULK_TARGET_KG, profile.targetWeightKg.coerceIn(30f, 220f))
            .putInt(KEY_BULK_HEIGHT_CM, profile.heightCm.coerceIn(120, 230))
            .putInt(KEY_BULK_BUDGET_RP, profile.dailyBudgetRp)
            .putInt(KEY_BULK_VARIANT, profile.menuVariant)
            .apply()
    }

    private fun generateVirtualMac(): String {
        val rnd = java.security.SecureRandom()
        val bytes = ByteArray(6)
        rnd.nextBytes(bytes)
        // Locally administered unicast MAC (bit 1 set, bit 0 clear) matching ESP32 format.
        bytes[0] = ((bytes[0].toInt() and 0xFC) or 0x02).toByte()
        return bytes.joinToString(":") { "%02x".format(it) }
    }

    companion object {
        const val DEFAULT_XIAOZHI_OTA = "https://api.tenclass.net/xiaozhi/ota/"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_UI_MIGRATED_V4 = "ui_migrated_v4_editorial"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_PITA_STYLE = "pita_avatar_style"
        private const val KEY_PITA_COLOR = "pita_avatar_color"
        private const val KEY_APP_LANG = "app_language"
        private const val KEY_HIDE_BALANCE = "hide_balance"
        private const val KEY_USER_NAME = "user_nickname"
        private const val KEY_ONBOARDING_DONE = "onboarding_done_v4"
        private const val KEY_CUSTOM_BG_PATH = "custom_bg_path"
        private const val KEY_CUSTOM_BG_OPACITY = "custom_bg_opacity"
        private const val KEY_SHAKE_TO_TALK = "shake_to_talk_enabled"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock_enabled"
        private const val KEY_BIOMETRIC_APP_WIDE = "biometric_lock_app_wide"
        private const val KEY_GAS_URL = "gas_url"
        private const val KEY_API_TOKEN = "api_token"
        private const val KEY_DEVICE_NAME = "device_name"
        private const val KEY_FINANCE_ENABLED = "finance_enabled"
        private const val KEY_PHISHING_ENABLED = "phishing_enabled"
        private const val KEY_LOW_RAM_ALERT = "low_ram_alert"
        private const val KEY_LOW_RAM_THRESHOLD_MB = "low_ram_threshold_mb"
        private const val KEY_WIFI_ONLY_SYNC = "wifi_only_sync"
        private const val KEY_DAILY_REMINDER = "daily_reminder"
        private const val KEY_FREED_BYTES_TOTAL = "freed_bytes_total"
        private const val KEY_LINUX_URL = "linux_agent_url"
        private const val KEY_LINUX_TOKEN = "linux_agent_token"
        private const val KEY_XZ_OTA_URL = "xiaozhi_ota_url"
        private const val KEY_XZ_DEVICE_ID = "xiaozhi_device_id"
        private const val KEY_XZ_CLIENT_ID = "xiaozhi_client_id"
        private const val KEY_XZ_WS_URL = "xiaozhi_ws_url"
        private const val KEY_XZ_WS_TOKEN = "xiaozhi_ws_token"
        private const val KEY_WALLET_BASE_PREFIX = "wallet_base_"
        private const val KEY_WALLET_TS_PREFIX = "wallet_ts_"
        private const val KEY_BULK_WEIGHT_KG = "bulking_weight_kg"
        private const val KEY_BULK_TARGET_KG = "bulking_target_kg"
        private const val KEY_BULK_HEIGHT_CM = "bulking_height_cm"
        private const val KEY_BULK_BUDGET_RP = "bulking_budget_rp"
        private const val KEY_BULK_VARIANT = "bulking_menu_variant"
    }
}
