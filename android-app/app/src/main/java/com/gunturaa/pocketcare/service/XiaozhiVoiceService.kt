package com.gunturaa.pocketcare.service

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.gunturaa.pocketcare.MainActivity
import com.gunturaa.pocketcare.PocketCareApp
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.XiaozhiSessionManager
import com.gunturaa.pocketcare.data.XiaozhiState

/**
 * Lightweight Foreground Service that powers direct voice chat with Xiaozhi AI
 * straight from the Home Screen Widget without ever opening MainActivity.
 */
class XiaozhiVoiceService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        XiaozhiSessionManager.ensureInitialized(this)
        XiaozhiSessionManager.onStateUpdatedForService = { state, lastLine ->
            if (state == XiaozhiState.DISCONNECTED) {
                stopSelfCleanly()
            } else {
                updateNotification(state, lastLine)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SESSION -> {
                XiaozhiSessionManager.disconnect(this)
                stopSelfCleanly()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_TALK -> {
                val hasMic = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasMic) {
                    val askIntent = Intent(this, MainActivity::class.java).apply {
                        putExtra(MainActivity.EXTRA_OPEN_TAB, "VOICE")
                        putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    }
                    startActivity(askIntent)
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForegroundWithType(XiaozhiSessionManager.snapshot.value.state, null)
                XiaozhiSessionManager.toggleTalkFromWidget(this)
                return START_NOT_STICKY
            }
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    private fun startForegroundWithType(state: XiaozhiState, lastLine: String?) {
        val notification = buildNotification(state, lastLine)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            }
            try {
                startForeground(NOTIF_ID, notification, fgsType)
            } catch (_: Exception) {
                startForeground(NOTIF_ID, notification)
            }
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun updateNotification(state: XiaozhiState, lastLine: String?) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIF_ID, buildNotification(state, lastLine))
    }

    private fun buildNotification(state: XiaozhiState, lastLine: String?): Notification {
        val title = when (state) {
            XiaozhiState.LISTENING -> "Xiaozhi mendengarkan..."
            XiaozhiState.SPEAKING -> "Xiaozhi menjawab..."
            XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> "Menyambung ke Xiaozhi..."
            XiaozhiState.READY -> "Xiaozhi siap bicara"
            XiaozhiState.AWAITING_ACTIVATION -> "Butuh kode 6 digit di aplikasi"
            XiaozhiState.DISCONNECTED -> "Xiaozhi selesai"
        }
        val body = lastLine?.take(90) ?: "Ketuk Bicara/Kirim dari widget atau notifikasi ini."

        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_TAB, "VOICE")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openAppPending = PendingIntent.getActivity(
            this,
            301,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val talkActionLabel = if (state == XiaozhiState.LISTENING) "Kirim" else "Bicara"
        val talkPending = createToggleTalkPendingIntent(this)
        val stopPending = createStopPendingIntent(this)

        return NotificationCompat.Builder(this, PocketCareApp.CHANNEL_VOICE)
            .setSmallIcon(R.drawable.ic_xiaozhi_mascot)
            .setContentTitle(title)
            .setContentText(body)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openAppPending)
            .addAction(0, talkActionLabel, talkPending)
            .addAction(0, "Tutup", stopPending)
            .build()
    }

    private fun stopSelfCleanly() {
        XiaozhiSessionManager.onStateUpdatedForService = null
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        XiaozhiSessionManager.onStateUpdatedForService = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE_TALK = "com.gunturaa.pocketcare.action.WIDGET_TOGGLE_TALK"
        const val ACTION_STOP_SESSION = "com.gunturaa.pocketcare.action.WIDGET_STOP_SESSION"
        private const val NOTIF_ID = 4207

        fun createToggleTalkPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, XiaozhiVoiceService::class.java).apply {
                action = ACTION_TOGGLE_TALK
            }
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                PendingIntent.getForegroundService(
                    context,
                    401,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            } else {
                PendingIntent.getService(
                    context,
                    401,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
        }

        fun createStopPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, XiaozhiVoiceService::class.java).apply {
                action = ACTION_STOP_SESSION
            }
            return PendingIntent.getService(
                context,
                402,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
