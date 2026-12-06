package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 16. Analog Dark — 2×2. Dark green-black round face, light numbers and
 * hands, mint second hand (Jeetu's reference image 3 — the big dark clock
 * on the mountain wallpaper). No background block; the face itself is dark.
 */
class AnalogDarkWidget : AppWidgetProvider() {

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
            val bitmap = WidgetUtils.styleClockBitmap(context, "analog_dark", WidgetUtils.drawAnalogDark(context, 512, WidgetHubPrefs.widgetStyle(context, "analog_dark")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogDarkWidget::class.java, views)
        }
    }
}
