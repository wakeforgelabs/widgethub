package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.CountdownConfigActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** 6. Countdown — 2×1. Days left to a date the user picks in the config
 *  activity that opens when the widget is added. */
class CountdownWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val prefs = WidgetHubPrefs.prefs(context)
        prefs.edit {
            for (id in appWidgetIds) {
                remove(WidgetHubPrefs.countdownTargetKey(id))
                remove(WidgetHubPrefs.countdownLabelKey(id))
            }
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                android.content.ComponentName(context, CountdownWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val target = prefs.getLong(WidgetHubPrefs.countdownTargetKey(appWidgetId), 0L)
            val label = prefs.getString(WidgetHubPrefs.countdownLabelKey(appWidgetId), "")
                ?: ""
            val views = RemoteViews(context.packageName, R.layout.widget_countdown)

            if (target == 0L) {
                // Not configured yet — tap opens the config activity.
                views.setTextViewText(R.id.countdown_label, "Tap to set a date")
                views.setTextViewText(R.id.countdown_days, "—")
                views.setViewVisibility(R.id.countdown_unit, View.GONE)
            } else {
                val today = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                val days = TimeUnit.MILLISECONDS.toDays(target - today)
                views.setTextViewText(
                    R.id.countdown_label,
                    label.ifBlank { "Countdown" },
                )
                when {
                    days > 0 -> {
                        views.setTextViewText(R.id.countdown_days, days.toString())
                        views.setTextViewText(R.id.countdown_unit, if (days == 1L) "day left" else "days left")
                        views.setViewVisibility(R.id.countdown_unit, View.VISIBLE)
                    }
                    days == 0L -> {
                        views.setTextViewText(R.id.countdown_days, "Today!")
                        views.setViewVisibility(R.id.countdown_unit, View.GONE)
                    }
                    else -> {
                        views.setTextViewText(R.id.countdown_days, "Done")
                        views.setTextViewText(R.id.countdown_unit, "${-days}d ago")
                        views.setViewVisibility(R.id.countdown_unit, View.VISIBLE)
                    }
                }
            }
            views.setTextColor(R.id.countdown_label, WidgetUtils.inkSecondary())
            views.setTextColor(R.id.countdown_days, WidgetUtils.inkColor())
            views.setTextColor(R.id.countdown_unit, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.countdown_days, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 30f),
            )
            views.setTextViewTextSize(
                R.id.countdown_label, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            // Tap always opens the config screen so the date can be changed.
            val configIntent = Intent(context, CountdownConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            val pending = android.app.PendingIntent.getActivity(
                context, appWidgetId, configIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateOne(context, CountdownWidget::class.java, appWidgetId, views)
        }
    }
}
