package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 1. Digital Clock — 4×2. Always On Display style (Jeetu's reference
 * image 1000193981_3_4rlu.jpg): transparent face, big thin white digits
 * "10:09" on one line, small date line underneath. The bitmap is fully
 * transparent (v1.5 — no black background), so the wallpaper shows
 * through. Updates every minute via the shared tick.
 */
class AodDigitalClockWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_aod_wide)
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_digital_clock", WidgetUtils.drawAodDigital(1024, 512, WidgetHubPrefs.is24Hour(context, "aod_digital_clock")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodDigitalClockWidget::class.java, views)
        }
    }
}
