package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Clay 3D Digital — 2x2. Soft pastel clay digits: puffy thick outline
 * in a lighter pastel, peach fill, darker-peach extrusion, big soft
 * shadow. The live Style setting changes the depth: 3D is fully puffy
 * and extruded, Simple is flat clay with a soft shadow, Minimal is thin
 * pastel digits. Updates every minute via the tick.
 */
class DigitalClay3DWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_clay_3d", WidgetUtils.drawClay3DDigital(
                512, WidgetHubPrefs.widgetStyle(context, "digital_clay_3d"),
                WidgetHubPrefs.is24Hour(context, "digital_clay_3d"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalClay3DWidget::class.java, views)
        }
    }
}
