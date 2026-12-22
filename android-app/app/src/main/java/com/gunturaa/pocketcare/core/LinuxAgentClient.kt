package com.gunturaa.pocketcare.core

import com.gunturaa.pocketcare.data.GasResponse
import com.gunturaa.pocketcare.data.LinuxAgentConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class LinuxAgentClient {

    fun ping(config: LinuxAgentConfig): GasResponse {
        return sendAction(config, "ping")
    }

    fun sendAction(
        config: LinuxAgentConfig,
        action: String,
        extras: Map<String, Any> = emptyMap(),
        timeoutMs: Int = 8_000
    ): GasResponse {
        if (!config.isConfigured) {
            return GasResponse(false, "URL & Token Linux Agent belum diisi di menu CLOUD.")
        }

        val body = JSONObject().apply {
            put("token", config.token)
            put("action", action)
            for ((k, v) in extras) {
                put(k, v)
            }
        }

        return try {
            val endpoint = "${config.agentUrl.trimEnd('/')}/"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 6_000
                readTimeout = timeoutMs
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("X-PocketCare-Token", config.token)
            }

            conn.outputStream.use { out ->
                out.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
            conn.disconnect()

            val json = JSONObject(raw)
            GasResponse(
                ok = json.optBoolean("ok", code in 200..299),
                message = json.optString("message", "Selesai (HTTP $code)"),
                rawJson = raw
            )
        } catch (e: Exception) {
            GasResponse(
                ok = false,
                message = "Tidak bisa menghubungi laptop Linux (${e.message ?: e.javaClass.simpleName}). Pastikan start-agent.sh aktif di Wi-Fi/Tailscale yang sama."
            )
        }
    }
}
