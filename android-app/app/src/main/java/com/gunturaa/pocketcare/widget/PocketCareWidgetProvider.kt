package com.gunturaa.pocketcare.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.gunturaa.pocketcare.MainActivity
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.ByteFormatter
import com.gunturaa.pocketcare.core.DeviceMonitor
import com.gunturaa.pocketcare.core.XiaozhiSessionManager
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.service.XiaozhiVoiceService

class PocketCareWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, PocketCareWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgets(context, mgr, ids)
            }
        }

        private fun updateWidgets(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
            val telemetry = DeviceMonitor(context).readTelemetry()
            val ramText = "RAM bebas ${ByteFormatter.formatBytes(telemetry.ramAvailBytes)}"
            val storageText = "Memori bebas ${ByteFormatter.formatBytes(telemetry.storageAvailBytes)}"
            val xzState = XiaozhiSessionManager.snapshot.value.state
            val voiceLabel = when (xzState) {
                XiaozhiState.LISTENING -> "Kirim"
                XiaozhiState.SPEAKING -> "Menjawab"
                XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> "..."
                else -> "Bicara"
            }

            val homeIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val homePending = PendingIntent.getActivity(
                context,
                101,
                homeIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // Direct talk without opening MainActivity
            val voicePending = XiaozhiVoiceService.createToggleTalkPendingIntent(context)

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_pocketcare).apply {
                    setTextViewText(R.id.widget_ram_text, ramText)
                    setTextViewText(R.id.widget_storage_text, storageText)
                    setTextViewText(R.id.widget_btn_voice, voiceLabel)
                    setOnClickPendingIntent(R.id.widget_root, homePending)
                    setOnClickPendingIntent(R.id.widget_btn_voice, voicePending)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
