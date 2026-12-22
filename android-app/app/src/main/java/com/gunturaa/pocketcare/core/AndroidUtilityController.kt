package com.gunturaa.pocketcare.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock

object AndroidUtilityController {

    fun setTimer(context: Context, minutes: Int, label: String): String {
        val clampedMin = minutes.coerceIn(1, 1440)
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, clampedMin * 60)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Timer PocketCare" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            "Timer $clampedMin menit dipasang ($label)."
        } catch (_: Exception) {
            "Aplikasi Jam Android tidak ditemukan untuk memasang timer."
        }
    }

    fun setAlarm(context: Context, hour: Int, minute: Int, label: String): String {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, h)
            putExtra(AlarmClock.EXTRA_MINUTES, m)
            putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Alarm PocketCare" })
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            "Alarm pukul %02d:%02d dipasang.".format(h, m)
        } catch (_: Exception) {
            "Aplikasi Jam Android tidak ditemukan untuk memasang alarm."
        }
    }

    fun readPhoneClipboard(context: Context): String {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = cm.primaryClip ?: return ""
        if (clip.itemCount == 0) return ""
        return clip.getItemAt(0).coerceToText(context)?.toString().orEmpty().trim()
    }

    fun writePhoneClipboard(context: Context, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("PocketCare Linux", text))
    }
}
