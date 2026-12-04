package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Tools 7. Stopwatch — 2×2. Start / pause / reset, live time. The time
 * itself is an android.widget.Chronometer, which the launcher updates
 * every second on its own — no per-second wakeups needed. State lives in
 * prefs so a pause survives a reboot.
 */
class StopwatchWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_TOGGLE -> {
                val p = WidgetHubPrefs.prefs(context)
                val running = p.getBoolean(WidgetHubPrefs.KEY_SW_RUNNING, false)
                val now = SystemClock.elapsedRealtime()
                if (running) {
                    val base = p.getLong(WidgetHubPrefs.KEY_SW_BASE, now)
                    p.edit {
                        putLong(WidgetHubPrefs.KEY_SW_OFFSET, now - base)
                        putBoolean(WidgetHubPrefs.KEY_SW_RUNNING, false)
                    }
                } else {
                    val offset = p.getLong(WidgetHubPrefs.KEY_SW_OFFSET, 0L)
                    p.edit {
                        putLong(WidgetHubPrefs.KEY_SW_BASE, now - offset)
                        putBoolean(WidgetHubPrefs.KEY_SW_RUNNING, true)
                    }
                }
                refresh(context)
                return
            }
            ACTION_RESET -> {
                WidgetHubPrefs.prefs(context).edit {
                    putLong(WidgetHubPrefs.KEY_SW_BASE, SystemClock.elapsedRealtime())
                    putLong(WidgetHubPrefs.KEY_SW_OFFSET, 0L)
                    putBoolean(WidgetHubPrefs.KEY_SW_RUNNING, false)
                }
                refresh(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "com.widgethub.app.tools.SW_TOGGLE"
        const val ACTION_RESET = "com.widgethub.app.tools.SW_RESET"

        fun refresh(context: Context) {
            val p = WidgetHubPrefs.prefs(context)
            val running = p.getBoolean(WidgetHubPrefs.KEY_SW_RUNNING, false)
            val base = p.getLong(
                WidgetHubPrefs.KEY_SW_BASE, SystemClock.elapsedRealtime(),
            )
            val views = RemoteViews(context.packageName, R.layout.widget_stopwatch)
            views.setChronometer(R.id.sw_chrono, base, "%s", running)
            views.setTextViewText(
                R.id.btn_sw_toggle, if (running) "Pause" else "Start",
            )
            views.setOnClickPendingIntent(
                R.id.btn_sw_toggle,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_TOGGLE, 431, StopwatchWidget::class.java,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_sw_reset,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_RESET, 432, StopwatchWidget::class.java,
                ),
            )
            WidgetUtils.updateAll(context, StopwatchWidget::class.java, views)
        }
    }
}
