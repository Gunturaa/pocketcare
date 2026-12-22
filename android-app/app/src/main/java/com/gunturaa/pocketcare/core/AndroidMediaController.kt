package com.gunturaa.pocketcare.core

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.KeyEvent
import java.net.HttpURLConnection
import java.net.URL

object AndroidMediaController {

    private val videoIdRegex = Regex("\"videoId\":\"([A-Za-z0-9_-]{11})\"")

    /**
     * Resolves the first YouTube video ID and launches it directly so playback starts with sound,
     * instead of landing on a silent search results page.
     * Safe to call from a background thread (launches activity on main thread).
     */
    fun playMusicOnPhone(context: Context, query: String): String {
        val cleaned = query.trim()
        ensureMediaAudioReady(context)

        if (cleaned.isBlank()) {
            dispatchMediaKey(context, "play_pause")
            return "Melanjutkan pemutar musik di HP."
        }

        val videoId = resolveFirstYouTubeVideoId(cleaned)
        val launched = launchOnMainThread {
            if (videoId != null) {
                launchDirectYouTubeVideo(context, videoId)
            } else {
                launchMediaSearchFallback(context, cleaned)
            }
        }

        return when {
            videoId != null && launched -> "Memutar \"$cleaned\" langsung di YouTube HP."
            launched -> "Membuka \"$cleaned\" di pemutar musik HP."
            else -> "Tidak ditemukan YouTube atau browser di perangkat."
        }
    }

    fun ensureMediaAudioReady(context: Context) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (am.mode != AudioManager.MODE_NORMAL) {
                am.mode = AudioManager.MODE_NORMAL
            }
            val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (current == 0 && max > 0) {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (max * 0.45).toInt().coerceAtLeast(1), 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun resolveFirstYouTubeVideoId(query: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            val searchUrl = "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
            conn = (URL(searchUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6000
                readTimeout = 7000
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept-Language", "en-US,en;q=0.9")
            }
            if (conn.responseCode !in 200..299) return null
            val buffer = ByteArray(16 * 1024)
            val sb = StringBuilder(256 * 1024)
            var total = 0
            conn.inputStream.use { stream ->
                while (total < 1_800_000) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    total += read
                    sb.append(String(buffer, 0, read, Charsets.UTF_8))
                    val match = videoIdRegex.find(sb)
                    if (match != null) return match.groupValues[1]
                }
            }
            videoIdRegex.find(sb)?.groupValues?.get(1)
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun launchDirectYouTubeVideo(context: Context, videoId: String): Boolean {
        val watchUrl = "https://www.youtube.com/watch?v=$videoId&autoplay=1"
        val pm = context.packageManager

        // 1) Try official YouTube app directly with vnd.youtube URI (auto-plays immediately)
        val ytPackages = listOf(
            "com.google.android.youtube",
            "com.google.android.apps.youtube.music",
            "app.revanced.android.youtube"
        )
        for (pkg in ytPackages) {
            val installed = try {
                pm.getPackageInfo(pkg, 0)
                true
            } catch (_: Exception) {
                false
            }
            if (installed) {
                val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl)).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(appIntent)
                    return true
                } catch (_: Exception) {
                }
            }
        }

        // 2) Try vnd.youtube scheme
        try {
            val vndIntent = Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$videoId")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(vndIntent)
            return true
        } catch (_: Exception) {
        }

        // 3) Fallback to mobile YouTube in default browser
        return try {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://m.youtube.com/watch?v=$videoId")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun launchMediaSearchFallback(context: Context, cleaned: String): Boolean {
        val searchIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, cleaned)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(searchIntent)
            true
        } catch (_: Exception) {
            try {
                val fallbackUrl = "https://m.youtube.com/results?search_query=${Uri.encode(cleaned)}"
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    private fun launchOnMainThread(block: () -> Boolean): Boolean {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return block()
        }
        var result = false
        val latch = java.util.concurrent.CountDownLatch(1)
        Handler(Looper.getMainLooper()).post {
            try {
                result = block()
            } finally {
                latch.countDown()
            }
        }
        try {
            latch.await(2, java.util.concurrent.TimeUnit.SECONDS)
        } catch (_: Exception) {
        }
        return result
    }

    fun dispatchMediaKey(context: Context, command: String): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val keyCode = when (command) {
            "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
        am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        return when (command) {
            "next" -> "Lanjut ke lagu berikutnya di HP."
            "prev" -> "Kembali ke lagu sebelumnya di HP."
            else -> "Status play/pause musik di HP diubah."
        }
    }

    fun setPhoneVolume(context: Context, percent: Int): String {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val clamped = percent.coerceIn(0, 100)
        val target = ((max * clamped) / 100.0).toInt().coerceIn(0, max)
        am.setStreamVolume(AudioManager.STREAM_MUSIC, target, AudioManager.FLAG_SHOW_UI)
        return "Volume media HP diatur ke $clamped%."
    }
}
