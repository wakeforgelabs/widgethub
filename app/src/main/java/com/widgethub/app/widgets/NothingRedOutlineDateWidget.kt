package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Nothing Red 2. Outline Date Clock — 4×2. Date in thin white outline
 * type ("SAT 5TH") with the time in solid red ("10:09 AM"), on a black
 * card — like the "THU 31ST 02:30 AM" reference. Updates every minute.
 */
class NothingRedOutlineDateWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_red_outline_date)
            val bitmap = NothingRedDraw.drawRedOutlineDate(1024, 512, WidgetHubPrefs.is24Hour(context, "nothing_red_outline_date"))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, NothingRedOutlineDateWidget::class.java, views)
        }
    }
}
