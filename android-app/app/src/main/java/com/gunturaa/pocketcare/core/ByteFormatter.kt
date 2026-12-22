package com.gunturaa.pocketcare.core

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ByteFormatter {
    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatRupiah(amount: Long): String {
        val sign = if (amount < 0) "-" else ""
        val digits = kotlin.math.abs(amount).toString()
        val sb = StringBuilder()
        for (i in digits.indices) {
            sb.append(digits[i])
            val rem = digits.length - 1 - i
            if (rem > 0 && rem % 3 == 0) sb.append('.')
        }
        return "${sign}Rp $sb"
    }

    fun formatIsoNow(nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        return fmt.format(Date(nowMs))
    }

    fun formatShortTime(isoOrText: String): String {
        return if (isoOrText.length >= 16) isoOrText.substring(5, 16).replace("T", " ") else isoOrText
    }
}
