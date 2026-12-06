package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 14. Pixel Outline — 2×2. Same huge stacked HH over MM as the Signature
 * clock, but drawn as outlines only in the accent colour — "or go Bolder!"
 * (Jeetu's reference image 8). TextViews cannot stroke text, so the digits
 * are drawn on a transparent bitmap in WidgetUtils.
 */
class PixelOutlineWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_pixel_outline)
            val bitmap = WidgetUtils.styleClockBitmap(context, "pixel_outline", WidgetUtils.drawPixelOutlineDigital(context, 512, accent, WidgetHubPrefs.widgetStyle(context, "pixel_outline"), WidgetHubPrefs.is24Hour(context, "pixel_outline")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelOutlineWidget::class.java, views)
        }
    }
}
