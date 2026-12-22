package com.gunturaa.pocketcare.core

data class ParsedFinanceNotification(
    val amount: Long,
    val direction: String, // "OUT" or "IN"
    val merchant: String,
    val sourceApp: String,
    val category: String
)

object NotificationParser {

    private val FINANCE_PACKAGES = mapOf(
        "com.gojek.app" to "GoPay",
        "com.gojek.gopay" to "GoPay",
        "id.dana" to "DANA",
        "ovo.id" to "OVO",
        "com.bca" to "BCA Mobile",
        "com.bca.mybca.omni.android" to "myBCA",
        "id.co.bri.brimo" to "BRImo",
        "com.bankmandiri.mandirionline" to "Livin Mandiri",
        "src.com.bni" to "BNI Mobile",
        "id.bni.wondr" to "BNI wondr",
        "com.shopee.id" to "ShopeePay",
        "com.seabank.id" to "SeaBank",
        "com.jago.digitalBanking" to "Bank Jago"
    )

    private val AMOUNT_REGEX = Regex(
        pattern = "(?:rp\\.?|idr)\\s*([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]{4,})(?:[.,]([0-9]{2}))?",
        option = RegexOption.IGNORE_CASE
    )

    private val INCOMING_KEYWORDS = listOf(
        "diterima", "masuk", "menerima", "top up berhasil", "transfer masuk", "cashback", "refund", "received"
    )

    private val OUTGOING_KEYWORDS = listOf(
        "pembayaran", "bayar", "berhasil ke", "keluar", "debit", "transfer ke", "qris", "beli", "transaksi berhasil", "paid"
    )

    private val MERCHANT_REGEX = Regex(
        pattern = "(?:ke|di|at|to)\\s+([A-Za-z0-9][A-Za-z0-9 &.'\\-]{1,36}?)(?:\\s+(?:berhasil|sebesar|senilai|pada|via|dengan|rp)|[.,!]|$)",
        option = RegexOption.IGNORE_CASE
    )

    fun isFinancePackage(packageName: String): Boolean = FINANCE_PACKAGES.containsKey(packageName)

    fun parse(packageName: String, title: String, text: String): ParsedFinanceNotification? {
        val sourceApp = FINANCE_PACKAGES[packageName] ?: return null
        val combined = "$title $text".trim()
        if (combined.isBlank()) return null

        val match = AMOUNT_REGEX.find(combined) ?: return null
        val digitsOnly = match.groupValues[1].replace(".", "").replace(",", "")
        val amount = digitsOnly.toLongOrNull() ?: return null
        if (amount < 500L) return null

        val lower = combined.lowercase()
        val isIncoming = INCOMING_KEYWORDS.any { lower.contains(it) } && !lower.contains("transfer ke")
        val isOutgoing = OUTGOING_KEYWORDS.any { lower.contains(it) }
        if (!isIncoming && !isOutgoing) return null

        val direction = if (isIncoming) "IN" else "OUT"
        val merchant = MERCHANT_REGEX.find(combined)?.groupValues?.getOrNull(1)?.trim()
            ?.ifBlank { null }
            ?: title.trim().ifBlank { sourceApp }.take(40)

        val category = inferCategory(lower)
        return ParsedFinanceNotification(
            amount = amount,
            direction = direction,
            merchant = merchant,
            sourceApp = sourceApp,
            category = category
        )
    }

    private fun inferCategory(lowerText: String): String {
        return when {
            lowerText.contains("qris") -> "QRIS"
            lowerText.contains("kopi") || lowerText.contains("cafe") || lowerText.contains("resto") || lowerText.contains("gofood") -> "Makan & Minum"
            lowerText.contains("indomaret") || lowerText.contains("alfamart") || lowerText.contains("mart") -> "Belanja Harian"
            lowerText.contains("pulsa") || lowerText.contains("pln") || lowerText.contains("listrik") || lowerText.contains("paket data") -> "Tagihan"
            lowerText.contains("transfer") -> "Transfer"
            else -> "Umum"
        }
    }
}
