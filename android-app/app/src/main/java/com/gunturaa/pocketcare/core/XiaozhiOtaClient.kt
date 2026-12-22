package com.gunturaa.pocketcare.core

import android.os.Build
import com.gunturaa.pocketcare.data.XiaozhiConfig
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class XiaozhiOtaResult(
    val ok: Boolean,
    val wsUrl: String = "",
    val wsToken: String = "",
    val activationCode: String? = null,
    val activationMessage: String? = null,
    val error: String? = null
)

class XiaozhiOtaClient {

    private val http = OkHttpClient.Builder()
        .dns(XiaozhiDnsResolver)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(18, TimeUnit.SECONDS)
        .build()

    fun checkOta(config: XiaozhiConfig): XiaozhiOtaResult {
        val bodyJson = JSONObject().apply {
            put(
                "application",
                JSONObject().apply {
                    put("name", "pocketcare-android")
                    put("version", "1.3.0")
                }
            )
            put(
                "board",
                JSONObject().apply {
                    put("type", "wifi")
                    put("name", "pocketcare-android")
                    put("chip", Build.MODEL ?: "Android")
                    put("mac", config.deviceId)
                }
            )
        }

        val req = Request.Builder()
            .url(config.otaUrl)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Device-Id", config.deviceId)
            .header("Client-Id", config.clientId)
            .header("User-Agent", "pocketcare-android/1.3.0")
            .header("Activation-Version", "1")
            .build()

        return try {
            http.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return XiaozhiOtaResult(
                        ok = false,
                        error = "Server Xiaozhi OTA menolak (HTTP ${resp.code}): ${raw.take(120)}"
                    )
                }
                val json = JSONObject(raw)
                val wsObj = json.optJSONObject("websocket")
                val wsUrl = wsObj?.optString("url", "")?.ifBlank { DEFAULT_WS_URL } ?: DEFAULT_WS_URL
                val wsToken = wsObj?.optString("token", "") ?: ""

                val actObj = json.optJSONObject("activation")
                val actCode = actObj?.optString("code", "")?.takeIf { it.isNotBlank() }
                val actMsg = actObj?.optString("message", "")?.takeIf { it.isNotBlank() }

                XiaozhiOtaResult(
                    ok = true,
                    wsUrl = wsUrl,
                    wsToken = wsToken,
                    activationCode = actCode,
                    activationMessage = actMsg
                )
            }
        } catch (e: Exception) {
            XiaozhiOtaResult(
                ok = false,
                error = "Gagal menghubungi Xiaozhi OTA: ${e.message ?: e.javaClass.simpleName}"
            )
        }
    }

    companion object {
        const val DEFAULT_WS_URL = "wss://api.tenclass.net/xiaozhi/v1/"
    }
}
