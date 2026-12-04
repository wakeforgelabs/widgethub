package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 3. Date & Day — 2×1. Big day name, full date below it. */
class DateDayWidget : AppWidgetProvider() {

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
            val day = SimpleDateFormat("EEEE", Locale.getDefault()).format(now)
            val date = SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(now)

            val views = RemoteViews(context.packageName, R.layout.widget_date_day)
            views.setTextViewText(R.id.day_text, day)
            views.setTextViewText(R.id.date_text, date)
            views.setTextColor(R.id.day_text, WidgetUtils.inkColor())
            views.setTextColor(R.id.date_text, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.day_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 30f),
            )
            views.setTextViewTextSize(
                R.id.date_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 14f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DateDayWidget::class.java, views)
        }
    }
}
