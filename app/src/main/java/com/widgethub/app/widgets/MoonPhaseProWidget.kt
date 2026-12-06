package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Moon Phase Pro — 4×2, transparent. Bigger and fuller than the 2×2
 * Moon Phase widget: a large moon disc on the left (same lunar-cycle
 * math as drawMoon, computed from the date, no network) and phase name +
 * illumination % + moon age in days on the right. Updates every minute
 * via the shared tick, like MoonPhaseWidget.
 */
class MoonPhaseProWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_digital_wide)
            val bitmap = WidgetUtils.drawMoonPhasePro(context, 1024, 512)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, MoonPhaseProWidget::class.java, views)
        }
    }
}
