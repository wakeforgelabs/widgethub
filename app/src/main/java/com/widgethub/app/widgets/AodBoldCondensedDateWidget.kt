package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * AOD 9. Bold Condensed Date — 2×2. Always On Display style: transparent
 * face, very large condensed bold digits "10 08" (hour white, minute
 * grey-blue), "SATURDAY" below, "12/5" below that — all left-aligned,
 * stacked. Updates every minute via the shared tick.
 */
class AodBoldCondensedDateWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_bold_condensed_date", WidgetUtils.drawAodBoldCondensedDate(512, WidgetHubPrefs.is24Hour(context, "aod_bold_condensed_date")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AodBoldCondensedDateWidget::class.java, views)
        }
    }
}
