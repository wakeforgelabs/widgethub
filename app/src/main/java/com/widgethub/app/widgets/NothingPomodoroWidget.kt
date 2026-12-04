package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Nothing 5. Pomodoro — 2×2. Black pill with PO / MO / DO / RO stacked in
 * dot letters. Tap once to start a 25-minute session — the face then shows
 * the time left in red dot digits; tap again to stop. The per-minute tick
 * refreshes it, so the countdown moves once a minute (seconds update on
 * each refresh, not live every second — RemoteViews cannot tick seconds).
 */
class NothingPomodoroWidget : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val prefs = WidgetHubPrefs.prefs(context)
            val end = prefs.getLong(WidgetHubPrefs.KEY_POMODORO_END, 0L)
            if (end > System.currentTimeMillis()) {
                prefs.edit { putLong(WidgetHubPrefs.KEY_POMODORO_END, 0L) }
            } else {
                prefs.edit {
                    putLong(WidgetHubPrefs.KEY_POMODORO_END,
                        System.currentTimeMillis() + 25L * 60L * 1000L)
                }
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "com.widgethub.app.nothing.POMODORO_TOGGLE"

        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val end = prefs.getLong(WidgetHubPrefs.KEY_POMODORO_END, 0L)
            val now = System.currentTimeMillis()
            val running = end > now
            if (!running && end != 0L) {
                prefs.edit { putLong(WidgetHubPrefs.KEY_POMODORO_END, 0L) }
            }
            val remaining = if (running) end - now else 0L
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_pomodoro)
            val bitmap = WidgetUtils.drawNothingPomodoro(context, 512, running, remaining)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_TOGGLE, 301, NothingPomodoroWidget::class.java,
                ),
            )
            WidgetUtils.updateAll(context, NothingPomodoroWidget::class.java, views)
        }
    }
}
