package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 17. Analog Scalloped Dark — 2×2. Dark face with a wavy scalloped rim,
 * lavender hands and a pink dot at 9 o'clock (Jeetu's reference image 4).
 */
class AnalogScallopedDarkWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_analog_scalloped_dark)
            val bitmap = WidgetUtils.styleClockBitmap(context, "analog_scalloped_dark", WidgetUtils.drawAnalogScallopedDark(context, 512, WidgetHubPrefs.widgetStyle(context, "analog_scalloped_dark")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogScallopedDarkWidget::class.java, views)
        }
    }
}
