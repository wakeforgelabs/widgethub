package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.text.format.DateFormat
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 2. Digital Clock — 2×1. HH:mm (or h:mm a) + day and date underneath. */
class DigitalClockWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val now = Date()
            val is24Hour = DateFormat.is24HourFormat(context)
            val timePattern = if (is24Hour) "HH:mm" else "h:mm a"
            val time = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
            val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)

            val views = RemoteViews(context.packageName, R.layout.widget_digital_clock)
            views.setTextViewText(R.id.time_text, time)
            views.setTextViewText(R.id.date_text, date)
            views.setTextColor(R.id.time_text, WidgetUtils.inkColor())
            views.setTextColor(R.id.date_text, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.time_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 34f),
            )
            views.setTextViewTextSize(
                R.id.date_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalClockWidget::class.java, views)
        }
    }
}
