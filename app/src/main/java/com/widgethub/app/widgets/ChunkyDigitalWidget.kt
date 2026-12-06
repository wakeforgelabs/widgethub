package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 20. Chunky Digital — 2×2. Always On Display style: transparent
 * face, Baloo 2 ExtraBold glyphs — huge chunky-grey "10:08" with a
 * solid-dot colon, centred "Sat, 5 Dec" line below. Updates every
 * minute via the shared tick.
 */
class ChunkyDigitalWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_chunky_digital", WidgetUtils.drawChunkyDigital(context, 512, WidgetHubPrefs.is24Hour(context, "aod_chunky_digital")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, ChunkyDigitalWidget::class.java, views)
        }
    }
}
