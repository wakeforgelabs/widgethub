package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 14. Word Clock — 4×2. Always On Display style: transparent face, a
 * word grid ("IT IS TEN PAST TEN") — the words of the current time are
 * bright white, the rest dim grey. Minutes round to the nearest 5.
 * Updates every minute via the shared tick.
 */
class AodWordClockWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_word_clock", WidgetUtils.drawAodWordClock(1024, 512))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodWordClockWidget::class.java, views)
        }
    }
}
