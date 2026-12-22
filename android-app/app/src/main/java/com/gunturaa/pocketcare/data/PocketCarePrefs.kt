package com.gunturaa.pocketcare.data

import android.content.Context
import android.os.Build

class PocketCarePrefs(context: Context) {
    private val prefs = context.getSharedPreferences("pocketcare_prefs", Context.MODE_PRIVATE)

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, false)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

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

    fun getAiConfig(): AiAssistantConfig = AiAssistantConfig(
        geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, "") ?: "",
        autoSpeakReplies = prefs.getBoolean(KEY_AUTO_SPEAK, true)
    )

    fun saveAiConfig(config: AiAssistantConfig) {
        prefs.edit()
            .putString(KEY_GEMINI_API_KEY, config.geminiApiKey.trim())
            .putBoolean(KEY_AUTO_SPEAK, config.autoSpeakReplies)
            .apply()
    }

    companion object {
        private const val KEY_DARK_THEME = "dark_theme"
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
        private const val KEY_GEMINI_API_KEY = "gemini_api_key"
        private const val KEY_AUTO_SPEAK = "auto_speak_replies"
    }
}
