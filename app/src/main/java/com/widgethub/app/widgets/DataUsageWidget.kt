package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.TrafficStats
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Data Usage — 2x2. Mobile + Wi-Fi data used TODAY, from TrafficStats.
 * TrafficStats counts since boot, so the widget stores a baseline at
 * midnight (date + byte counts in prefs) and shows the difference;
 * a reboot resets the counters, which the code detects (counters below
 * the baseline) and re-baselines. Tap opens the system data-usage
 * settings. Honest limits: this is device-wide traffic, not per-app,
 * and it counts all traffic including the system itself; on devices
 * where TrafficStats is unsupported it shows "—".
 */
class DataUsageWidget : AppWidgetProvider() {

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

    companion object {
        private fun formatBytes(bytes: Long): String = when {
            bytes < 0 -> "—"
            bytes < 1024 * 1024 -> "%.1f MB".format(bytes / (1024f * 1024f))
            bytes < 1024L * 1024L * 1024L -> "%.2f GB".format(bytes / (1024f * 1024f * 1024f))
            else -> "%.1f GB".format(bytes / (1024f * 1024f * 1024f))
        }

        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val mobileNow = TrafficStats.getMobileRxBytes() + TrafficStats.getMobileTxBytes()
            val totalNow = TrafficStats.getTotalRxBytes() + TrafficStats.getTotalTxBytes()
            var baseMobile = prefs.getLong(WidgetHubPrefs.KEY_DATA_BASE_MOBILE, -1L)
            var baseTotal = prefs.getLong(WidgetHubPrefs.KEY_DATA_BASE_TOTAL, -1L)
            val storedDate = prefs.getString(WidgetHubPrefs.KEY_DATA_DATE, null)
            // New day, first run, or reboot (counters below baseline): re-baseline.
            if (storedDate != today || baseMobile < 0 || baseTotal < 0 ||
                mobileNow < baseMobile || totalNow < baseTotal
            ) {
                baseMobile = mobileNow.coerceAtLeast(0L)
                baseTotal = totalNow.coerceAtLeast(0L)
                prefs.edit {
                    putString(WidgetHubPrefs.KEY_DATA_DATE, today)
                    putLong(WidgetHubPrefs.KEY_DATA_BASE_MOBILE, baseMobile)
                    putLong(WidgetHubPrefs.KEY_DATA_BASE_TOTAL, baseTotal)
                }
            }
            val mobileUsed = if (mobileNow < 0) -1L else (mobileNow - baseMobile).coerceAtLeast(0L)
            val totalUsed = if (totalNow < 0) -1L else (totalNow - baseTotal).coerceAtLeast(0L)
            val wifiUsed = if (mobileUsed < 0 || totalUsed < 0) -1L
            else (totalUsed - mobileUsed).coerceAtLeast(0L)

            val views = RemoteViews(context.packageName, R.layout.widget_data_usage)
            views.setTextViewText(R.id.data_total, formatBytes(totalUsed))
            views.setTextViewText(R.id.data_mobile, formatBytes(mobileUsed))
            views.setTextViewText(R.id.data_wifi, formatBytes(wifiUsed))
            views.setTextColor(R.id.data_total, WidgetUtils.inkColor())
            views.setTextColor(R.id.data_mobile, WidgetUtils.inkColor())
            views.setTextColor(R.id.data_wifi, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.data_total, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 30f),
            )
            // ACTION_DATA_USAGE_SETTINGS exists since API 28 and may not
            // resolve on every device — check first, fall back to Settings.
            val dataIntent = Intent(Settings.ACTION_DATA_USAGE_SETTINGS)
            val resolves = dataIntent.resolveActivity(context.packageManager) != null
            val settingsIntent = if (resolves) dataIntent else Intent(Settings.ACTION_SETTINGS)
            val pending = PendingIntent.getActivity(
                context, 0, settingsIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, DataUsageWidget::class.java, views)
        }
    }
}
