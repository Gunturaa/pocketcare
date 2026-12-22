package com.gunturaa.pocketcare.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.app.NotificationCompat
import com.gunturaa.pocketcare.MainActivity
import com.gunturaa.pocketcare.PocketCareApp
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.BackgroundMusicPlayer

/**
 * Custom WebView that keeps Chromium media playback active even when the user switches
 * to the home screen, opens another app, or turns off the display.
 */
private class BackgroundAudioWebView(context: Context) : WebView(context) {
    override fun onWindowVisibilityChanged(visibility: Int) {
        // Always report VISIBLE so Chromium does not freeze audio decoding in background.
        super.onWindowVisibilityChanged(View.VISIBLE)
    }
}

/**
 * Foreground Service hosting PocketCare's background YouTube audio WebView.
 * Keeps music playing on the home screen / other apps and provides Pause/Resume/Stop
 * controls directly in the Android notification shade and lock screen.
 */
class MusicPlaybackService : Service() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var webView: BackgroundAudioWebView? = null
    private var wakeLock: PowerManager.WakeLock? = null

    private var currentTitle: String = ""
    private var currentVideoId: String = ""
    private var isPaused: Boolean = false
    private var sleepTimerMinutes: Int = 0
    private val sleepStopRunnable = Runnable { stopPlaybackAndSelf() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        initWebView()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initWebView() {
        if (webView != null) return
        webView = BackgroundAudioWebView(applicationContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val scheme = request?.url?.scheme?.lowercase() ?: return false
                    return scheme != "http" && scheme != "https"
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (url.isNullOrBlank() || url == "about:blank") return
                    injectBackgroundPlaybackScript(view)
                }
            }
        }
    }

    private fun injectBackgroundPlaybackScript(view: WebView?) {
        val js = """
            (function(){
              try {
                Object.defineProperty(document, 'hidden', { configurable: true, get: function(){ return false; } });
                Object.defineProperty(document, 'visibilityState', { configurable: true, get: function(){ return 'visible'; } });
                document.addEventListener('visibilitychange', function(e){ e.stopImmediatePropagation(); }, true);
              } catch(e) {}
              var tries = 0;
              var timer = setInterval(function(){
                tries++;
                var v = document.querySelector('video');
                if (v) {
                  v.muted = false;
                  v.volume = 1.0;
                  if (v.paused) {
                    var p = v.play();
                    if (p && p.catch) p.catch(function(){});
                  }
                }
                var unmute = document.querySelector('.ytp-unmute, button[aria-label*="Unmute"], button[aria-label*="suara"]');
                if (unmute) unmute.click();
                var playBtn = document.querySelector('button.ytp-large-play-button, button[aria-label="Play"], button[aria-label="Putar"]');
                if (playBtn && (!v || v.paused)) playBtn.click();
                if ((v && !v.paused && !v.muted) || tries > 22) clearInterval(timer);
              }, 400);
            })();
        """.trimIndent()
        view?.evaluateJavascript(js, null)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY -> {
                val vid = intent.getStringExtra(EXTRA_VIDEO_ID).orEmpty()
                val title = intent.getStringExtra(EXTRA_TITLE).orEmpty().ifBlank { "Musik YouTube" }
                if (vid.isBlank()) {
                    stopPlaybackAndSelf()
                    return START_NOT_STICKY
                }
                currentVideoId = vid
                currentTitle = title
                isPaused = false
                startForegroundSafe()
                acquireWakeLock()
                BackgroundMusicPlayer.syncStateFromService(
                    isPlaying = true,
                    isPaused = false,
                    isLoading = false,
                    title = currentTitle,
                    videoId = currentVideoId
                )
                mainHandler.post {
                    initWebView()
                    webView?.onResume()
                    webView?.resumeTimers()
                    webView?.loadUrl("https://m.youtube.com/watch?v=$vid")
                }
                updateNotification()
            }
            ACTION_TOGGLE_PAUSE -> {
                if (currentVideoId.isBlank()) {
                    stopPlaybackAndSelf()
                    return START_NOT_STICKY
                }
                isPaused = !isPaused
                if (isPaused) {
                    releaseWakeLock()
                    mainHandler.post {
                        webView?.evaluateJavascript(
                            "(function(){var v=document.querySelector('video');if(v)v.pause();})();",
                            null
                        )
                    }
                    BackgroundMusicPlayer.syncStateFromService(
                        isPlaying = false,
                        isPaused = true,
                        isLoading = false,
                        title = currentTitle,
                        videoId = currentVideoId
                    )
                } else {
                    acquireWakeLock()
                    mainHandler.post {
                        webView?.onResume()
                        webView?.resumeTimers()
                        webView?.evaluateJavascript(
                            "(function(){var v=document.querySelector('video');if(v){v.muted=false;v.volume=1.0;v.play();}})();",
                            null
                        )
                    }
                    BackgroundMusicPlayer.syncStateFromService(
                        isPlaying = true,
                        isPaused = false,
                        isLoading = false,
                        title = currentTitle,
                        videoId = currentVideoId
                    )
                }
                updateNotification()
            }
            ACTION_SET_SLEEP_TIMER -> {
                val mins = intent.getIntExtra(EXTRA_SLEEP_MINUTES, 0).coerceIn(0, 180)
                mainHandler.removeCallbacks(sleepStopRunnable)
                sleepTimerMinutes = mins
                if (mins > 0 && currentVideoId.isNotBlank()) {
                    mainHandler.postDelayed(sleepStopRunnable, mins * 60_000L)
                }
                BackgroundMusicPlayer.syncStateFromService(
                    isPlaying = !isPaused && currentVideoId.isNotBlank(),
                    isPaused = isPaused,
                    isLoading = false,
                    title = currentTitle,
                    videoId = currentVideoId,
                    sleepTimerMinutes = sleepTimerMinutes
                )
                if (currentVideoId.isNotBlank()) updateNotification()
            }
            ACTION_STOP -> {
                stopPlaybackAndSelf()
            }
            else -> {
                if (currentVideoId.isBlank()) stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundSafe() {
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } catch (_: Exception) {
                startForeground(NOTIF_ID, notif)
            }
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }

    private fun updateNotification() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            601,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleIntent = Intent(this, MusicPlaybackService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val togglePending = PendingIntent.getService(
            this,
            602,
            toggleIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, MusicPlaybackService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            603,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timerSuffix = if (sleepTimerMinutes > 0) " · Timer ${sleepTimerMinutes}m" else ""
        val statusText = (if (isPaused) "Dijeda · Pita Musik" else "Sedang diputar · Pita Musik") + timerSuffix
        val toggleLabel = if (isPaused) "Lanjut" else "Pause"

        return NotificationCompat.Builder(this, PocketCareApp.CHANNEL_MUSIC)
            .setSmallIcon(R.drawable.ic_xiaozhi_mascot)
            .setContentTitle(currentTitle.ifBlank { "Musik Pita" })
            .setContentText(statusText)
            .setOngoing(!isPaused)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .addAction(0, toggleLabel, togglePending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun acquireWakeLock() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "PocketCare:MusicWakeLock")
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(2 * 60 * 60 * 1000L) // 2-hour safety ceiling
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Exception) {
        }
    }

    private fun stopPlaybackAndSelf() {
        mainHandler.removeCallbacks(sleepStopRunnable)
        sleepTimerMinutes = 0
        currentVideoId = ""
        currentTitle = ""
        isPaused = false
        releaseWakeLock()
        BackgroundMusicPlayer.syncStateFromService(
            isPlaying = false,
            isPaused = false,
            isLoading = false,
            title = "",
            videoId = "",
            sleepTimerMinutes = 0
        )
        mainHandler.post {
            try {
                webView?.evaluateJavascript("(function(){var v=document.querySelector('video');if(v)v.pause();})();", null)
                webView?.loadUrl("about:blank")
            } catch (_: Exception) {
            }
        }
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        mainHandler.post {
            try {
                webView?.loadUrl("about:blank")
                webView?.destroy()
            } catch (_: Exception) {
            }
            webView = null
        }
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY = "com.gunturaa.pocketcare.music.PLAY"
        const val ACTION_TOGGLE_PAUSE = "com.gunturaa.pocketcare.music.TOGGLE_PAUSE"
        const val ACTION_SET_SLEEP_TIMER = "com.gunturaa.pocketcare.music.SLEEP_TIMER"
        const val ACTION_STOP = "com.gunturaa.pocketcare.music.STOP"
        const val EXTRA_VIDEO_ID = "extra_video_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_SLEEP_MINUTES = "extra_sleep_minutes"
        private const val NOTIF_ID = 4208
    }
}
