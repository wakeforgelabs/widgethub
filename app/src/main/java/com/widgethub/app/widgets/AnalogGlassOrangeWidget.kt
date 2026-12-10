package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Analog Glass Orange — 2×2 (Jeetu's reference, 2026-12-10): pure
 * black round face, thin white tick marks, orange hour + minute
 * hands and a thin orange second hand. No numerals, no background
 * block — the wallpaper shows through around the face. Same tap
 * behaviour as Analog Dark: opens the alarm app.
 */
class AnalogGlassOrangeWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_analog_dark)
            val bitmap = WidgetUtils.styleClockBitmap(
                context,
                "analog_glass_orange",
                WidgetUtils.drawAnalogGlassOrange(
                    context, 512,
                    WidgetHubPrefs.widgetStyle(context, "analog_glass_orange"),
                ),
            )
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogGlassOrangeWidget::class.java, views)
        }
    }
}
