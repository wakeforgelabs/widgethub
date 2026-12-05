package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Network Speed — 2x2. Live download / upload rate from TrafficStats.
 * Each refresh samples the total bytes and divides by the time since
 * the last sample (stored in prefs), so the number is the average speed
 * over the last minute — the widget refreshes every minute via the tick,
 * and tapping re-samples immediately. Honest limits: TrafficStats counts
 * since boot, so a reboot resets the baseline (handled — the first
 * sample after a reboot just shows 0 until the next one); some devices
 * report UNSUPPORTED and the widget then shows "—".
 */
class NetworkSpeedWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REFRESH) {
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_REFRESH = "com.widgethub.app.tools.NET_SPEED_REFRESH"

        private fun formatRate(bytesPerSec: Float): String = when {
            bytesPerSec < 0 -> "—"
            bytesPerSec < 1024 -> "${bytesPerSec.toInt()} B/s"
            bytesPerSec < 1024 * 1024 -> "%.1f KB/s".format(bytesPerSec / 1024f)
            else -> "%.2f MB/s".format(bytesPerSec / (1024f * 1024f))
        }

        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val now = System.currentTimeMillis()
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            val lastRx = prefs.getLong(WidgetHubPrefs.KEY_NET_LAST_RX, -1L)
            val lastTx = prefs.getLong(WidgetHubPrefs.KEY_NET_LAST_TX, -1L)
            val lastTime = prefs.getLong(WidgetHubPrefs.KEY_NET_LAST_TIME, 0L)
            var down = -1f
            var up = -1f
            if (rx >= 0 && tx >= 0 && lastRx >= 0 && lastTx >= 0 && lastTime > 0 && now > lastTime) {
                val dt = (now - lastTime) / 1000f
                // Reboot resets TrafficStats to 0 — a negative delta means
                // the counters restarted; show 0 and re-baseline.
                down = ((rx - lastRx).coerceAtLeast(0) / dt)
                up = ((tx - lastTx).coerceAtLeast(0) / dt)
            }
            prefs.edit {
                putLong(WidgetHubPrefs.KEY_NET_LAST_RX, rx.coerceAtLeast(0L))
                putLong(WidgetHubPrefs.KEY_NET_LAST_TX, tx.coerceAtLeast(0L))
                putLong(WidgetHubPrefs.KEY_NET_LAST_TIME, now)
            }
            val views = RemoteViews(context.packageName, R.layout.widget_network_speed)
            views.setTextViewText(R.id.net_down, formatRate(down))
            views.setTextViewText(R.id.net_up, formatRate(up))
            views.setTextColor(R.id.net_down, WidgetUtils.inkColor())
            views.setTextColor(R.id.net_up, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.net_down, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 18f),
            )
            views.setTextViewTextSize(
                R.id.net_up, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 18f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(context, ACTION_REFRESH, 471, NetworkSpeedWidget::class.java),
            )
            WidgetUtils.updateAll(context, NetworkSpeedWidget::class.java, views)
        }
    }
}
