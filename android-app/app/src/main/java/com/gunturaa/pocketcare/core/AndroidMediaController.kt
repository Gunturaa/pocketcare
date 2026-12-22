package com.gunturaa.pocketcare.core

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.MediaStore
import android.view.KeyEvent

object AndroidMediaController {

    fun playMusicOnPhone(context: Context, query: String): String {
        val cleaned = query.trim()
        if (cleaned.isBlank()) {
            dispatchMediaKey(context, "play_pause")
            return "Melanjutkan pemutar musik di HP."
        }

        val searchIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
            putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
            putExtra(SearchManager.QUERY, cleaned)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(searchIntent)
            "Memutar \"$cleaned\" di pemutar musik HP."
        } catch (_: Exception) {
            val fallbackUrl = "https://music.youtube.com/search?q=${Uri.encode(cleaned)}"
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
                "Membuka pencarian \"$cleaned\" di YouTube Music."
            } catch (_: Exception) {
                "Tidak ditemukan aplikasi pemutar musik atau browser di perangkat."
            }
        }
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
