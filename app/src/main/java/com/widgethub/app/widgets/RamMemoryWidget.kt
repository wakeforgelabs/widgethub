package com.widgethub.app.widgets

import android.app.ActivityManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * RAM / Memory — 2x2. Real RAM use from ActivityManager.MemoryInfo:
 * used / total in GB, a 3D donut ring (drawDonut3D) with the used % in
 * the centre, and free space. The ring turns red past 90% full.
 * Tap opens the system app settings (where memory use per app lives).
 * Refreshed every minute by the tick, so the number stays current.
 */
class RamMemoryWidget : AppWidgetProvider() {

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
        private fun gb(bytes: Long): String {
            val value = bytes / 1_073_741_824.0
            return if (value >= 100) "${value.toInt()} GB" else "%.1f GB".format(value)
        }

        fun refresh(context: Context) {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(info)
            val total = info.totalMem
            val free = info.availMem
            val used = (total - free).coerceAtLeast(0L)
            val usedPct = if (total > 0) (used * 100 / total).toInt() else 0
            val views = RemoteViews(context.packageName, R.layout.widget_storage)
            // Shared layout with Storage — the label must say RAM here.
            views.setTextViewText(R.id.storage_label, "RAM")
            val ringColor = if (usedPct > 90) Color.parseColor("#E5484D")
            else WidgetHubPrefs.accent(context)
            views.setImageViewBitmap(
                R.id.storage_ring,
                WidgetUtils.drawDonut3D(
                    512, usedPct / 100f, ringColor,
                    Color.parseColor("#22000000"), "$usedPct%", "RAM used",
                ),
            )
            views.setTextViewText(R.id.storage_used, "${gb(used)} used")
            views.setTextViewText(
                R.id.storage_free, "of ${gb(total)} · ${gb(free)} free",
            )
            views.setTextColor(R.id.storage_used, WidgetUtils.inkColor())
            views.setTextColor(R.id.storage_free, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.storage_used, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            views.setTextViewTextSize(
                R.id.storage_free, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            val intent = Intent(Settings.ACTION_APPLICATION_SETTINGS)
            val pending = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, RamMemoryWidget::class.java, views)
        }
    }
}
