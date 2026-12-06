package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.QrConfigActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

class QrUpiWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { refreshInstance(context, appWidgetManager, it) }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, QrUpiWidget::class.java))
            ids.forEach { refreshInstance(context, manager, it) }
        }

        private fun refreshInstance(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val mode = QrConfigActivity.MODE_UPI
            val payload = prefs.getString(QrConfigActivity.keyPayload(mode, appWidgetId), null)
                ?.takeIf { it.isNotBlank() } ?: "upi://pay?pa=example@upi&pn=WidgetHub"
            val title = prefs.getString(QrConfigActivity.keyTitle(mode, appWidgetId), null)
                ?.takeIf { it.isNotBlank() } ?: "Tap to set UPI QR"
            val sub = prefs.getString(QrConfigActivity.keySub(mode, appWidgetId), "") ?: ""

            val views = RemoteViews(context.packageName, R.layout.widget_aod_square)
            views.setImageViewBitmap(
                R.id.clock_face,
                QrBitmapHelper.generateQrCardBitmap(payload, title, sub),
            )
            val editIntent = Intent(context, QrConfigActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(QrConfigActivity.EXTRA_MODE, mode)
            }
            val pending = PendingIntent.getActivity(
                context,
                appWidgetId + 4100,
                editIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
