package com.gunturaa.pocketcare.core

data class PhishingFinding(
    val severity: String, // "HIGH" or "MEDIUM"
    val reason: String
)

object PhishingDetector {

    private val MONITORED_CHAT_PACKAGES = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.telegram.messenger",
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging"
    )

    private val APK_PATTERN = Regex("\\b\\S+\\.apk\\b", RegexOption.IGNORE_CASE)
    private val URL_PATTERN = Regex("https?://\\S+", RegexOption.IGNORE_CASE)

    private val SCAM_LURE_KEYWORDS = listOf(
        "undangan nikah",
        "undangan pernikahan",
        "lihat paket",
        "cek resi",
        "foto paket",
        "surat tilang",
        "etilang",
        "e-tilang",
        "tagihan bpjs",
        "tarif transaksi baru",
        "rekening anda diblokir",
        "hadiah undian"
    )

    private val RISKY_SHORTENERS = listOf(
        "bit.ly/", "tinyurl.com/", "s.id/", "cutt.ly/", "t.ly/", "shorturl.at/"
    )

    fun isMonitoredChatPackage(packageName: String): Boolean = MONITORED_CHAT_PACKAGES.contains(packageName)

    fun inspect(packageName: String, title: String, text: String): PhishingFinding? {
        if (!isMonitoredChatPackage(packageName)) return null
        val combined = "$title $text".trim()
        if (combined.isBlank()) return null

        val lower = combined.lowercase()
        val hasApk = APK_PATTERN.containsMatchIn(combined)
        val matchedLure = SCAM_LURE_KEYWORDS.firstOrNull { lower.contains(it) }
        val hasUrl = URL_PATTERN.containsMatchIn(combined)
        val hasRiskyShortener = RISKY_SHORTENERS.any { lower.contains(it) }

        return when {
            hasApk && matchedLure != null -> PhishingFinding(
                severity = "HIGH",
                reason = "Indikasi penipuan file .apk bermodus \"$matchedLure\""
            )
            hasApk -> PhishingFinding(
                severity = "HIGH",
                reason = "Kiriman file .apk terdeteksi di pesan chat (risiko malware)"
            )
            matchedLure != null && (hasUrl || hasRiskyShortener) -> PhishingFinding(
                severity = "HIGH",
                reason = "Tautan mencurigakan disertai pola penipuan \"$matchedLure\""
            )
            hasRiskyShortener && (lower.contains("verifikasi") || lower.contains("otp") || lower.contains("saldo")) -> PhishingFinding(
                severity = "MEDIUM",
                reason = "Tautan singkat disertai permintaan verifikasi/OTP"
            )
            else -> null
        }
    }
}
