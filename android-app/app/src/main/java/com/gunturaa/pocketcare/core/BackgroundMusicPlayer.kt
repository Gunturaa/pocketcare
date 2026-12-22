package com.gunturaa.pocketcare.core

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

data class NowPlayingState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isLoading: Boolean = false,
    val title: String = "",
    val videoId: String = "",
    val playCommandSeq: Long = 0L
)

/**
 * In-app YouTube background audio controller.
 * Resolves the exact YouTube videoId with a Desktop User-Agent and drives PocketCare's
 * embedded WebView audio host so music plays directly from the phone speaker without
 * ever launching the external YouTube app.
 */
object BackgroundMusicPlayer {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
    private val videoIdRegex = Regex("\"videoId\":\"([A-Za-z0-9_-]{11})\"")

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val seqCounter = AtomicLong(0L)

    @Volatile
    var onWebViewCommand: ((String) -> Unit)? = null

    private val _nowPlaying = MutableStateFlow(NowPlayingState())
    val nowPlaying: StateFlow<NowPlayingState> = _nowPlaying.asStateFlow()

    fun isActive(): Boolean {
        val st = _nowPlaying.value
        return st.isPlaying || st.isPaused || st.isLoading
    }

    /**
     * Resolves a YouTube videoId and starts in-app speaker playback without opening YouTube app.
     */
    fun playFromYouTube(context: Context, query: String): Triple<Boolean, String, String?> {
        val cleaned = query.trim()
        if (cleaned.isBlank()) {
            return Triple(false, "Judul lagu kosong.", null)
        }

        AndroidMediaController.ensureMediaAudioReady(context)
        _nowPlaying.value = _nowPlaying.value.copy(isLoading = true, title = cleaned)

        val videoId = resolveFirstVideoId(cleaned)
        if (videoId == null) {
            _nowPlaying.value = NowPlayingState()
            return Triple(false, "Lagu \"$cleaned\" tidak ditemukan di YouTube.", null)
        }

        val resolvedTitle = resolveVideoTitle(videoId)?.ifBlank { cleaned } ?: cleaned
        val seq = seqCounter.incrementAndGet()
        _nowPlaying.value = NowPlayingState(
            isPlaying = true,
            isPaused = false,
            isLoading = false,
            title = resolvedTitle,
            videoId = videoId,
            playCommandSeq = seq
        )
        return Triple(true, "Memutar \"$resolvedTitle\" langsung di speaker HP.", videoId)
    }

    fun togglePlayPause(): String {
        val cur = _nowPlaying.value
        if (cur.videoId.isBlank()) return "Tidak ada lagu yang sedang diputar."
        return if (cur.isPlaying) {
            _nowPlaying.value = cur.copy(isPlaying = false, isPaused = true)
            onWebViewCommand?.invoke("PAUSE")
            "Musik dijeda."
        } else {
            _nowPlaying.value = cur.copy(isPlaying = true, isPaused = false)
            onWebViewCommand?.invoke("PLAY")
            "Musik dilanjutkan."
        }
    }

    fun stop(): String {
        _nowPlaying.value = NowPlayingState()
        onWebViewCommand?.invoke("STOP")
        return "Musik dihentikan."
    }

    private fun resolveFirstVideoId(query: String): String? {
        val url = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", DESKTOP_UA)
            .header("Accept-Language", "id-ID,id;q=0.9,en;q=0.8")
            .build()
        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val stream = resp.body?.byteStream() ?: return null
                val buf = ByteArray(32 * 1024)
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

    private fun resolveVideoTitle(videoId: String): String? {
        val oembedUrl = "https://www.youtube.com/oembed?url=https://www.youtube.com/watch?v=$videoId&format=json"
        val req = Request.Builder()
            .url(oembedUrl)
            .header("User-Agent", DESKTOP_UA)
            .build()
        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                JSONObject(body).optString("title", "").trim()
            }
        } catch (_: Exception) {
            null
        }
    }
}
