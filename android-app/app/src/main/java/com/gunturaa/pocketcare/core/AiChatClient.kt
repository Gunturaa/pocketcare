package com.gunturaa.pocketcare.core

import com.gunturaa.pocketcare.data.AiAssistantConfig
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class AiChatClient {

    fun ask(config: AiAssistantConfig, prompt: String, contextSummary: String): Pair<Boolean, String> {
        if (config.geminiApiKey.isBlank()) {
            return false to (
                "Mode lokal aktif (tanpa API Key). Kamu bisa langsung suruh: " +
                    "\"Putar lagu Tulus\", \"Cek RAM & penyimpanan\", \"Catat pengeluaran 25 ribu beli kopi\", " +
                    "atau \"Cek laptop\" / \"Kunci laptop\". Tambahkan Gemini API Key gratis di menu CLOUD untuk obrolan bebas."
                )
        }

        val systemText = "Kamu adalah Xiaozhi, asisten suara Bahasa Indonesia yang ramah di aplikasi Android PocketCare. " +
            "Jawab singkat dan natural dalam 1-3 kalimat tanpa markdown atau simbol aneh agar nyaman dibacakan suara (TTS). " +
            "Konteks perangkat saat ini: $contextSummary"

        val body = JSONObject().apply {
            put(
                "system_instruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemText)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
        }

        return try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${config.geminiApiKey}"
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val raw = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
            conn.disconnect()

            if (code !in 200..299) {
                return false to "Gemini API error (HTTP $code). Periksa API Key di menu CLOUD."
            }

            val root = JSONObject(raw)
            val reply = root
                .optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                ?.trim()
                .orEmpty()

            if (reply.isBlank()) {
                false to "Asisten tidak mengembalikan jawaban."
            } else {
                true to reply
            }
        } catch (e: Exception) {
            false to "Gagal menghubungi AI: ${e.message ?: e.javaClass.simpleName}"
        }
    }
}
