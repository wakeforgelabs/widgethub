package com.widgethub.app.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.SystemClock
import android.provider.Settings
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Tools 8. Timer — 2×2. Set minutes with −1m / +1m, start / pause / reset.
 * The countdown is a Chronometer in countdown mode; when it hits zero an
 * exact AlarmManager alarm fires and the phone's default alarm sound
 * plays once. Needs SCHEDULE_EXACT_ALARM (already declared).
 */
class TimerWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_MINUS, ACTION_PLUS, ACTION_TOGGLE, ACTION_RESET -> {
                handleAction(context, intent.action!!)
                refresh(context)
                return
            }
            ACTION_DONE -> {
                // Time's up: ring once, reset to the set minutes.
                WidgetHubPrefs.prefs(context).edit {
                    putBoolean(WidgetHubPrefs.KEY_TIMER_RUNNING, false)
                    putLong(WidgetHubPrefs.KEY_TIMER_REMAIN, 0L)
                }
                try {
                    ringtone?.stop()
                    ringtone = RingtoneManager.getRingtone(
                        context, Settings.System.DEFAULT_ALARM_ALERT_URI,
                    )
                    ringtone?.play()
                } catch (_: Exception) {
                    // No alarm sound available — the widget still shows Done.
                }
                refresh(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_MINUS = "com.widgethub.app.tools.TIMER_MINUS"
        const val ACTION_PLUS = "com.widgethub.app.tools.TIMER_PLUS"
        const val ACTION_TOGGLE = "com.widgethub.app.tools.TIMER_TOGGLE"
        const val ACTION_RESET = "com.widgethub.app.tools.TIMER_RESET"
        const val ACTION_DONE = "com.widgethub.app.tools.TIMER_DONE"

        /** Kept in a static field so the ringtone is not GC'd mid-play. */
        private var ringtone: Ringtone? = null

        private fun donePendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, TimerWidget::class.java).apply {
                action = ACTION_DONE
            }
            return PendingIntent.getBroadcast(
                context, 444, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun scheduleDone(context: Context, endElapsedMs: Long) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            try {
                alarm.setExactAndAllowWhileIdle(
                    AlarmManager.ELAPSED_REALTIME_WAKEUP,
                    endElapsedMs,
                    donePendingIntent(context),
                )
            } catch (_: SecurityException) {
                // Exact alarms not allowed — the Chronometer still counts down
                // visually; the sound just won't fire.
            }
        }

        private fun cancelDone(context: Context) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.cancel(donePendingIntent(context))
        }

        private fun handleAction(context: Context, action: String) {
            val p = WidgetHubPrefs.prefs(context)
            val running = p.getBoolean(WidgetHubPrefs.KEY_TIMER_RUNNING, false)
            var minutes = p.getInt(WidgetHubPrefs.KEY_TIMER_MINUTES, 5)
            var end = p.getLong(WidgetHubPrefs.KEY_TIMER_END, 0L)
            var remain = p.getLong(WidgetHubPrefs.KEY_TIMER_REMAIN, 0L)
            val now = SystemClock.elapsedRealtime()
            when (action) {
                ACTION_MINUS -> {
                    if (running) {
                        end -= 60_000L
                        if (end <= now) { end = now + 1_000L }
                        scheduleDone(context, end)
                    } else {
                        minutes = (minutes - 1).coerceAtLeast(1)
                    }
                }
                ACTION_PLUS -> {
                    if (running) {
                        end += 60_000L
                        scheduleDone(context, end)
                    } else {
                        minutes = (minutes + 1).coerceAtMost(120)
                    }
                }
                ACTION_TOGGLE -> {
                    if (running) {
                        remain = (end - now).coerceAtLeast(0L)
                        cancelDone(context)
                        p.edit {
                            putBoolean(WidgetHubPrefs.KEY_TIMER_RUNNING, false)
                            putLong(WidgetHubPrefs.KEY_TIMER_REMAIN, remain)
                        }
                        return
                    } else {
                        val duration = if (remain > 0) remain else minutes * 60_000L
                        end = now + duration
                        remain = 0L
                        scheduleDone(context, end)
                        p.edit {
                            putBoolean(WidgetHubPrefs.KEY_TIMER_RUNNING, true)
                            putLong(WidgetHubPrefs.KEY_TIMER_END, end)
                            putLong(WidgetHubPrefs.KEY_TIMER_REMAIN, 0L)
                        }
                        return
                    }
                }
                ACTION_RESET -> {
                    cancelDone(context)
                    ringtone?.stop()
                    p.edit {
                        putBoolean(WidgetHubPrefs.KEY_TIMER_RUNNING, false)
                        putLong(WidgetHubPrefs.KEY_TIMER_REMAIN, 0L)
                    }
                    return
                }
            }
            p.edit {
                putInt(WidgetHubPrefs.KEY_TIMER_MINUTES, minutes)
                putLong(WidgetHubPrefs.KEY_TIMER_END, end)
                putLong(WidgetHubPrefs.KEY_TIMER_REMAIN, remain)
            }
        }

        fun refresh(context: Context) {
            val p = WidgetHubPrefs.prefs(context)
            val running = p.getBoolean(WidgetHubPrefs.KEY_TIMER_RUNNING, false)
            val minutes = p.getInt(WidgetHubPrefs.KEY_TIMER_MINUTES, 5)
            val end = p.getLong(WidgetHubPrefs.KEY_TIMER_END, 0L)
            val remain = p.getLong(WidgetHubPrefs.KEY_TIMER_REMAIN, 0L)
            val now = SystemClock.elapsedRealtime()
            // Chronometer base is the moment the countdown reaches zero.
            val base = when {
                running -> end
                remain > 0 -> now + remain
                else -> now + minutes * 60_000L
            }
            val views = RemoteViews(context.packageName, R.layout.widget_timer)
            views.setChronometerCountDown(R.id.timer_chrono, true)
            views.setChronometer(R.id.timer_chrono, base, "%s", running)
            views.setTextViewText(
                R.id.btn_timer_toggle, if (running) "Pause" else "Start",
            )
            val cls = TimerWidget::class.java
            views.setOnClickPendingIntent(
                R.id.btn_timer_minus,
                WidgetUtils.broadcastPendingIntent(context, ACTION_MINUS, 445, cls),
            )
            views.setOnClickPendingIntent(
                R.id.btn_timer_plus,
                WidgetUtils.broadcastPendingIntent(context, ACTION_PLUS, 446, cls),
            )
            views.setOnClickPendingIntent(
                R.id.btn_timer_toggle,
                WidgetUtils.broadcastPendingIntent(context, ACTION_TOGGLE, 447, cls),
            )
            views.setOnClickPendingIntent(
                R.id.btn_timer_reset,
                WidgetUtils.broadcastPendingIntent(context, ACTION_RESET, 448, cls),
            )
            WidgetUtils.updateAll(context, TimerWidget::class.java, views)
        }
    }
}
