package com.gunturaa.pocketcare.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.AlarmClock
import java.net.URLEncoder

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

    fun setFlashlight(context: Context, enable: Boolean): Pair<Boolean, String> {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
            if (cameraId == null) {
                false to "Perangkat ini tidak memiliki lampu flash kamera."
            } else {
                cm.setTorchMode(cameraId, enable)
                true to if (enable) "Senter HP dinyalakan." else "Senter HP dimatikan."
            }
        } catch (e: Exception) {
            false to "Gagal mengatur senter: ${e.message ?: "kamera sedang dipakai"}."
        }
    }

    fun openInstalledApp(context: Context, rawName: String): Pair<Boolean, String> {
        val q = rawName.trim().lowercase()
        if (q.isBlank()) return false to "Sebutkan nama aplikasi yang ingin dibuka."
        val pm = context.packageManager
        val knownPackages = mapOf(
            "whatsapp" to "com.whatsapp",
            "wa" to "com.whatsapp",
            "instagram" to "com.instagram.android",
            "ig" to "com.instagram.android",
            "tiktok" to "com.zhiliaoapp.musically",
            "youtube" to "com.google.android.youtube",
            "spotify" to "com.spotify.music",
            "chrome" to "com.android.chrome",
            "maps" to "com.google.android.apps.maps",
            "google maps" to "com.google.android.apps.maps",
            "gojek" to "com.gojek.app",
            "grab" to "com.grabtaxi.passenger",
            "shopee" to "com.shopee.id",
            "dana" to "id.dana",
            "ovo" to "ovo.id",
            "bca" to "com.bca",
            "bri" to "id.co.bri.brimo",
            "brimo" to "id.co.bri.brimo",
            "telegram" to "org.telegram.messenger",
            "mobile legends" to "com.mobile.legends",
            "ml" to "com.mobile.legends"
        )
        val directPkg = knownPackages[q]
        if (directPkg != null) {
            val launch = pm.getLaunchIntentForPackage(directPkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return true to "Membuka $rawName."
            }
        }
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)
        val matched = apps.firstOrNull { ri ->
            val label = ri.loadLabel(pm).toString().lowercase()
            val pkg = ri.activityInfo.packageName.lowercase()
            label.contains(q) || pkg.contains(q)
        }
        if (matched != null) {
            val launch = pm.getLaunchIntentForPackage(matched.activityInfo.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return true to "Membuka ${matched.loadLabel(pm)}."
            }
        }
        return false to "Aplikasi '$rawName' tidak ditemukan di HP ini."
    }

    fun openWhatsAppDraft(context: Context, phoneOrEmpty: String, message: String): Pair<Boolean, String> {
        val cleanText = message.trim()
        val digits = phoneOrEmpty.filter { it.isDigit() }.let { d ->
            when {
                d.startsWith("0") -> "62" + d.drop(1)
                else -> d
            }
        }
        return try {
            if (digits.length >= 9) {
                val enc = URLEncoder.encode(cleanText, "UTF-8")
                val uri = Uri.parse("https://wa.me/$digits?text=$enc")
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true to "Membuka draft WhatsApp ke $digits."
            } else {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage("com.whatsapp")
                    putExtra(Intent.EXTRA_TEXT, cleanText)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true to "Membuka WhatsApp dengan pesan siap kirim."
            }
        } catch (_: Exception) {
            false to "WhatsApp belum terpasang di HP ini."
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
