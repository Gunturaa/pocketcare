package com.gunturaa.pocketcare.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.gunturaa.pocketcare.MainActivity
import com.gunturaa.pocketcare.R
import com.gunturaa.pocketcare.core.XiaozhiSessionManager
import com.gunturaa.pocketcare.data.XiaozhiState
import com.gunturaa.pocketcare.service.XiaozhiVoiceService

/**
 * Direct-talk Home Screen Widget for Xiaozhi AI.
 * Tapping "Bicara" starts/stops voice conversation right from the home screen without launching MainActivity.
 */
class XiaozhiWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, XiaozhiWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgets(context, mgr, ids)
            }
        }

        private fun updateWidgets(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val snap = XiaozhiSessionManager.snapshot.value
            val statusLine = when (snap.state) {
                XiaozhiState.DISCONNECTED -> "Ketuk Bicara tanpa buka app"
                XiaozhiState.CHECKING_OTA, XiaozhiState.CONNECTING -> "Menyambung ke Xiaozhi..."
                XiaozhiState.AWAITING_ACTIVATION -> "Buka app untuk kode 6 digit"
                XiaozhiState.READY -> snap.messages.lastOrNull()?.text?.take(42) ?: "Siap, ketuk Bicara"
                XiaozhiState.LISTENING -> "Mendengarkan... ketuk Kirim"
                XiaozhiState.SPEAKING -> snap.messages.lastOrNull()?.text?.take(42) ?: "Xiaozhi menjawab..."
            }
            val buttonLabel = when (snap.state) {
                XiaozhiState.LISTENING -> "Kirim"
                XiaozhiState.CONNECTING, XiaozhiState.CHECKING_OTA -> "..."
                else -> "Bicara"
            }
            val showStop = snap.state != XiaozhiState.DISCONNECTED

            val talkPending = XiaozhiVoiceService.createToggleTalkPendingIntent(context)
            val stopPending = XiaozhiVoiceService.createStopPendingIntent(context)
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(MainActivity.EXTRA_OPEN_TAB, "VOICE")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                501,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_xiaozhi).apply {
                    setTextViewText(R.id.xiaozhi_widget_status, statusLine)
                    setTextViewText(R.id.xiaozhi_widget_btn_talk, buttonLabel)
                    setViewVisibility(R.id.xiaozhi_widget_btn_stop, if (showStop) View.VISIBLE else View.GONE)
                    setOnClickPendingIntent(R.id.xiaozhi_widget_btn_talk, talkPending)
                    setOnClickPendingIntent(R.id.xiaozhi_widget_mascot, talkPending)
                    setOnClickPendingIntent(R.id.xiaozhi_widget_btn_stop, stopPending)
                    setOnClickPendingIntent(R.id.xiaozhi_widget_text_area, openAppPending)
                }
                mgr.updateAppWidget(id, views)
            }
        }
    }
}
