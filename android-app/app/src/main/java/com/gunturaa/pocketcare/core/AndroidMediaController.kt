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

object AndroidMediaController {

    /**
     * Plays YouTube music directly in the background through the phone speaker without
     * opening the YouTube app. Falls back to launching the YouTube video only if streaming fails.
     */
    fun playMusicOnPhone(context: Context, query: String): String {
        val cleaned = query.trim()
        ensureMediaAudioReady(context)

        if (cleaned.isBlank()) {
            return dispatchMediaKey(context, "play_pause")
        }

        val (streamOk, streamMsg, resolvedVideoId) = BackgroundMusicPlayer.playFromYouTube(context, cleaned)
        if (streamOk) {
            return streamMsg
        }

        val launched = launchOnMainThread {
            if (resolvedVideoId != null) {
                launchDirectYouTubeVideo(context, resolvedVideoId)
            } else {
                launchMediaSearchFallback(context, cleaned)
            }
        }

        return if (launched) {
            "Memutar \"$cleaned\" lewat YouTube di HP."
        } else {
            streamMsg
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
                am.setStreamVolume(AudioManager.STREAM_MUSIC, (max * 0.5).toInt().coerceAtLeast(1), 0)
            }
        } catch (_: Exception) {
        }
    }

    private fun launchDirectYouTubeVideo(context: Context, videoId: String): Boolean {
        val watchUrl = "https://www.youtube.com/watch?v=$videoId&autoplay=1"
        val pm = context.packageManager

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
        if (BackgroundMusicPlayer.isActive()) {
            return when (command) {
                "stop" -> BackgroundMusicPlayer.stop()
                "play_pause" -> BackgroundMusicPlayer.togglePlayPause()
                else -> BackgroundMusicPlayer.togglePlayPause()
            }
        }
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
