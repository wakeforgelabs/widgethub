package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 1. Line Clock — 2×2. Thin circle + ticks + hands drawn on a transparent
 * bitmap (RemoteViews cannot rotate views). Updates every minute via the
 * AlarmManager tick in ClockTickReceiver.
 */
class LineClockWidget : AppWidgetProvider() {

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

    // NOTE: intentionally no onDisabled stop — the per-minute tick is shared
    // by every clock widget, so removing the last Line Clock must not cancel
    // it for the others (that froze all clocks until a widget was re-added).

    companion object {
        fun refresh(context: Context) {
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_line_clock)
            val bitmap = WidgetUtils.styleClockBitmap(context, "line_clock", WidgetUtils.drawLineClock(context, 512, accent, WidgetHubPrefs.widgetStyle(context, "line_clock")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, LineClockWidget::class.java, views)
        }
    }
}
