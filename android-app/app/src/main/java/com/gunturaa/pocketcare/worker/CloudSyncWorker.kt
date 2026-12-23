package com.gunturaa.pocketcare.worker

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.gunturaa.pocketcare.PocketCareApp
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.DeviceMonitor
import com.gunturaa.pocketcare.core.GasClient
import com.gunturaa.pocketcare.core.WalletBalanceCalculator
import com.gunturaa.pocketcare.data.PocketCareDb
import com.gunturaa.pocketcare.data.PocketCarePrefs
import java.util.concurrent.TimeUnit

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PocketCarePrefs(applicationContext)
        val db = PocketCareDb(applicationContext)
        val monitor = DeviceMonitor(applicationContext)
        val settings = prefs.getAutomationSettings()
        val config = prefs.getCloudConfig()
        val telemetry = monitor.readTelemetry()

        val availRamMb = telemetry.ramAvailBytes / (1024L * 1024L)
        if (settings.lowRamAlertEnabled && availRamMb < settings.lowRamThresholdMb) {
            postReminder(
                id = 2001,
                title = "RAM bebas tersisa ${availRamMb} MB",
                body = "Buka tab RAM di PocketCare untuk mengistirahatkan aplikasi latar belakang."
            )
        }

        if (!config.isConfigured) {
            return Result.success()
        }

        if (settings.wifiOnlySync && !telemetry.isWifiConnected) {
            return Result.success()
        }

        val client = GasClient()

        val pendingFinance = db.listUnsyncedFinance(limit = 50)
        if (pendingFinance.isNotEmpty()) {
            val (ok, syncedIds) = client.syncFinanceBatch(config, pendingFinance)
            if (ok && syncedIds.isNotEmpty()) {
                db.markFinanceSynced(syncedIds)
                db.logActivity(
                    ByteFormatter.formatIsoNow(),
                    "Cloud",
                    "Sinkronisasi ${syncedIds.size} transaksi selesai",
                    "Tersimpan di Google Sheets"
                )
            }
        }

        val pendingAlerts = db.listUnsyncedSecurityAlerts(limit = 20)
        for (alert in pendingAlerts) {
            if (client.sendSecurityAlert(config, alert)) {
                db.markSecurityAlertSynced(alert.id)
            }
        }

        val allFinance = db.listFinance(limit = 200)
        val wallets = WalletBalanceCalculator.compute(prefs, allFinance)
        val weights = db.listWeightLogs(limit = 60)
        val meals = db.listRecentMeals(limit = 60)
        val notes = db.listNoteEntries(limit = 40)
        client.syncSnapshot(config, wallets, weights, meals, notes)

        client.sendTelemetry(config, telemetry, prefs.getFreedBytesTotal())
        return Result.success()
    }

    private fun postReminder(id: Int, title: String, body: String) {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notif = NotificationCompat.Builder(applicationContext, PocketCareApp.CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_pocketcare)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        nm.notify(id, notif)
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "pocketcare_periodic_sync"
        private const val IMMEDIATE_WORK_NAME = "pocketcare_immediate_sync"

        fun schedulePeriodic(context: Context, wifiOnly: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<CloudSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                req
            )
        }

        fun enqueueImmediate(context: Context, wifiOnly: Boolean) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
        }
    }
}
