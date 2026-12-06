package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 13. Pixel Signature — 2×2. Huge bold stacked HH over MM in the accent
 * colour, drawn on a transparent bitmap (Jeetu's reference images 6 & 7 —
 * "Pixel's Signature Clock. Now Yours."). v1.3: drawn with REAL 3D
 * extrusion (drawPixelSignature) and the live Style setting — the old
 * TextView version could never show depth, which is why 3D never showed.
 * Updates every minute via the tick.
 */
class PixelSignatureWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_pixel_sig)
            val bitmap = WidgetUtils.styleClockBitmap(context, "pixel_signature", WidgetUtils.drawPixelSignature(
                context, 512, accent, null,
                WidgetHubPrefs.widgetStyle(context, "pixel_signature"),
                WidgetHubPrefs.is24Hour(context, "pixel_signature"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelSignatureWidget::class.java, views)
        }
    }
}
