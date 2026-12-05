package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/** WidgetHub's own 2. Storage — 2×2. Real internal-storage use from
 *  StatFs: used / total in GB, a 3D donut ring (drawDonut3D) with the used
 *  % in the centre, and free space. The ring turns red past 90% full.
 *  Tap opens the system storage settings. No fake numbers, no estimates.
 *  NOTE: the full "98.1 GB used of 103 GB" line does not fit a 2×2 cell
 *  at a readable size (470px at 12sp vs 428px available), so it is split
 *  into "98.1 GB used" + "of 103 GB · 5.3 GB free" — same real numbers. */
class StorageWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        private fun gb(bytes: Long): String {
            val value = bytes / 1_073_741_824.0
            return if (value >= 100) "${value.toInt()} GB" else "%.1f GB".format(value)
        }

        fun refresh(context: Context) {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = total - free
            val usedPct = if (total > 0) (used * 100 / total).toInt() else 0
            val views = RemoteViews(context.packageName, R.layout.widget_storage)
            // The layout is shared with the RAM widget — set the label
            // explicitly so this one always says STORAGE.
            views.setTextViewText(R.id.storage_label, "STORAGE")
            // 3D donut: orange arc, red when nearly full, % in the centre.
            val ringColor = if (usedPct > 90) Color.parseColor("#E5484D")
            else WidgetHubPrefs.accent(context)
            views.setImageViewBitmap(
                R.id.storage_ring,
                WidgetUtils.drawDonut3D(
                    512, usedPct / 100f, ringColor,
                    Color.parseColor("#22000000"), "$usedPct%", "used",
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
            val intent = Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            val pending = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, StorageWidget::class.java, views)
        }
    }
}
