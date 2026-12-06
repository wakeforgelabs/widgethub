package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

class DigitalStripedRetroWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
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
            val raw = WidgetUtils.drawStripedRetroDigital(
                512,
                WidgetHubPrefs.widgetStyle(context, "digital_striped_retro"),
                WidgetHubPrefs.is24Hour(context, "digital_striped_retro"),
            )
            views.setImageViewBitmap(R.id.clock_face, WidgetUtils.styleClockBitmap(context, "digital_striped_retro", raw))
            views.setOnClickPendingIntent(R.id.widget_root, WidgetUtils.openAlarmAppPendingIntent(context))
            WidgetUtils.updateAll(context, DigitalStripedRetroWidget::class.java, views)
        }
    }
}
