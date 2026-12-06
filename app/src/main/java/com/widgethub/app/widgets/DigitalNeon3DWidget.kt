package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Neon 3D Digital — 2x2. Hot-pink neon digits: a blurred glow halo,
 * darker magenta extrusion layers, and a bright almost-white core.
 * The live Style setting changes the depth: 3D is fully extruded with
 * glow, Simple keeps the glow but stays flat, Minimal is flat neon with
 * no glow. Updates every minute via the tick.
 */
class DigitalNeon3DWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_neon_3d", WidgetUtils.drawNeon3DDigital(
                512, WidgetHubPrefs.widgetStyle(context, "digital_neon_3d"),
                WidgetHubPrefs.is24Hour(context, "digital_neon_3d"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalNeon3DWidget::class.java, views)
        }
    }
}
