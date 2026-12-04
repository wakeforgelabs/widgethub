package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 19. Digital + Date — 2×1. Big white time with the day and date below,
 * fully transparent (Jeetu's reference image 9 — "11:43 Monday, May 25").
 * The reference had a sky photo behind it; this widget has NO background
 * image at all, just the white text on the wallpaper. White reads best on
 * darker wallpapers.
 */
class DigitalDateWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val now = Date()
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
            val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)

            val views = RemoteViews(context.packageName, R.layout.widget_digital_date)
            views.setTextViewText(R.id.time_text, time)
            views.setTextViewText(R.id.date_text, date)
            views.setTextColor(R.id.time_text, Color.WHITE)
            views.setTextColor(R.id.date_text, Color.WHITE)
            views.setTextViewTextSize(
                R.id.time_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 40f),
            )
            views.setTextViewTextSize(
                R.id.date_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalDateWidget::class.java, views)
        }
    }
}
