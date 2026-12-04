package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R

/** WidgetHub's own 2. Storage — 2×2. Real internal-storage use from
 *  StatFs: used / total in GB, a progress bar, and free space. Tap opens
 *  the system storage settings. No fake numbers, no estimates. */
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
            views.setTextViewText(
                R.id.storage_used, "${gb(used)} used of ${gb(total)}",
            )
            views.setTextViewText(R.id.storage_free, "${gb(free)} free")
            views.setTextColor(R.id.storage_used, WidgetUtils.inkColor())
            views.setTextColor(R.id.storage_free, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.storage_used, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            views.setProgressBar(R.id.storage_bar, 100, usedPct, false)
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
