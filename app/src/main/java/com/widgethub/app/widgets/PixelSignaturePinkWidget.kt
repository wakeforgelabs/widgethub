package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Pixel Signature · Crimson Pink — 2×2. Huge bold stacked HH over MM in
 * soft pink, drawn on a transparent bitmap (Jeetu's reference:
 * "02 Crimson Pink"). Fully transparent, digits only.
 * Updates every minute via the tick.
 */
class PixelSignaturePinkWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "pixel_sig_pink", WidgetUtils.drawPixelSignature(
                context, 512, 0xFFF2A9B8.toInt(), null,
                WidgetHubPrefs.widgetStyle(context, "pixel_sig_pink"),
                WidgetHubPrefs.is24Hour(context, "pixel_sig_pink"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelSignaturePinkWidget::class.java, views)
        }
    }
}
