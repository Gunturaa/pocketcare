package com.gunturaa.pocketcare.core

import com.gunturaa.pocketcare.data.WalletCatalog

sealed class VoiceIntent {
    data class PlayMusic(val query: String, val targetLaptop: Boolean) : VoiceIntent()
    data class MediaControl(val command: String, val targetLaptop: Boolean) : VoiceIntent()
    data class SetVolume(val percent: Int, val targetLaptop: Boolean) : VoiceIntent()
    data class CheckStatus(val targetLaptop: Boolean) : VoiceIntent()
    data class RecordFinance(
        val amount: Long,
        val direction: String,
        val merchant: String,
        val category: String,
        val accountId: String? = null
    ) : VoiceIntent()
    data class LinuxAction(val action: String, val appName: String = "") : VoiceIntent()
    data class DailySummary(val unused: Boolean = false) : VoiceIntent()
    data class SetTimer(val minutes: Int, val label: String) : VoiceIntent()
    data class SetAlarm(val hour: Int, val minute: Int, val label: String) : VoiceIntent()
    data class ClipboardSync(val toLaptop: Boolean) : VoiceIntent()
    data class FreeChat(val prompt: String) : VoiceIntent()
}

object VoiceCommandRouter {

    private val VOLUME_NUM_REGEX = Regex("(\\d{1,3})\\s*%?")
    private val RUPIAH_WORD_REGEX = Regex(
        pattern = "(?:rp\\.?\\s*)?(\\d+(?:[.,]\\d+)?)\\s*(juta|jt|ribu|rb|k)?\\b",
        option = RegexOption.IGNORE_CASE
    )

    fun route(rawInput: String): VoiceIntent {
        val text = rawInput.trim()
        val lower = text.lowercase()
        val targetLaptop = lower.contains("laptop") || lower.contains("linux") || lower.contains("pc") || lower.contains("komputer")

        // 1. Linux specific power / presentation / screenshot / clipboard / app commands
        if (lower.contains("boss key") || (targetLaptop && lower.contains("mute") && lower.contains("kunci"))) {
            return VoiceIntent.LinuxAction("boss_key")
        }
        if (lower.contains("screenshot") && targetLaptop) {
            return VoiceIntent.LinuxAction("screenshot")
        }
        if (lower.contains("slide berikutnya") || lower.contains("next slide")) {
            return VoiceIntent.LinuxAction("slide_next")
        }
        if (lower.contains("slide sebelumnya") || lower.contains("prev slide")) {
            return VoiceIntent.LinuxAction("slide_prev")
        }
        if (lower.contains("clipboard")) {
            val fromLaptop = lower.contains("ambil") || lower.contains("dari laptop")
            return VoiceIntent.ClipboardSync(toLaptop = !fromLaptop)
        }
        if (lower.contains("rekap") || (lower.contains("pengeluaran") && lower.contains("hari ini"))) {
            return VoiceIntent.DailySummary()
        }
        if (lower.contains("timer")) {
            val min = VOLUME_NUM_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (min != null && min > 0) {
                return VoiceIntent.SetTimer(min, text)
            }
        }
        if (lower.contains("alarm")) {
            val timeMatch = Regex("(\\d{1,2})[:.](\\d{2})").find(lower)
            if (timeMatch != null) {
                val h = timeMatch.groupValues[1].toIntOrNull() ?: 7
                val m = timeMatch.groupValues[2].toIntOrNull() ?: 0
                return VoiceIntent.SetAlarm(h, m, text)
            }
        }
        if (targetLaptop && (lower.contains("kunci") || lower.contains("lock"))) {
            return VoiceIntent.LinuxAction("lock_screen")
        }
        if (targetLaptop && (lower.contains("tidur") || lower.contains("sleep") || lower.contains("suspend"))) {
            return VoiceIntent.LinuxAction("suspend")
        }
        if (targetLaptop && (lower.contains("buka") || lower.contains("open"))) {
            val app = when {
                lower.contains("spotify") -> "spotify"
                lower.contains("chrome") || lower.contains("browser") -> "chrome"
                lower.contains("vscode") || lower.contains("vs code") || lower.contains("code") -> "vscode"
                lower.contains("terminal") -> "terminal"
                lower.contains("file") || lower.contains("folder") -> "files"
                else -> ""
            }
            if (app.isNotBlank()) return VoiceIntent.LinuxAction("open_app", app)
        }

        // 2. Finance recording via voice (e.g. "catat pengeluaran 25 ribu beli kopi pakai dana")
        val isFinanceCmd = lower.contains("catat") ||
            lower.contains("pengeluaran") ||
            lower.contains("pemasukan") ||
            lower.contains("jajan") ||
            lower.contains("bayar ") ||
            lower.startsWith("keluar ") ||
            lower.startsWith("masuk ")
        if (isFinanceCmd) {
            val parsed = parseFinanceUtterance(text)
            if (parsed != null) return parsed
        }

        // 3. Volume control
        if (lower.contains("volume") || lower.contains("suara ")) {
            val num = VOLUME_NUM_REGEX.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (num != null) {
                return VoiceIntent.SetVolume(num.coerceIn(0, 100), targetLaptop)
            }
        }

        // 4. Media transport controls
        if (lower.contains("pause") || lower.contains("jeda") || lower.contains("stop musik") || lower.contains("berhenti musik")) {
            return VoiceIntent.MediaControl("play_pause", targetLaptop)
        }
        if (lower.contains("lanjut lagu") || lower.contains("lagu berikutnya") || lower.contains("next lagu") || lower.contains("next musik")) {
            return VoiceIntent.MediaControl("next", targetLaptop)
        }
        if (lower.contains("lagu sebelumnya") || lower.contains("prev lagu")) {
            return VoiceIntent.MediaControl("prev", targetLaptop)
        }

        // 5. Play music query
        val playTriggers = listOf("putar lagu", "putarkan lagu", "putar musik", "putarkan musik", "setel lagu", "setel musik", "play music", "play song", "putar ")
        val matchedPlay = playTriggers.firstOrNull { lower.contains(it) }
        if (matchedPlay != null) {
            val idx = lower.indexOf(matchedPlay) + matchedPlay.length
            val query = text.substring(idx)
                .replace(Regex("\\b(di\\s+)?(laptop|linux|pc|komputer|hp|handphone|spotify|youtube)\\b", RegexOption.IGNORE_CASE), "")
                .trim()
            return VoiceIntent.PlayMusic(query = query, targetLaptop = targetLaptop)
        }

        // 6. Device / Laptop telemetry check
        if (lower.contains("cek ram") || lower.contains("sisa ram") || lower.contains("cek memori") ||
            lower.contains("cek penyimpanan") || lower.contains("sisa penyimpanan") ||
            lower.contains("status hp") || lower.contains("cek laptop") || lower.contains("status laptop") ||
            lower.contains("baterai laptop")
        ) {
            return VoiceIntent.CheckStatus(targetLaptop = targetLaptop)
        }

        return VoiceIntent.FreeChat(text)
    }

    fun parseFinanceUtterance(text: String): VoiceIntent.RecordFinance? {
        val lower = text.lowercase()
        val direction = if (lower.contains("pemasukan") || lower.contains("masuk") || lower.contains("terima") || lower.contains("gaji")) {
            "IN"
        } else {
            "OUT"
        }

        val amount = extractRupiahAmount(text) ?: return null
        if (amount <= 0L) return null

        val detectedAccount = WalletCatalog.detectMentionedAccountId(text)
        val cleanedMerchant = text
            .replace(Regex("\\b(catatkan|catat|tolong|pengeluaran|pemasukan|keluar|masuk|sebesar|senilai|untuk|buat|beli|bayar|pakai|pake|via|lewat|dari|rp\\.?)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(RUPIAH_WORD_REGEX, " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .ifBlank { if (direction == "IN") "Pemasukan Suara" else "Pengeluaran Suara" }
            .take(60)

        val category = when {
            lower.contains("kopi") || lower.contains("makan") || lower.contains("bakso") || lower.contains("minum") -> "Makan & Minum"
            lower.contains("parkir") || lower.contains("bensin") || lower.contains("ojek") -> "Transport"
            lower.contains("pulsa") || lower.contains("listrik") || lower.contains("kuota") -> "Tagihan"
            else -> "Suara"
        }

        return VoiceIntent.RecordFinance(
            amount = amount,
            direction = direction,
            merchant = cleanedMerchant,
            category = category,
            accountId = detectedAccount
        )
    }

    fun extractRupiahAmount(text: String): Long? {
        for (match in RUPIAH_WORD_REGEX.findAll(text)) {
            val rawNum = match.groupValues[1]
            val unit = match.groupValues[2].lowercase()
            val value: Double? = when (unit) {
                "juta", "jt" -> rawNum.replace(",", ".").toDoubleOrNull()?.times(1_000_000.0)
                "ribu", "rb", "k" -> rawNum.replace(",", ".").toDoubleOrNull()?.times(1_000.0)
                else -> {
                    val digits = rawNum.replace(".", "").replace(",", "")
                    val parsed = digits.toLongOrNull()
                    if (parsed != null && parsed >= 500L) parsed.toDouble() else null
                }
            }
            if (value != null && value >= 500.0) {
                return value.toLong()
            }
        }
        return null
    }
}
