package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 3. Date Clock — 4×2. Always On Display style: transparent face, big
 * thin white OUTLINE digits "05:00" (stroke only, like the reference),
 * small date line underneath. Updates every minute via the shared tick.
 */
class AodDateClockWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_aod_wide)
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_date_clock", WidgetUtils.drawAodDate(1024, 512, WidgetHubPrefs.is24Hour(context, "aod_date_clock")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodDateClockWidget::class.java, views)
        }
    }
}
