package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 15. Analog White (Pixel style) — 2×2. Solid white face, accent-coloured
 * 12/3/6/9, black hands, accent second hand (Jeetu's reference image 2 —
 * the white round clocks in the 4 colourways). Follows the accent colour.
 */
class AnalogWhiteWidget : AppWidgetProvider() {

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
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_analog_white)
            val bitmap = WidgetUtils.styleClockBitmap(context, "analog_white", WidgetUtils.drawAnalogWhite(context, 512, accent, WidgetHubPrefs.widgetStyle(context, "analog_white")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogWhiteWidget::class.java, views)
        }
    }
}
