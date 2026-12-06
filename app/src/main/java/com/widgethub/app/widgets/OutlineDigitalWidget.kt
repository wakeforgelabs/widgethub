package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 23. Outline Digital — 2×2. Always On Display style: transparent
 * face, Baloo 2 ExtraBold stroke-only outline glyphs — huge "10:08"
 * with a solid-dot colon in grey, centred solid "Sat, 5 Dec" line
 * below. Updates every minute via the shared tick.
 */
class OutlineDigitalWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_outline_digital", WidgetUtils.drawOutlineDigital(context, 512, WidgetHubPrefs.is24Hour(context, "aod_outline_digital")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, OutlineDigitalWidget::class.java, views)
        }
    }
}
