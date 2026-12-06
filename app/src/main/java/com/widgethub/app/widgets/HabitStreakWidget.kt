package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Habit Streak — 2×2 (Health). One habit, one tap a day. The streak
 *  counts REAL consecutive days from SharedPrefs: tap today after tapping
 *  yesterday → streak + 1; miss a day → it restarts at 1 honestly.
 *  The habit name is set in the config activity (default "Workout").
 *  No permission needed. */
class HabitStreakWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DONE) {
            val prefs = WidgetHubPrefs.prefs(context)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val lastDone = prefs.getString(WidgetHubPrefs.KEY_HABIT_LAST_DONE, "") ?: ""
            if (lastDone != today) {
                val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(
                    Date(System.currentTimeMillis() - 24L * 60L * 60L * 1000L),
                )
                val streak = if (lastDone == yesterday) {
                    prefs.getInt(WidgetHubPrefs.KEY_HABIT_STREAK, 0) + 1
                } else {
                    1
                }
                prefs.edit {
                    putString(WidgetHubPrefs.KEY_HABIT_LAST_DONE, today)
                    putInt(WidgetHubPrefs.KEY_HABIT_STREAK, streak)
                }
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_DONE = "com.widgethub.app.health.HABIT_DONE"
        const val REQUEST_DONE = 602

        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val views = RemoteViews(context.packageName, R.layout.widget_habit_streak)

            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val lastDone = prefs.getString(WidgetHubPrefs.KEY_HABIT_LAST_DONE, "") ?: ""
            val habitName = prefs.getString(WidgetHubPrefs.KEY_HABIT_NAME, "Workout")
                ?.ifBlank { "Workout" } ?: "Workout"
            val streak = prefs.getInt(WidgetHubPrefs.KEY_HABIT_STREAK, 0)
            // A streak only survives in the sense that the next tap restarts
            // it at 1 — but the DISPLAYED number must not keep showing the
            // old streak days after the chain broke. If the last tap was
            // neither today nor yesterday, the streak is already broken,
            // so the widget shows 0 honestly.
            val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(Date(System.currentTimeMillis() - 24L * 60L * 60L * 1000L))
            val shownStreak = if (lastDone == today || lastDone == yesterday) streak else 0
            val doneToday = lastDone == today

            views.setTextViewText(R.id.habit_name, habitName)
            views.setTextViewText(R.id.habit_streak_count, shownStreak.toString())
            views.setTextViewText(
                R.id.habit_hint,
                if (doneToday) "Done today ✓" else "day streak — tap when done",
            )
            views.setTextColor(R.id.habit_name, WidgetUtils.inkColor())
            views.setTextColor(R.id.habit_streak_count, WidgetUtils.inkColor())
            views.setTextColor(R.id.habit_hint, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.habit_name, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 16f),
            )
            views.setTextViewTextSize(
                R.id.habit_streak_count, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 40f),
            )
            views.setTextViewTextSize(
                R.id.habit_hint, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_DONE, REQUEST_DONE, HabitStreakWidget::class.java,
                ),
            )
            WidgetUtils.updateAll(context, HabitStreakWidget::class.java, views)
        }
    }
}
