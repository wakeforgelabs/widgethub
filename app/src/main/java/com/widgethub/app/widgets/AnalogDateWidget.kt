package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 20. Analog + Date — 2×2. The thin line-clock face with the day and date
 * underneath it. Same face drawing as the Line Clock, plus a date line.
 */
class AnalogDateWidget : AppWidgetProvider() {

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
            val accent = WidgetHubPrefs.accent(context)
            val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
                .format(Date())
            val views = RemoteViews(context.packageName, R.layout.widget_analog_date)
            val bitmap = WidgetUtils.styleClockBitmap(context, "analog_date", WidgetUtils.drawLineClock(context, 512, accent, WidgetHubPrefs.widgetStyle(context, "analog_date")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setTextViewText(R.id.date_text, date)
            views.setTextColor(R.id.date_text, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.date_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogDateWidget::class.java, views)
        }
    }
}
