package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Metal 3D Digital — 2x2. Brushed-metal digits: a silver vertical
 * gradient, white top bevel, dark bottom edge, dark-steel extrusion
 * behind. The live Style setting changes the depth: 3D is fully
 * bevelled and extruded, Simple is a flat metal gradient, Minimal is
 * thin grey digits. Updates every minute via the tick.
 */
class DigitalMetal3DWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_pixel_sig)
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_metal_3d", WidgetUtils.drawMetal3DDigital(
                512, WidgetHubPrefs.widgetStyle(context, "digital_metal_3d"),
                WidgetHubPrefs.is24Hour(context, "digital_metal_3d"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalMetal3DWidget::class.java, views)
        }
    }
}
