package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Gold 3D Digital — 2x2. Stacked HH over MM in gold: a pale-to-deep gold
 * gradient face with dark-gold extrusion and a soft shadow. Distinct from
 * Metal, which is silver. The live Style setting changes the depth: 3D is
 * fully extruded, Simple keeps the gradient flat, Minimal is thin dark gold.
 * Updates every minute via the tick.
 */
class DigitalGold3DWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_gold_3d", WidgetUtils.drawGold3DDigital(
                512, WidgetHubPrefs.widgetStyle(context, "digital_gold_3d"),
                WidgetHubPrefs.is24Hour(context, "digital_gold_3d"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalGold3DWidget::class.java, views)
        }
    }
}
