package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Nothing 3. World Clock — 4×2. Kochi, New York and Dublin in one black
 * bar: day/night icon, dot-matrix time, city code and offset from this
 * phone's timezone, plus a day timeline with a dot at "now". The face
 * bitmap is drawn per instance at the widget's real size
 * (nothingWidgetSizePx) so it always fills the widget exactly.
 */
class NothingWorldClockWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingWorldClockWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 500, 250)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_world_clock)
            val bitmap = WidgetUtils.drawNothingWorldClock(context, wPx, hPx, WidgetHubPrefs.is24Hour(context, "nothing_world_clock"))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateOne(context, NothingWorldClockWidget::class.java, appWidgetId, views)
        }
    }
}
