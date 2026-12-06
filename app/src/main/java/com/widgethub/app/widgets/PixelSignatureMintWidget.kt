package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Pixel Signature · Forest Mint — 2×2. Huge bold stacked HH over MM in
 * mint green, drawn on a transparent bitmap (Jeetu's reference:
 * "04 Forest Mint"). Fully transparent, digits only.
 * Updates every minute via the tick.
 */
class PixelSignatureMintWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "pixel_sig_mint", WidgetUtils.drawPixelSignature(
                context, 512, 0xFF7FE0AE.toInt(), null,
                WidgetHubPrefs.widgetStyle(context, "pixel_sig_mint"),
                WidgetHubPrefs.is24Hour(context, "pixel_sig_mint"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelSignatureMintWidget::class.java, views)
        }
    }
}
