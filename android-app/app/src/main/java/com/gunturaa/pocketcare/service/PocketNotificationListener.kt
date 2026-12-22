package com.gunturaa.pocketcare.service

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.gunturaa.pocketcare.PocketCareApp
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.NotificationParser
import com.gunturaa.pocketcare.core.PhishingDetector
import com.gunturaa.pocketcare.data.FinanceEntry
import com.gunturaa.pocketcare.data.PocketCareDb
import com.gunturaa.pocketcare.data.PocketCarePrefs
import com.gunturaa.pocketcare.data.SecurityAlert
import com.gunturaa.pocketcare.worker.CloudSyncWorker
import java.util.UUID

class PocketNotificationListener : NotificationListenerService() {

    private var lastFingerprint: String = ""
    private var lastTimestampMs: Long = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        if (title.isBlank() && text.isBlank()) return

        // Suppress duplicate postings emitted within 3 seconds by Android notification updates.
        val fingerprint = "$pkg|$title|$text"
        val now = System.currentTimeMillis()
        if (fingerprint == lastFingerprint && (now - lastTimestampMs) < 3_000L) return
        lastFingerprint = fingerprint
        lastTimestampMs = now

        val prefs = PocketCarePrefs(applicationContext)
        val settings = prefs.getAutomationSettings()
        val db = PocketCareDb(applicationContext)

        if (settings.phishingGuardEnabled && PhishingDetector.isMonitoredChatPackage(pkg)) {
            val finding = PhishingDetector.inspect(pkg, title, text)
            if (finding != null) {
                val iso = ByteFormatter.formatIsoNow(now)
                val alert = SecurityAlert(
                    id = UUID.randomUUID().toString(),
                    timestamp = iso,
                    severity = finding.severity,
                    sourceApp = pkg,
                    reason = finding.reason,
                    snippet = "$title: $text".take(180),
                    synced = false
                )
                db.insertSecurityAlert(alert)
                db.logActivity(iso, "Security", "Peringatan Phishing (${finding.severity})", finding.reason)
                showSecurityWarningNotification(finding.reason, title)
                CloudSyncWorker.enqueueImmediate(applicationContext, settings.wifiOnlySync)
            }
        }

        if (settings.financeListenerEnabled && NotificationParser.isFinancePackage(pkg)) {
            val parsed = NotificationParser.parse(pkg, title, text)
            if (parsed != null) {
                val iso = ByteFormatter.formatIsoNow(now)
                val entry = FinanceEntry(
                    id = UUID.randomUUID().toString(),
                    timestamp = iso,
                    direction = parsed.direction,
                    amount = parsed.amount,
                    merchant = parsed.merchant,
                    sourceApp = parsed.sourceApp,
                    category = parsed.category,
                    rawNote = "$title | $text".take(200),
                    synced = false
                )
                db.insertFinance(entry)
                val prefix = if (parsed.direction == "IN") "+" else "-"
                db.logActivity(
                    iso,
                    "Finance",
                    "Tercatat otomatis ($prefix${ByteFormatter.formatRupiah(parsed.amount)})",
                    "${parsed.merchant} via ${parsed.sourceApp}"
                )
                CloudSyncWorker.enqueueImmediate(applicationContext, settings.wifiOnlySync)
            }
        }
    }

    private fun showSecurityWarningNotification(reason: String, sender: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(applicationContext, PocketCareApp.CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_pocketcare)
            .setContentTitle("Peringatan Keamanan PocketCare")
            .setContentText("$reason (Dari: ${sender.ifBlank { "Chat" }})")
            .setStyle(NotificationCompat.BigTextStyle().bigText("$reason\nPengirim: ${sender.ifBlank { "Tidak diketahui" }}\nJangan klik atau instal file dari pesan tersebut."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        nm.notify((System.currentTimeMillis() % 100_000).toInt(), notif)
    }
}
