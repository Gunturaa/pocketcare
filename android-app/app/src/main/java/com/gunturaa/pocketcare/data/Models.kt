package com.gunturaa.pocketcare.data

enum class AppLanguage(val code: String, val label: String) {
    ID("id", "Indonesia"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ID
    }
}

enum class AppTab(val label: String, val labelEn: String) {
    HOME("Beranda", "Home"),
    STORAGE("Penyimpanan", "Storage"),
    RAM("RAM", "RAM"),
    FINANCE("Dompet", "Wallet"),
    CHAT("Pita", "Pita");

    fun labelFor(lang: AppLanguage): String = if (lang == AppLanguage.EN) labelEn else label
}

enum class WalletKind(val label: String) {
    BANK("Bank"),
    EWALLET("E-Wallet"),
    CASH("Tunai")
}

data class WalletSpec(
    val id: String,
    val name: String,
    val kind: WalletKind
)

data class WalletAccount(
    val id: String,
    val name: String,
    val kind: WalletKind,
    val balance: Long,
    val isConfigured: Boolean,
    val txCount: Int
)

object WalletCatalog {
    val ALL: List<WalletSpec> = listOf(
        WalletSpec("BCA", "BCA", WalletKind.BANK),
        WalletSpec("BRI", "BRI", WalletKind.BANK),
        WalletSpec("MANDIRI", "Mandiri", WalletKind.BANK),
        WalletSpec("BNI", "BNI", WalletKind.BANK),
        WalletSpec("SEABANK", "SeaBank", WalletKind.BANK),
        WalletSpec("JAGO", "Bank Jago", WalletKind.BANK),
        WalletSpec("DANA", "DANA", WalletKind.EWALLET),
        WalletSpec("GOPAY", "GoPay", WalletKind.EWALLET),
        WalletSpec("OVO", "OVO", WalletKind.EWALLET),
        WalletSpec("SHOPEEPAY", "ShopeePay", WalletKind.EWALLET),
        WalletSpec("TUNAI", "Tunai", WalletKind.CASH)
    )

    fun matchAccountId(sourceApp: String): String {
        return detectMentionedAccountId(sourceApp) ?: "TUNAI"
    }

    fun detectMentionedAccountId(text: String): String? {
        val s = text.lowercase().trim()
        if (s.isBlank()) return null
        return when {
            Regex("\\bbca\\b").containsMatchIn(s) || s.contains("mbca") -> "BCA"
            Regex("\\bbri\\b").containsMatchIn(s) || s.contains("brimo") -> "BRI"
            s.contains("mandiri") || s.contains("livin") -> "MANDIRI"
            Regex("\\bbni\\b").containsMatchIn(s) || s.contains("wondr") -> "BNI"
            s.contains("seabank") || s.contains("sea bank") -> "SEABANK"
            Regex("\\bjago\\b").containsMatchIn(s) -> "JAGO"
            Regex("\\bdana\\b").containsMatchIn(s) -> "DANA"
            s.contains("gopay") || s.contains("gojek") -> "GOPAY"
            Regex("\\bovo\\b").containsMatchIn(s) -> "OVO"
            s.contains("shopee") || Regex("\\bspay\\b").containsMatchIn(s) -> "SHOPEEPAY"
            s.contains("tunai") || Regex("\\bcash\\b").containsMatchIn(s) -> "TUNAI"
            else -> null
        }
    }

    fun displayName(accountId: String): String {
        return ALL.firstOrNull { it.id.equals(accountId, ignoreCase = true) }?.name ?: accountId
    }
}

data class DeviceTelemetry(
    val ramTotalBytes: Long,
    val ramAvailBytes: Long,
    val isLowMemory: Boolean,
    val storageTotalBytes: Long,
    val storageAvailBytes: Long,
    val batteryPercent: Int,
    val isWifiConnected: Boolean
) {
    val ramUsedBytes: Long get() = (ramTotalBytes - ramAvailBytes).coerceAtLeast(0L)
    val storageUsedBytes: Long get() = (storageTotalBytes - storageAvailBytes).coerceAtLeast(0L)
    val ramUsedFraction: Float
        get() = if (ramTotalBytes > 0) ramUsedBytes.toFloat() / ramTotalBytes.toFloat() else 0f
    val storageUsedFraction: Float
        get() = if (storageTotalBytes > 0) storageUsedBytes.toFloat() / storageTotalBytes.toFloat() else 0f
}

enum class StorageCategory(val label: String, val folderSlug: String) {
    LARGE("File Besar", "LargeFiles"),
    APK("APK Bekas", "ApkArchive"),
    SCREENSHOT("Screenshot Lama", "Screenshots"),
    WHATSAPP("Media WhatsApp", "WhatsApp"),
    DUPLICATE("Duplikat", "Duplicates")
}

data class ScannedFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val category: StorageCategory,
    val mimeType: String
)

data class StorageScanResult(
    val files: List<ScannedFile>,
    val scannedCount: Int,
    val durationMs: Long
) {
    val totalReclaimableBytes: Long get() = files.sumOf { it.sizeBytes }
    fun byCategory(category: StorageCategory): List<ScannedFile> = files.filter { it.category == category }
}

data class BackgroundAppInfo(
    val packageName: String,
    val appName: String,
    val lastUsedMs: Long,
    val foregroundMinutes24h: Long
)

data class FinanceEntry(
    val id: String,
    val timestamp: String,
    val direction: String, // "OUT" or "IN"
    val amount: Long,
    val merchant: String,
    val sourceApp: String,
    val category: String,
    val rawNote: String,
    val synced: Boolean
)

data class SecurityAlert(
    val id: String,
    val timestamp: String,
    val severity: String,
    val sourceApp: String,
    val reason: String,
    val snippet: String,
    val synced: Boolean
)

data class ActivityLogEntry(
    val id: Long,
    val timestamp: String,
    val module: String,
    val title: String,
    val detail: String
)

data class CloudConfig(
    val gasUrl: String,
    val apiToken: String,
    val deviceName: String
) {
    val isConfigured: Boolean
        get() = gasUrl.startsWith("https://script.google.com/") && apiToken.isNotBlank()
}

data class AutomationSettings(
    val financeListenerEnabled: Boolean,
    val phishingGuardEnabled: Boolean,
    val lowRamAlertEnabled: Boolean,
    val lowRamThresholdMb: Int,
    val wifiOnlySync: Boolean,
    val dailyCleanupReminder: Boolean
)

data class PermissionStatus(
    val storageAccess: Boolean,
    val usageStatsAccess: Boolean,
    val notificationListener: Boolean,
    val accessibilityHibernate: Boolean,
    val postNotifications: Boolean,
    val recordAudio: Boolean = false
)

data class LinuxAgentConfig(
    val agentUrl: String,
    val token: String
) {
    val isConfigured: Boolean
        get() = (agentUrl.startsWith("http://") || agentUrl.startsWith("https://")) && token.isNotBlank()
}

data class XiaozhiConfig(
    val otaUrl: String,
    val deviceId: String,
    val clientId: String,
    val wsUrl: String,
    val wsToken: String
)

enum class AppThemePreset(val id: String, val label: String) {
    MONOKROM("MONOKROM", "Editorial"),
    VIOLET("VIOLET", "Violet Glow"),
    MATCHA("MATCHA", "Matcha"),
    SAMUDRA("SAMUDRA", "Samudra"),
    SENJA("SENJA", "Senja");

    companion object {
        fun fromId(id: String?): AppThemePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: MONOKROM
    }
}

enum class PitaAvatarStyle(val id: String, val label: String) {
    DROPLET("DROPLET", "Tetes 3D"),
    CAT("CAT", "Kucing 3D"),
    ROBOT("ROBOT", "Robot 3D"),
    ORB("ORB", "Bulan 3D");

    companion object {
        fun fromId(id: String?): PitaAvatarStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DROPLET
    }
}

enum class PitaAvatarColor(val id: String, val label: String, val hex: Long) {
    AUTO("AUTO", "Tema", 0L),
    OBSIDIAN("OBSIDIAN", "Hitam", 0xFF18181BL),
    MATCHA("MATCHA", "Matcha", 0xFF15803DL),
    SKY("SKY", "Biru", 0xFF1D4ED8L),
    ROSE("ROSE", "Pink Pita", 0xFFBE185DL);

    companion object {
        fun fromId(id: String?): PitaAvatarColor =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: AUTO
    }
}

enum class XiaozhiState(val label: String) {
    DISCONNECTED("Terputus"),
    CHECKING_OTA("Cek OTA"),
    AWAITING_ACTIVATION("Aktivasi 6 Digit"),
    CONNECTING("Menyambung"),
    READY("Terhubung"),
    LISTENING("Mendengarkan"),
    SPEAKING("Pita Bicara")
}

data class VoiceMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val actionTag: String? = null,
    val timestamp: String
)

data class OffloadResult(
    val ok: Boolean,
    val fileId: String = "",
    val fileUrl: String = "",
    val error: String = ""
)

data class GasResponse(
    val ok: Boolean,
    val message: String,
    val rawJson: String = ""
)

data class BulkingProfile(
    val currentWeightKg: Float = 52f,
    val targetWeightKg: Float = 62f,
    val heightCm: Int = 170,
    val dailyBudgetRp: Int = 50_000,
    val menuVariant: Int = 0
)

data class MealEntry(
    val id: String,
    val dateIso: String, // YYYY-MM-DD
    val timestamp: String,
    val slotId: String,
    val foodName: String,
    val calories: Int,
    val proteinG: Int,
    val costRp: Long
)

data class WeightLogEntry(
    val id: Long,
    val dateIso: String,
    val weightKg: Float
)

data class PitaNoteEntry(
    val id: Long,
    val timestamp: String,
    val content: String
)

data class CloudWalletSnapshot(
    val id: String,
    val name: String,
    val kind: String,
    val balance: Long,
    val isConfigured: Boolean,
    val updatedAt: String
)

data class CloudSnapshot(
    val wallets: List<CloudWalletSnapshot>,
    val finance: List<FinanceEntry>,
    val weights: List<WeightLogEntry>,
    val meals: List<MealEntry>,
    val notes: List<PitaNoteEntry>
)
