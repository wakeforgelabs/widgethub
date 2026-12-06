package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Retro Pixel clock — 2×2. Stacked HH over MM drawn as chunky square
 * pixels (5x7 grid, amber phosphor) on a transparent bitmap — the retro
 * 8-bit style from the Pixel Widgets pack (research 2026-12-05).
 * Updates every minute via the tick.
 */
class RetroPixelClockWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "retro_pixel", WidgetUtils.drawRetroPixelClock(
                512, 0xFFFFB000.toInt(),
                WidgetHubPrefs.widgetStyle(context, "retro_pixel"),
                WidgetHubPrefs.is24Hour(context, "retro_pixel"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, RetroPixelClockWidget::class.java, views)
        }
    }
}
