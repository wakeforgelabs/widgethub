package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 2. Analog Clock — 2×2. Always On Display style: transparent face,
 * thin white ring, thin white 12/3/6/9 + tick marks, white hour/minute
 * hands, RED second hand (like the reference analog). Updates every
 * minute via the shared tick.
 */
class AodAnalogClockWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_analog_clock", WidgetUtils.drawAodAnalog(512))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodAnalogClockWidget::class.java, views)
        }
    }
}
