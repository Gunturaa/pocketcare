package com.gunturaa.pocketcare.core

import android.Manifest
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.gunturaa.pocketcare.data.BackgroundAppInfo
import com.gunturaa.pocketcare.data.DeviceTelemetry
import com.gunturaa.pocketcare.data.PermissionStatus
import com.gunturaa.pocketcare.service.PocketHibernateAccessibilityService
import com.gunturaa.pocketcare.service.PocketNotificationListener

class DeviceMonitor(private val context: Context) {

    fun readTelemetry(): DeviceTelemetry {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val stat = StatFs(Environment.getDataDirectory().path)
        val storageTotal = stat.totalBytes
        val storageAvail = stat.availableBytes

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val activeNet = cm.activeNetwork
        val caps = if (activeNet != null) cm.getNetworkCapabilities(activeNet) else null
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        return DeviceTelemetry(
            ramTotalBytes = memInfo.totalMem,
            ramAvailBytes = memInfo.availMem,
            isLowMemory = memInfo.lowMemory,
            storageTotalBytes = storageTotal,
            storageAvailBytes = storageAvail,
            batteryPercent = batteryPct,
            isWifiConnected = isWifi
        )
    }

    fun checkPermissions(): PermissionStatus {
        val storageGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        val postNotifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val recordAudioGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        return PermissionStatus(
            storageAccess = storageGranted,
            usageStatsAccess = hasUsageStatsPermission(),
            notificationListener = isNotificationListenerEnabled(),
            accessibilityHibernate = isAccessibilityServiceEnabled(),
            postNotifications = postNotifGranted,
            recordAudio = recordAudioGranted
        )
    }

    fun listRecentHeavyApps(): List<BackgroundAppInfo> {
        if (!hasUsageStatsPermission()) return emptyList()

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val end = System.currentTimeMillis()
        val start = end - 24L * 60L * 60L * 1000L
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end).orEmpty()
        val pm = context.packageManager

        val merged = linkedMapOf<String, Pair<Long, Long>>()
        for (item in stats) {
            val pkg = item.packageName ?: continue
            if (pkg == context.packageName) continue
            val prev = merged[pkg]
            val fg = (prev?.first ?: 0L) + item.totalTimeInForeground
            val last = maxOf(prev?.second ?: 0L, item.lastTimeUsed)
            merged[pkg] = fg to last
        }

        val results = mutableListOf<BackgroundAppInfo>()
        for ((pkg, pair) in merged) {
            if (pair.second <= 0L) continue
            val appInfo = try {
                pm.getApplicationInfo(pkg, 0)
            } catch (_: Exception) {
                continue
            }
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            if (isSystem && !isUpdatedSystem) continue

            val label = pm.getApplicationLabel(appInfo).toString()
            results += BackgroundAppInfo(
                packageName = pkg,
                appName = label,
                lastUsedMs = pair.second,
                foregroundMinutes24h = pair.first / 60_000L
            )
        }

        return results
            .sortedWith(compareByDescending<BackgroundAppInfo> { it.foregroundMinutes24h }.thenByDescending { it.lastUsedMs })
            .take(25)
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        return flat.contains(PocketNotificationListener::class.java.name) || flat.contains(context.packageName)
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        return enabled.contains(PocketHibernateAccessibilityService::class.java.simpleName)
    }
}
