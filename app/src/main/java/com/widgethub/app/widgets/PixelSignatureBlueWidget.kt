package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Pixel Signature · Crystal Blue — 2×2. Huge bold stacked HH over MM,
 * light-blue fill with a white outline, drawn on a transparent bitmap
 * (Jeetu's reference: "01 Crystal Blue"). Fully transparent, digits only.
 * Updates every minute via the tick.
 */
class PixelSignatureBlueWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "pixel_sig_blue", WidgetUtils.drawPixelSignature(
                context, 512, 0xFF8AB8F5.toInt(), 0xFFFFFFFF.toInt(),
                WidgetHubPrefs.widgetStyle(context, "pixel_sig_blue"),
                WidgetHubPrefs.is24Hour(context, "pixel_sig_blue"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelSignatureBlueWidget::class.java, views)
        }
    }
}
