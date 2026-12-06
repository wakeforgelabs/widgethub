package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 11. Serif Stacked — 2×2. Always On Display style: transparent face,
 * small "Sat, 5 Dec" top left, large elegant serif digits stacked and
 * centre-aligned — "10" light blue-grey, "08" light beige/pink. System
 * serif, no custom font. Updates every minute via the shared tick.
 */
class AodSerifStackedWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_aod_square)
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_serif_stacked", WidgetUtils.drawAodSerifStacked(512, WidgetHubPrefs.is24Hour(context, "aod_serif_stacked")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodSerifStackedWidget::class.java, views)
        }
    }
}
