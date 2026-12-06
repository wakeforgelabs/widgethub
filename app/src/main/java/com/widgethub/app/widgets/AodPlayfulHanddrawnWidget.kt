package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 10. Playful Hand-Drawn — 4×2. Always On Display style: transparent
 * face, big cream hand-drawn style digits "10:08" tilted -6°, "DECEMBER"
 * top right, the date "5" inside a light circle with a little swoosh,
 * "TODAY IS SATURDAY" in a tilted light pill bottom left. Updates every
 * minute via the shared tick.
 */
class AodPlayfulHanddrawnWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_playful_handdrawn", WidgetUtils.drawAodPlayfulHanddrawn(context, 1024, 512, WidgetHubPrefs.is24Hour(context, "aod_playful_handdrawn")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodPlayfulHanddrawnWidget::class.java, views)
        }
    }
}
