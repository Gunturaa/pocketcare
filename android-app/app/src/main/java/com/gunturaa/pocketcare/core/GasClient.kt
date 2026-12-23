package com.gunturaa.pocketcare.core

import android.util.Base64
import com.gunturaa.pocketcare.data.CloudConfig
import com.gunturaa.pocketcare.data.CloudSnapshot
import com.gunturaa.pocketcare.data.CloudWalletSnapshot
import com.gunturaa.pocketcare.data.DeviceTelemetry
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.GasResponse
import com.gunturaa.pocketcare.data.MealEntry
import com.gunturaa.pocketcare.data.OffloadResult
import com.gunturaa.pocketcare.data.PitaNoteEntry
import com.gunturaa.pocketcare.data.ScannedFile
import com.gunturaa.pocketcare.data.SecurityAlert
import com.gunturaa.pocketcare.data.WalletAccount
import com.gunturaa.pocketcare.data.WeightLogEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class GasClient {

    fun ping(config: CloudConfig): GasResponse {
        if (!config.isConfigured) {
            return GasResponse(false, "URL Apps Script atau API Token belum diisi.")
        }
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "ping")
        }
        return postJson(config.gasUrl, body)
    }

    fun fetchDailySummary(config: CloudConfig): GasResponse {
        if (!config.isConfigured) {
            return GasResponse(false, "Google Apps Script belum dikonfigurasi.")
        }
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "summary")
        }
        return postJson(config.gasUrl, body)
    }

    fun exportMonthlyPdf(config: CloudConfig): GasResponse {
        if (!config.isConfigured) {
            return GasResponse(false, "Google Apps Script belum dikonfigurasi.")
        }
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "export_pdf")
        }
        return postJson(config.gasUrl, body, timeoutMs = 30_000)
    }

    fun syncFinanceBatch(config: CloudConfig, entries: List<FinanceEntry>): Pair<Boolean, List<String>> {
        if (!config.isConfigured || entries.isEmpty()) return false to emptyList()
        val arr = JSONArray()
        for (e in entries) {
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("timestamp", e.timestamp)
                    put("direction", e.direction)
                    put("amount", e.amount)
                    put("merchant", e.merchant)
                    put("sourceApp", e.sourceApp)
                    put("category", e.category)
                    put("rawNote", e.rawNote)
                }
            )
        }
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "finance_batch")
            put("entries", arr)
        }
        val res = postJson(config.gasUrl, body)
        if (!res.ok) return false to emptyList()

        return try {
            val json = JSONObject(res.rawJson)
            val syncedArr = json.optJSONArray("syncedIds")
            val ids = mutableListOf<String>()
            if (syncedArr != null) {
                for (i in 0 until syncedArr.length()) {
                    ids += syncedArr.getString(i)
                }
            }
            true to ids
        } catch (_: Exception) {
            false to emptyList()
        }
    }

    fun offloadFile(config: CloudConfig, scanned: ScannedFile): OffloadResult {
        if (!config.isConfigured) {
            return OffloadResult(false, error = "Konfigurasi Google Apps Script belum diisi.")
        }
        val file = File(scanned.path)
        if (!file.exists() || !file.canRead()) {
            return OffloadResult(false, error = "File tidak ditemukan atau tidak bisa dibaca.")
        }
        if (file.length() > MAX_OFFLOAD_BYTES) {
            return OffloadResult(false, error = "Batas upload single-request GAS adalah 12 MB per file.")
        }

        val encoded = try {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (e: OutOfMemoryError) {
            return OffloadResult(false, error = "RAM tidak cukup untuk encode file ini.")
        } catch (e: Exception) {
            return OffloadResult(false, error = e.message ?: "Gagal membaca file.")
        }

        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "offload_file")
            put("fileName", scanned.name)
            put("mimeType", scanned.mimeType)
            put("category", scanned.category.folderSlug)
            put("originalPath", scanned.path)
            put("base64Data", encoded)
        }

        val res = postJson(config.gasUrl, body, timeoutMs = 45_000)
        if (!res.ok) return OffloadResult(false, error = res.message)

        return try {
            val json = JSONObject(res.rawJson)
            OffloadResult(
                ok = json.optBoolean("ok", false),
                fileId = json.optString("fileId", ""),
                fileUrl = json.optString("fileUrl", ""),
                error = json.optString("error", "")
            )
        } catch (e: Exception) {
            OffloadResult(false, error = e.message ?: "Respons cloud tidak valid.")
        }
    }

    fun sendSecurityAlert(config: CloudConfig, alert: SecurityAlert): Boolean {
        if (!config.isConfigured) return false
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "security_alert")
            put("timestamp", alert.timestamp)
            put("severity", alert.severity)
            put("sourceApp", alert.sourceApp)
            put("reason", alert.reason)
            put("snippet", alert.snippet)
        }
        return postJson(config.gasUrl, body).ok
    }

    fun sendTelemetry(config: CloudConfig, telemetry: DeviceTelemetry, freedBytesTotal: Long): Boolean {
        if (!config.isConfigured) return false
        val mb = 1024L * 1024L
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "telemetry")
            put("timestamp", ByteFormatter.formatIsoNow())
            put("deviceName", config.deviceName)
            put("ramFreeMb", telemetry.ramAvailBytes / mb)
            put("ramTotalMb", telemetry.ramTotalBytes / mb)
            put("storageFreeMb", telemetry.storageAvailBytes / mb)
            put("storageTotalMb", telemetry.storageTotalBytes / mb)
            put("freedMbToday", freedBytesTotal / mb)
        }
        return postJson(config.gasUrl, body).ok
    }

    fun syncSnapshot(
        config: CloudConfig,
        wallets: List<WalletAccount>,
        weights: List<WeightLogEntry>,
        meals: List<MealEntry>,
        notes: List<PitaNoteEntry>
    ): GasResponse {
        if (!config.isConfigured) {
            return GasResponse(false, "Google Apps Script belum dikonfigurasi.")
        }
        val nowIso = ByteFormatter.formatIsoNow()
        val walletsArr = JSONArray()
        for (w in wallets) {
            if (!w.isConfigured && w.balance <= 0L && w.txCount == 0) continue
            walletsArr.put(
                JSONObject().apply {
                    put("id", w.id)
                    put("name", w.name)
                    put("kind", w.kind.label)
                    put("balance", w.balance)
                    put("isConfigured", w.isConfigured)
                    put("txCount", w.txCount)
                    put("updatedAt", nowIso)
                }
            )
        }
        val weightsArr = JSONArray()
        for (wt in weights) {
            weightsArr.put(
                JSONObject().apply {
                    put("dateIso", wt.dateIso)
                    put("weightKg", wt.weightKg.toDouble())
                }
            )
        }
        val mealsArr = JSONArray()
        for (m in meals) {
            mealsArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("dateIso", m.dateIso)
                    put("timestamp", m.timestamp)
                    put("slotId", m.slotId)
                    put("foodName", m.foodName)
                    put("calories", m.calories)
                    put("proteinG", m.proteinG)
                    put("costRp", m.costRp)
                }
            )
        }
        val notesArr = JSONArray()
        for (n in notes) {
            notesArr.put(
                JSONObject().apply {
                    put("id", n.id.toString())
                    put("timestamp", n.timestamp)
                    put("content", n.content)
                }
            )
        }

        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "sync_snapshot")
            put("wallets", walletsArr)
            put("weights", weightsArr)
            put("meals", mealsArr)
            put("notes", notesArr)
        }
        return postJson(config.gasUrl, body, timeoutMs = 25_000)
    }

    fun pullSnapshot(config: CloudConfig): Pair<GasResponse, CloudSnapshot?> {
        if (!config.isConfigured) {
            return GasResponse(false, "Google Apps Script belum dikonfigurasi.") to null
        }
        val body = JSONObject().apply {
            put("token", config.apiToken)
            put("action", "pull_snapshot")
        }
        val res = postJson(config.gasUrl, body, timeoutMs = 25_000)
        if (!res.ok) return res to null

        return try {
            val root = JSONObject(res.rawJson)
            val wallets = mutableListOf<CloudWalletSnapshot>()
            val wArr = root.optJSONArray("wallets")
            if (wArr != null) {
                for (i in 0 until wArr.length()) {
                    val o = wArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim().uppercase()
                    if (id.isBlank()) continue
                    wallets += CloudWalletSnapshot(
                        id = id,
                        name = o.optString("name", id),
                        kind = o.optString("kind", "Bank"),
                        balance = o.optLong("balance", 0L).coerceAtLeast(0L),
                        isConfigured = o.optBoolean("isConfigured", false) || o.optLong("balance", 0L) > 0L,
                        updatedAt = o.optString("updatedAt", "")
                    )
                }
            }

            val finance = mutableListOf<FinanceEntry>()
            val fArr = root.optJSONArray("finance")
            if (fArr != null) {
                for (i in 0 until fArr.length()) {
                    val o = fArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isBlank()) continue
                    finance += FinanceEntry(
                        id = id,
                        timestamp = o.optString("timestamp", ByteFormatter.formatIsoNow()),
                        direction = o.optString("direction", "OUT"),
                        amount = o.optLong("amount", 0L),
                        merchant = o.optString("merchant", "Tanpa keterangan"),
                        sourceApp = o.optString("sourceApp", "Manual"),
                        category = o.optString("category", "Umum"),
                        rawNote = o.optString("rawNote", ""),
                        synced = true
                    )
                }
            }

            val weights = mutableListOf<WeightLogEntry>()
            val wtArr = root.optJSONArray("weights")
            if (wtArr != null) {
                for (i in 0 until wtArr.length()) {
                    val o = wtArr.optJSONObject(i) ?: continue
                    val d = o.optString("dateIso").trim()
                    val kg = o.optDouble("weightKg", 0.0).toFloat()
                    if (d.length >= 10 && kg > 0f) {
                        weights += WeightLogEntry(id = i.toLong(), dateIso = d.substring(0, 10), weightKg = kg)
                    }
                }
            }

            val meals = mutableListOf<MealEntry>()
            val mArr = root.optJSONArray("meals")
            if (mArr != null) {
                for (i in 0 until mArr.length()) {
                    val o = mArr.optJSONObject(i) ?: continue
                    val id = o.optString("id").trim()
                    if (id.isBlank()) continue
                    meals += MealEntry(
                        id = id,
                        dateIso = o.optString("dateIso", ""),
                        timestamp = o.optString("timestamp", ""),
                        slotId = o.optString("slotId", ""),
                        foodName = o.optString("foodName", ""),
                        calories = o.optInt("calories", 0),
                        proteinG = o.optInt("proteinG", 0),
                        costRp = o.optLong("costRp", 0L)
                    )
                }
            }

            val notes = mutableListOf<PitaNoteEntry>()
            val nArr = root.optJSONArray("notes")
            if (nArr != null) {
                for (i in 0 until nArr.length()) {
                    val o = nArr.optJSONObject(i) ?: continue
                    val content = o.optString("content").trim()
                    if (content.isBlank()) continue
                    notes += PitaNoteEntry(
                        id = o.optString("id").toLongOrNull() ?: i.toLong(),
                        timestamp = o.optString("timestamp", ByteFormatter.formatIsoNow()),
                        content = content
                    )
                }
            }

            res to CloudSnapshot(
                wallets = wallets,
                finance = finance,
                weights = weights,
                meals = meals,
                notes = notes
            )
        } catch (e: Exception) {
            GasResponse(false, "Gagal membaca data cloud: ${e.message ?: "format tidak valid"}") to null
        }
    }

    private fun postJson(urlStr: String, payload: JSONObject, timeoutMs: Int = 20_000): GasResponse {
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                // Handle Apps Script 302 redirect manually to switch from POST to GET cleanly.
                instanceFollowRedirects = false
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            conn.outputStream.use { out ->
                out.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val raw = if (code in 300..308) {
                val redirectUrl = conn.getHeaderField("Location")
                conn.disconnect()
                if (redirectUrl.isNullOrBlank()) {
                    return GasResponse(false, "Redirect Apps Script kosong (HTTP $code)")
                }
                fetchRedirectGet(redirectUrl, timeoutMs)
            } else {
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
                conn.disconnect()
                text
            }

            val parsed = JSONObject(raw)
            val ok = parsed.optBoolean("ok", false)
            val msg = if (ok) {
                parsed.optString("message", "Berhasil tersambung")
            } else {
                parsed.optString("error", "Gagal memproses di Apps Script")
            }
            GasResponse(ok = ok, message = msg, rawJson = raw)
        } catch (e: Exception) {
            GasResponse(false, "Koneksi gagal: ${e.message ?: e.javaClass.simpleName}")
        }
    }

    private fun fetchRedirectGet(location: String, timeoutMs: Int): String {
        val getConn = (URL(location).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
        }
        val stream = if (getConn.responseCode in 200..299) getConn.inputStream else getConn.errorStream
        val text = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
        getConn.disconnect()
        return text
    }

    companion object {
        private const val MAX_OFFLOAD_BYTES = 12L * 1024L * 1024L
    }
}
