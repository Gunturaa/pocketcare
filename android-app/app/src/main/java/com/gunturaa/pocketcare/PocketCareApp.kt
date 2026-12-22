package com.gunturaa.pocketcare

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.gunturaa.pocketcare.core.XiaozhiSessionManager
import com.gunturaa.pocketcare.data.PocketCarePrefs
import com.gunturaa.pocketcare.worker.CloudSyncWorker

class PocketCareApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        XiaozhiSessionManager.ensureInitialized(this)
        val settings = PocketCarePrefs(this).getAutomationSettings()
        CloudSyncWorker.schedulePeriodic(this, settings.wifiOnlySync)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return

        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Peringatan Keamanan",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi segera jika terdeteksi file .apk atau tautan phishing."
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Pengingat RAM & Memori",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Pengingat berkala saat RAM bebas menipis atau jadwal bersih memori."
        }

        val voiceChannel = NotificationChannel(
            CHANNEL_VOICE,
            "Asisten Suara Pita",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Sesi suara Pita langsung dari widget layar utama."
        }

        val musicChannel = NotificationChannel(
            CHANNEL_MUSIC,
            "Pemutar Musik Pita",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Kontrol musik YouTube latar belakang (Pause / Lanjut / Stop)."
        }

        nm.createNotificationChannel(alertChannel)
        nm.createNotificationChannel(reminderChannel)
        nm.createNotificationChannel(voiceChannel)
        nm.createNotificationChannel(musicChannel)
    }

    companion object {
        const val CHANNEL_ALERTS = "pocketcare_alerts"
        const val CHANNEL_REMINDERS = "pocketcare_reminders"
        const val CHANNEL_VOICE = "pocketcare_voice"
        const val CHANNEL_MUSIC = "pocketcare_music"
    }
}
