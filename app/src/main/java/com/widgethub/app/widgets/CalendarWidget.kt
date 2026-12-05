package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** 7. Calendar Mini — 3×2. This month as a 6×7 grid, today in accent colour.
 *  The grid is 42 fixed TextViews (day_0 … day_41) — no collection adapter,
 *  so it works on every launcher. */
class CalendarWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_calendar)

            val today = Calendar.getInstance()
            val month = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
                .format(month.time)
            views.setTextViewText(R.id.month_text, monthTitle)
            views.setTextColor(R.id.month_text, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.month_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 16f),
            )

            val firstDayOfWeek = today.firstDayOfWeek
            val offset = (month.get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7
            val daysInMonth = month.getActualMaximum(Calendar.DAY_OF_MONTH)
            val isThisMonth = today.get(Calendar.YEAR) == month.get(Calendar.YEAR) &&
                today.get(Calendar.MONTH) == month.get(Calendar.MONTH)
            val todayDay = today.get(Calendar.DAY_OF_MONTH)

            val resources = context.resources
            val packageName = context.packageName
            for (cell in 0 until 42) {
                val viewId = resources.getIdentifier("day_$cell", "id", packageName)
                if (viewId == 0) continue
                val dayNumber = cell - offset + 1
                if (dayNumber in 1..daysInMonth) {
                    views.setTextViewText(viewId, dayNumber.toString())
                    if (isThisMonth && dayNumber == todayDay) {
                        // Today: white bold number on a raised orange pill.
                        views.setTextColor(viewId, android.graphics.Color.WHITE)
                        views.setInt(
                            viewId, "setBackgroundResource",
                            R.drawable.today_pill_3d,
                        )
                    } else {
                        views.setTextColor(viewId, WidgetUtils.inkColor())
                    }
                    views.setTextViewTextSize(
                        viewId, TypedValue.COMPLEX_UNIT_SP,
                        WidgetUtils.scaledSp(context, 12f),
                    )
                } else {
                    views.setTextViewText(viewId, "")
                }
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, CalendarWidget::class.java, views)
        }
    }
}
