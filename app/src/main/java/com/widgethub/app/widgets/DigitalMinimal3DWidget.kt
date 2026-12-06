package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Minimal 3D Digital — 2x2. Thin digits with one LONG soft shadow
 * stretching down-right — the whole look is the shadow. The live Style
 * setting changes the shadow: 3D has the longest shadow plus one
 * subtle extrusion step, Simple a medium shadow, Minimal a short faint
 * shadow. Updates every minute via the tick.
 */
class DigitalMinimal3DWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_minimal_3d", WidgetUtils.drawMinimal3DDigital(
                512, WidgetHubPrefs.widgetStyle(context, "digital_minimal_3d"),
                WidgetHubPrefs.is24Hour(context, "digital_minimal_3d"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalMinimal3DWidget::class.java, views)
        }
    }
}
