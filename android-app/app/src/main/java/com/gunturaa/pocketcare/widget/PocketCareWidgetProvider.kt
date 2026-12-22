package com.gunturaa.pocketcare.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.gunturaa.pocketcare.MainActivity
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.DeviceMonitor

class PocketCareWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val telemetry = DeviceMonitor(context).readTelemetry()
        val ramText = "RAM bebas: ${ByteFormatter.formatBytes(telemetry.ramAvailBytes)}"
        val storageText = "Memori bebas: ${ByteFormatter.formatBytes(telemetry.storageAvailBytes)}"

        val homeIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val homePending = PendingIntent.getActivity(
            context,
            101,
            homeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val voiceIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_TAB, "VOICE")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val voicePending = PendingIntent.getActivity(
            context,
            102,
            voiceIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_pocketcare).apply {
                setTextViewText(R.id.widget_ram_text, ramText)
                setTextViewText(R.id.widget_storage_text, storageText)
                setOnClickPendingIntent(R.id.widget_root, homePending)
                setOnClickPendingIntent(R.id.widget_btn_voice, voicePending)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
