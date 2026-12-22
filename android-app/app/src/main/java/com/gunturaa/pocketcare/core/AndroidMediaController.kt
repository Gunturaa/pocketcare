package com.gunturaa.pocketcare.core

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

object AndroidMediaController {

    /**
     * Plays YouTube music directly inside PocketCare's embedded audio player through the phone speaker
     * without launching the external YouTube app.
     */
    fun playMusicOnPhone(context: Context, query: String): String {
        val cleaned = query.trim()
        ensureMediaAudioReady(context)

        if (cleaned.isBlank()) {
            return dispatchMediaKey(context, "play_pause")
        }

        val (_, msg, _) = BackgroundMusicPlayer.playFromYouTube(context, cleaned)
        return msg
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

    fun dispatchMediaKey(context: Context, command: String): String {
        if (BackgroundMusicPlayer.isActive()) {
            return when (command) {
                "stop" -> BackgroundMusicPlayer.stop(context)
                else -> BackgroundMusicPlayer.togglePlayPause(context)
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
