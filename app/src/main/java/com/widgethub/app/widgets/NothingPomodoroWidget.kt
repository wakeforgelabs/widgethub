package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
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
 * The face bitmap is drawn per instance at the widget's real size
 * (nothingWidgetSizePx) so it always fills the widget exactly.
 */
class NothingPomodoroWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val prefs = WidgetHubPrefs.prefs(context)
            val end = prefs.getLong(WidgetHubPrefs.KEY_POMODORO_END, 0L)
            if (end > System.currentTimeMillis()) {
                prefs.edit { putLong(WidgetHubPrefs.KEY_POMODORO_END, 0L) }
            } else {
                val mins = WidgetHubPrefs.pomodoroMinutes(context).toLong()
                prefs.edit {
                    putLong(WidgetHubPrefs.KEY_POMODORO_END,
                        System.currentTimeMillis() + mins * 60L * 1000L)
                }
                WidgetUpdateScheduler.startClockTicks(context)
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "com.widgethub.app.nothing.POMODORO_TOGGLE"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingPomodoroWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val end = prefs.getLong(WidgetHubPrefs.KEY_POMODORO_END, 0L)
            val now = System.currentTimeMillis()
            val running = end > now
            if (!running && end != 0L) {
                prefs.edit { putLong(WidgetHubPrefs.KEY_POMODORO_END, 0L) }
            }
            val remaining = if (running) end - now else 0L
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 250, 250)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_pomodoro)
            val bitmap = WidgetUtils.drawNothingPomodoro(context, minOf(wPx, hPx), running, remaining)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_TOGGLE, 301, NothingPomodoroWidget::class.java,
                ),
            )
            WidgetUtils.updateOne(context, NothingPomodoroWidget::class.java, appWidgetId, views)
        }
    }
}
