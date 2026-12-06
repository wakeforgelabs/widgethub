package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Nothing Red 1. Dot Matrix Clock — 4×2. Big white dot-matrix HH:MM
 * with the date underneath and a red dot divider, on a black card —
 * like the "2:30 / Thu, 31 Jan" reference. Updates every minute.
 */
class NothingRedDotClockWidget : AppWidgetProvider() {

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
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_red_dot_clock)
            val bitmap = NothingRedDraw.drawRedDotClock(1024, 512, WidgetHubPrefs.is24Hour(context, "nothing_red_dot_clock"))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, NothingRedDotClockWidget::class.java, views)
        }
    }
}
