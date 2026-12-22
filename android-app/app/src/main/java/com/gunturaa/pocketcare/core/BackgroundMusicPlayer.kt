package com.gunturaa.pocketcare.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import com.gunturaa.pocketcare.service.MusicPlaybackService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class NowPlayingState(
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isLoading: Boolean = false,
    val title: String = "",
    val videoId: String = "",
    val sleepTimerMinutes: Int = 0
)

/**
 * Background YouTube audio controller backed by MusicPlaybackService.
 * Keeps playing smoothly when returning to the home screen or switching apps,
 * with controls in both the in-app persistent mini-player and Android notification bar.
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

    private val _nowPlaying = MutableStateFlow(NowPlayingState())
    val nowPlaying: StateFlow<NowPlayingState> = _nowPlaying.asStateFlow()

    fun isActive(): Boolean {
        val st = _nowPlaying.value
        return st.isPlaying || st.isPaused || st.isLoading
    }

    fun syncStateFromService(
        isPlaying: Boolean,
        isPaused: Boolean,
        isLoading: Boolean,
        title: String,
        videoId: String,
        sleepTimerMinutes: Int = _nowPlaying.value.sleepTimerMinutes
    ) {
        _nowPlaying.value = NowPlayingState(
            isPlaying = isPlaying,
            isPaused = isPaused,
            isLoading = isLoading,
            title = title,
            videoId = videoId,
            sleepTimerMinutes = if (!isPlaying && !isPaused && !isLoading) 0 else sleepTimerMinutes
        )
    }

    fun setSleepTimer(context: Context, minutes: Int): String {
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, MusicPlaybackService::class.java).apply {
            action = MusicPlaybackService.ACTION_SET_SLEEP_TIMER
            putExtra(MusicPlaybackService.EXTRA_SLEEP_MINUTES, minutes)
        }
        try {
            appCtx.startService(intent)
        } catch (_: Exception) {
        }
        return if (minutes <= 0) "Sleep timer musik dimatikan." else "Musik otomatis berhenti dalam $minutes menit."
    }

    fun playFromYouTube(context: Context, query: String): Triple<Boolean, String, String?> {
        val cleaned = query.trim()
        if (cleaned.isBlank()) {
            return Triple(false, "Judul lagu kosong.", null)
        }

        val appCtx = context.applicationContext
        AndroidMediaController.ensureMediaAudioReady(appCtx)
        _nowPlaying.value = NowPlayingState(isLoading = true, title = cleaned)

        val videoId = resolveFirstVideoId(cleaned)
        if (videoId == null) {
            _nowPlaying.value = NowPlayingState()
            return Triple(false, "Lagu \"$cleaned\" tidak ditemukan di YouTube.", null)
        }

        val resolvedTitle = resolveVideoTitle(videoId)?.ifBlank { cleaned } ?: cleaned
        val playIntent = Intent(appCtx, MusicPlaybackService::class.java).apply {
            action = MusicPlaybackService.ACTION_PLAY
            putExtra(MusicPlaybackService.EXTRA_VIDEO_ID, videoId)
            putExtra(MusicPlaybackService.EXTRA_TITLE, resolvedTitle)
        }
        try {
            ContextCompat.startForegroundService(appCtx, playIntent)
        } catch (e: Exception) {
            _nowPlaying.value = NowPlayingState()
            return Triple(false, "Gagal memulai pemutar latar belakang: ${e.message}", videoId)
        }

        return Triple(true, "Memutar \"$resolvedTitle\" di latar belakang (speaker HP).", videoId)
    }

    fun togglePlayPause(context: Context): String {
        val cur = _nowPlaying.value
        if (cur.videoId.isBlank()) return "Tidak ada lagu yang sedang diputar."
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, MusicPlaybackService::class.java).apply {
            action = MusicPlaybackService.ACTION_TOGGLE_PAUSE
        }
        try {
            appCtx.startService(intent)
        } catch (_: Exception) {
        }
        return if (cur.isPlaying) "Musik dijeda." else "Musik dilanjutkan."
    }

    fun stop(context: Context): String {
        val appCtx = context.applicationContext
        val intent = Intent(appCtx, MusicPlaybackService::class.java).apply {
            action = MusicPlaybackService.ACTION_STOP
        }
        try {
            appCtx.startService(intent)
        } catch (_: Exception) {
        }
        _nowPlaying.value = NowPlayingState()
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
