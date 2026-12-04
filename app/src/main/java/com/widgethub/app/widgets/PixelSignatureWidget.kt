package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import java.util.Calendar

/**
 * 13. Pixel Signature — 2×2. Huge bold stacked HH over MM in the accent
 * colour, fully transparent (Jeetu's reference images 6 & 7 — "Pixel's
 * Signature Clock. Now Yours."). Updates every minute via the tick.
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
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val now = Calendar.getInstance()
            val hour = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
            val minute = "%02d".format(now.get(Calendar.MINUTE))
            val accent = WidgetHubPrefs.accent(context)

            val views = RemoteViews(context.packageName, R.layout.widget_pixel_signature)
            views.setTextViewText(R.id.hour_text, hour)
            views.setTextViewText(R.id.minute_text, minute)
            views.setTextColor(R.id.hour_text, accent)
            views.setTextColor(R.id.minute_text, accent)
            views.setTextViewTextSize(
                R.id.hour_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 68f),
            )
            views.setTextViewTextSize(
                R.id.minute_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 68f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, PixelSignatureWidget::class.java, views)
        }
    }
}
