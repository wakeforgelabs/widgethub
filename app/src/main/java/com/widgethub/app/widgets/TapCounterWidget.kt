package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

class TapCounterWidget : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = WidgetHubPrefs.prefs(context)
        when (intent.action) {
            ACTION_INC -> {
                val next = prefs.getInt(KEY_COUNT, 0) + 1
                prefs.edit { putInt(KEY_COUNT, next) }
                refresh(context)
            }
            ACTION_RESET -> {
                prefs.edit { putInt(KEY_COUNT, 0) }
                refresh(context)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    companion object {
        private const val ACTION_INC = "com.widgethub.app.ACTION_COUNTER_INC"
        private const val ACTION_RESET = "com.widgethub.app.ACTION_COUNTER_RESET"
        private const val KEY_COUNT = "tap_counter_value"

        fun refresh(context: Context) {
            val count = WidgetHubPrefs.prefs(context).getInt(KEY_COUNT, 0)
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_tap_counter)
            views.setTextViewText(R.id.counter_value, count.toString())
            views.setTextColor(R.id.counter_plus, accent)

            val incPending = PendingIntent.getBroadcast(
                context, 4301,
                Intent(context, TapCounterWidget::class.java).apply { action = ACTION_INC },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val resetPending = PendingIntent.getBroadcast(
                context, 4302,
                Intent(context, TapCounterWidget::class.java).apply { action = ACTION_RESET },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.counter_plus, incPending)
            views.setOnClickPendingIntent(R.id.counter_reset, resetPending)

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TapCounterWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views)
        }
    }
}
