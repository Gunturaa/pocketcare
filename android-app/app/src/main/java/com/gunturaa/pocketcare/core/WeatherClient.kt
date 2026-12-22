package com.gunturaa.pocketcare.core

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Free, zero-API-key weather lookup using Open-Meteo (defaults to Yogyakarta).
 */
object WeatherClient {

    private val http = OkHttpClient.Builder()
        .dns(XiaozhiDnsResolver)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun fetchWeatherSummary(rawCity: String = "Yogyakarta"): Pair<Boolean, String> {
        val city = rawCity.trim().ifBlank { "Yogyakarta" }
        return try {
            val (name, lat, lon) = resolveCityCoords(city)
            val forecastUrl =
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,relative_humidity_2m,weather_code" +
                    "&daily=precipitation_probability_max,temperature_2m_max,temperature_2m_min" +
                    "&timezone=auto&forecast_days=1"
            val req = Request.Builder().url(forecastUrl).get().build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false to "Gagal mengambil cuaca $name (HTTP ${resp.code})."
                val json = JSONObject(resp.body?.string().orEmpty())
                val cur = json.optJSONObject("current")
                val temp = cur?.optDouble("temperature_2m", 29.0) ?: 29.0
                val hum = cur?.optInt("relative_humidity_2m", 70) ?: 70
                val code = cur?.optInt("weather_code", 0) ?: 0
                val daily = json.optJSONObject("daily")
                val rainProb = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, 0) ?: 0
                val cond = weatherCodeToIndo(code)
                true to "Cuaca $name saat ini $cond, suhu ${"%.0f".format(temp)} derajat C, kelembapan $hum%, peluang hujan hari ini $rainProb%."
            }
        } catch (e: Exception) {
            false to "Gagal cek cuaca $city: ${e.message ?: "periksa koneksi internet"}."
        }
    }

    private fun resolveCityCoords(city: String): Triple<String, Double, Double> {
        val lc = city.lowercase()
        if (lc.contains("jogja") || lc.contains("yogyakarta") || lc.contains("sleman") || lc.contains("bantul")) {
            return Triple("Yogyakarta", -7.7956, 110.3695)
        }
        val enc = URLEncoder.encode(city, "UTF-8")
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$enc&count=1&language=id&format=json"
        val req = Request.Builder().url(url).get().build()
        http.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) {
                val results = JSONObject(resp.body?.string().orEmpty()).optJSONArray("results")
                if (results != null && results.length() > 0) {
                    val first = results.getJSONObject(0)
                    return Triple(
                        first.optString("name", city),
                        first.optDouble("latitude", -7.7956),
                        first.optDouble("longitude", 110.3695)
                    )
                }
            }
        }
        return Triple("Yogyakarta", -7.7956, 110.3695)
    }

    private fun weatherCodeToIndo(code: Int): String = when (code) {
        0 -> "cerah"
        1, 2 -> "cerah berawan"
        3 -> "mendung"
        45, 48 -> "berkabut"
        51, 53, 55 -> "gerimis"
        61, 63, 65 -> "hujan"
        80, 81, 82 -> "hujan deras"
        95, 96, 99 -> "hujan badai petir"
        else -> "berawan"
    }
}
