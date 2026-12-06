package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.CountdownConfigActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Nothing 8. Countdown — 4×1. Black wide pill, dot-matrix DD:HH:MM:SS.
 * Shares the countdown target with the normal Countdown widget (same
 * per-widget prefs key) and the same config screen — tap to pick a date.
 * Unconfigured it shows 00:00:00:00 and "TAP TO SET". The label is
 * truncated (take(14)) before drawing, and the face bitmap is drawn per
 * instance at the widget's real size (nothingWidgetSizePx) so it always
 * fills the widget exactly.
 */
class NothingCountdownWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = WidgetHubPrefs.prefs(context)
        prefs.edit {
            for (id in appWidgetIds) {
                remove(WidgetHubPrefs.countdownTargetKey(id))
                remove(WidgetHubPrefs.countdownLabelKey(id))
            }
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingCountdownWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val target = prefs.getLong(WidgetHubPrefs.countdownTargetKey(appWidgetId), 0L)
            val label = prefs.getString(WidgetHubPrefs.countdownLabelKey(appWidgetId), "")
                ?: ""
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 500, 120)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_countdown)
            if (target == 0L) {
                val bitmap = WidgetUtils.drawNothingCountdown(
                    context, wPx, hPx, "TAP TO SET", 0L, 0L, 0L, 0L,
                )
                views.setImageViewBitmap(R.id.clock_face, bitmap)
            } else {
                val now = Calendar.getInstance().timeInMillis
                var remaining = target - now
                if (remaining < 0) remaining = 0
                val days = TimeUnit.MILLISECONDS.toDays(remaining)
                val hours = TimeUnit.MILLISECONDS.toHours(remaining) % 24
                val minutes = TimeUnit.MILLISECONDS.toMinutes(remaining) % 60
                val seconds = TimeUnit.MILLISECONDS.toSeconds(remaining) % 60
                val bitmap = WidgetUtils.drawNothingCountdown(
                    context, wPx, hPx,
                    label.ifBlank { "COUNTDOWN" }.take(14), days, hours, minutes, seconds,
                )
                views.setImageViewBitmap(R.id.clock_face, bitmap)
            }
            val configIntent = Intent(context, CountdownConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val pending = android.app.PendingIntent.getActivity(
                context, appWidgetId, configIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateOne(context, NothingCountdownWidget::class.java, appWidgetId, views)
        }
    }
}
