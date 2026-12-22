package com.gunturaa.pocketcare.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class NowPlayingState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isLoading: Boolean = false,
    val title: String = "",
    val videoId: String = ""
)

/**
 * Native background YouTube audio stream player using Android MediaPlayer.
 * Plays music directly through the phone speaker without opening the YouTube app.
 */
object BackgroundMusicPlayer {

    private const val TAG = "PocketCareMusic"
    private const val IOS_UA =
        "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)"
    private val videoIdRegex = Regex("\"videoId\":\"([A-Za-z0-9_-]{11})\"")
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val playerLock = Any()

    @Volatile
    private var mediaPlayer: MediaPlayer? = null

    private val _nowPlaying = MutableStateFlow(NowPlayingState())
    val nowPlaying: StateFlow<NowPlayingState> = _nowPlaying.asStateFlow()

    fun isActive(): Boolean {
        val st = _nowPlaying.value
        return st.isPlaying || st.isPaused || st.isLoading
    }

    /**
     * Resolves a YouTube audio stream and starts playback directly on the phone speaker.
     * Returns (ok, humanMessage, resolvedVideoId).
     */
    fun playFromYouTube(context: Context, query: String): Triple<Boolean, String, String?> {
        val cleaned = query.trim()
        if (cleaned.isBlank()) {
            return Triple(false, "Judul lagu kosong.", null)
        }

        AndroidMediaController.ensureMediaAudioReady(context)
        _nowPlaying.value = NowPlayingState(isLoading = true, title = cleaned)

        val videoId = resolveFirstVideoId(cleaned)
        if (videoId == null) {
            _nowPlaying.value = NowPlayingState()
            return Triple(false, "Lagu \"$cleaned\" tidak ditemukan.", null)
        }

        val resolved = resolveAudioStream(videoId)
        if (resolved == null) {
            _nowPlaying.value = NowPlayingState()
            return Triple(false, "Stream audio tidak tersedia untuk video ini.", videoId)
        }

        val (streamUrl, title) = resolved
        val displayTitle = title.ifBlank { cleaned }

        return try {
            synchronized(playerLock) {
                releaseLocked()
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    val headers = mapOf("User-Agent" to IOS_UA)
                    setDataSource(context.applicationContext, Uri.parse(streamUrl), headers)
                    setOnCompletionListener {
                        _nowPlaying.value = NowPlayingState()
                    }
                    setOnErrorListener { _, what, extra ->
                        Log.w(TAG, "MediaPlayer error what=$what extra=$extra")
                        _nowPlaying.value = NowPlayingState()
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = mp
            }
            _nowPlaying.value = NowPlayingState(
                isPlaying = true,
                isPaused = false,
                isLoading = false,
                title = displayTitle,
                videoId = videoId
            )
            Triple(true, "Memutar \"$displayTitle\" langsung di speaker HP.", videoId)
        } catch (e: Exception) {
            Log.w(TAG, "Background playback failed: ${e.message}")
            stop()
            Triple(false, "Gagal memutar stream: ${e.message ?: "kesalahan audio"}", videoId)
        }
    }

    fun togglePlayPause(): String {
        synchronized(playerLock) {
            val mp = mediaPlayer ?: return "Tidak ada lagu yang sedang diputar."
            return try {
                if (mp.isPlaying) {
                    mp.pause()
                    _nowPlaying.value = _nowPlaying.value.copy(isPlaying = false, isPaused = true)
                    "Musik dijeda."
                } else {
                    mp.start()
                    _nowPlaying.value = _nowPlaying.value.copy(isPlaying = true, isPaused = false)
                    "Musik dilanjutkan."
                }
            } catch (_: Exception) {
                "Gagal mengubah status musik."
            }
        }
    }

    fun stop(): String {
        synchronized(playerLock) {
            releaseLocked()
        }
        _nowPlaying.value = NowPlayingState()
        return "Musik dihentikan."
    }

    private fun releaseLocked() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: Exception) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun resolveFirstVideoId(query: String): String? {
        val url = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        val req = Request.Builder()
            .url(url)
            .header(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            )
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val stream = resp.body?.byteStream() ?: return null
                val buf = ByteArray(16 * 1024)
                val sb = StringBuilder(256 * 1024)
                var total = 0
                while (total < 1_800_000) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    sb.append(String(buf, 0, read, Charsets.UTF_8))
                    val m = videoIdRegex.find(sb)
                    if (m != null) return m.groupValues[1]
                }
                videoIdRegex.find(sb)?.groupValues?.get(1)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveAudioStream(videoId: String): Pair<String, String>? {
        val payload = JSONObject().apply {
            put(
                "context",
                JSONObject().put(
                    "client",
                    JSONObject().apply {
                        put("clientName", "IOS")
                        put("clientVersion", "20.10.4")
                        put("deviceMake", "Apple")
                        put("deviceModel", "iPhone16,2")
                        put("osName", "iPhone")
                        put("osVersion", "18.3.2.22D82")
                        put("hl", "en")
                        put("gl", "US")
                    }
                )
            )
            put("videoId", videoId)
            put("contentCheckOk", true)
            put("racyCheckOk", true)
        }

        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", IOS_UA)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                val json = JSONObject(body)
                val title = json.optJSONObject("videoDetails")?.optString("title", "").orEmpty()
                val streaming = json.optJSONObject("streamingData") ?: return null
                val adaptive = streaming.optJSONArray("adaptiveFormats")
                val formats = streaming.optJSONArray("formats")

                var bestUrl: String? = null
                var bestScore = -1

                fun scanArray(arr: org.json.JSONArray?) {
                    if (arr == null) return
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        val url = item.optString("url", "")
                        val mime = item.optString("mimeType", "")
                        if (url.isBlank() || !mime.contains("audio", ignoreCase = true)) continue
                        // Prefer audio/mp4 (AAC) for universal Android MediaPlayer compatibility.
                        val score = when {
                            mime.contains("audio/mp4", ignoreCase = true) -> 100 + item.optInt("bitrate", 0) / 10_000
                            mime.contains("audio/webm", ignoreCase = true) -> 50 + item.optInt("bitrate", 0) / 10_000
                            else -> 10
                        }
                        if (score > bestScore) {
                            bestScore = score
                            bestUrl = url
                        }
                    }
                }

                scanArray(adaptive)
                if (bestUrl == null) scanArray(formats)
                val finalUrl = bestUrl ?: return null
                finalUrl to title
            }
        } catch (e: Exception) {
            Log.w(TAG, "InnerTube player failed: ${e.message}")
            null
        }
    }
}
