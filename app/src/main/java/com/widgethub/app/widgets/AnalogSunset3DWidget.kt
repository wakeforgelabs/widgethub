package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Sunset 3D Analog — 2x2. Warm gradient face (amber over rose over dusk
 * violet), white tick marks and hands with 3D shadows, gold second hand.
 * The gradient is the design — no other analog has one. The live Style
 * setting changes the depth: 3D casts face + hand shadows, Simple is flat,
 * Minimal drops the second hand. Updates every minute via the tick.
 */
class AnalogSunset3DWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_analog_dark)
            val bitmap = WidgetUtils.styleClockBitmap(context, "analog_sunset_3d", WidgetUtils.drawAnalogSunset3D(context, 512, WidgetHubPrefs.widgetStyle(context, "analog_sunset_3d")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogSunset3DWidget::class.java, views)
        }
    }
}
