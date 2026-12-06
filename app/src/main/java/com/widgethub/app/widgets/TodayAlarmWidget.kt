package com.widgethub.app.widgets

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * WidgetHub's own 1. Today + Next Alarm — 2×1. Today's date and the next
 * alarm the system knows about (AlarmManager.getNextAlarmClock — the real
 * alarm, whatever app set it). Tap opens the Clock app to set one.
 */
class TodayAlarmWidget : AppWidgetProvider() {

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
            val now = Date()
            val dateText = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
            val alarmManager =
                context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val next = alarmManager.nextAlarmClock
            val alarmText = if (next != null) {
                val time = SimpleDateFormat("h:mm a", Locale.getDefault())
                    .format(Date(next.triggerTime))
                "Next alarm: $time"
            } else {
                "No alarm set — tap to set one"
            }
            val views = RemoteViews(context.packageName, R.layout.widget_today_alarm)
            views.setTextViewText(R.id.alarm_date, dateText)
            views.setTextViewText(R.id.alarm_next, alarmText)
            views.setTextColor(R.id.alarm_date, WidgetUtils.inkColor())
            views.setTextColor(R.id.alarm_next, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.alarm_date, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 16f),
            )
            views.setTextViewTextSize(
                R.id.alarm_next, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            // v2.0: via the shared helper — same resolve check + fallback
            // as the clock widgets (see the manifest queries block).
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, TodayAlarmWidget::class.java, views)
        }
    }
}
