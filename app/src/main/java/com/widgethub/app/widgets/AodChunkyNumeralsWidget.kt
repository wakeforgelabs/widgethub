package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 12. Chunky Numerals Analog — 2×2. Always On Display style: pure
 * transparent face, big chunky rounded digits "12, 3, 6, 9" in light grey with
 * a soft offset shadow, thick white hour/minute hands, thin cream second
 * hand, "Sat, 5 Dec" top left. Updates every minute via the shared tick.
 */
class AodChunkyNumeralsWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_aod_square)
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_chunky_numerals", WidgetUtils.drawAodChunkyNumerals(context, 512))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodChunkyNumeralsWidget::class.java, views)
        }
    }
}
