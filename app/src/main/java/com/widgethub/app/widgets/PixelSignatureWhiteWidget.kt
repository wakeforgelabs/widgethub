package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Pixel Signature · Midnight White — 2×2. Huge bold stacked HH over MM in
 * white, drawn on a transparent bitmap (Jeetu's reference:
 * "03 Midnight White"). Fully transparent, digits only.
 * Updates every minute via the tick.
 */
class PixelSignatureWhiteWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "pixel_sig_white", WidgetUtils.drawPixelSignature(
                context, 512, 0xFFFFFFFF.toInt(), null,
                WidgetHubPrefs.widgetStyle(context, "pixel_sig_white"),
                WidgetHubPrefs.is24Hour(context, "pixel_sig_white"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelSignatureWhiteWidget::class.java, views)
        }
    }
}
