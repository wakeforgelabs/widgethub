package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 16. Iconic Green (Sage Stacked) — 2×2. Always On Display style:
 * transparent face, heavy Montserrat Black sage-green digits stacked —
 * "10" over "05" — drawn from the glyph sheets, not drawText. The dark
 * green in the reference is the wallpaper behind the widget. Updates
 * every minute via the shared tick.
 */
class SageStackedClockWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_sage_stacked", WidgetUtils.drawSageStackedClock(context, 512, WidgetHubPrefs.is24Hour(context, "aod_sage_stacked")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, SageStackedClockWidget::class.java, views)
        }
    }
}
