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

/** 3. Date & Day — 2×1. Big day name, full date below it. v1.3: the live
 *  Style setting works here too — 3D shows a dark shadow layer behind
 *  the texts (raised look), Simple is flat, Minimal is smaller. */
class DateDayWidget : AppWidgetProvider() {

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
            val day = SimpleDateFormat("EEEE", Locale.getDefault()).format(now)
            val date = SimpleDateFormat("d MMMM yyyy", Locale.getDefault()).format(now)
            val style = WidgetHubPrefs.widgetStyle(context, "date_day")
            val is3d = style == WidgetHubPrefs.STYLE_3D
            val daySize = when (style) {
                WidgetHubPrefs.STYLE_MINIMAL -> 26f
                WidgetHubPrefs.STYLE_SIMPLE -> 30f
                else -> 34f
            }
            val dateSize = when (style) {
                WidgetHubPrefs.STYLE_MINIMAL -> 12f
                WidgetHubPrefs.STYLE_SIMPLE -> 14f
                else -> 15f
            }

            val views = RemoteViews(context.packageName, R.layout.widget_date_day)
            views.setTextViewText(R.id.day_text, day)
            views.setTextViewText(R.id.date_text, date)
            views.setTextColor(R.id.day_text, WidgetUtils.inkColor())
            views.setTextColor(R.id.date_text, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.day_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, daySize),
            )
            views.setTextViewTextSize(
                R.id.date_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, dateSize),
            )
            // 3D shadow layer: same texts, dark, offset — visible only in 3D.
            views.setTextViewText(R.id.day_shadow, day)
            views.setTextViewText(R.id.date_shadow, date)
            views.setTextViewTextSize(
                R.id.day_shadow, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, daySize),
            )
            views.setTextViewTextSize(
                R.id.date_shadow, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, dateSize),
            )
            val shadowVisibility = if (is3d) android.view.View.VISIBLE else android.view.View.GONE
            views.setViewVisibility(R.id.day_shadow, shadowVisibility)
            views.setViewVisibility(R.id.date_shadow, shadowVisibility)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DateDayWidget::class.java, views)
        }
    }
}
