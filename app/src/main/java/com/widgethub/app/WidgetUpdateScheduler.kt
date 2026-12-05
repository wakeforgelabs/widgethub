package com.widgethub.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Owns the two background update mechanisms widgets need:
 *  - a per-minute AlarmManager tick for the clocks (updatePeriodMillis is
 *    capped at 30 min by the system, so it can never drive a clock);
 *  - a 30-minute WorkManager refresh for weather (network-gated).
 *
 * v1.6: a third mechanism — a 15-minute WorkManager safety net
 * (ClockRefreshWorker) that re-arms the per-minute tick and re-draws every
 * time-based widget. The tick is a single chained alarm: if the chain
 * breaks once (force-stop, app update, system-cancelled alarm, revoked
 * exact-alarm permission), nothing restarts it until the app opens. The
 * worker is the net that catches that break.
 */
object WidgetUpdateScheduler {

    const val ACTION_MINUTE_TICK = "com.widgethub.app.ACTION_MINUTE_TICK"
    private const val WEATHER_WORK_NAME = "weather_refresh"
    private const val CLOCK_WORK_NAME = "clock_refresh"
    private const val REQUEST_CODE_TICK = 1001
    private const val TAG = "WidgetUpdateScheduler"

    private fun tickPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClockTickReceiver::class.java).apply {
            action = ACTION_MINUTE_TICK
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE_TICK, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** (Re)start the per-minute clock tick. Safe to call on every boot / enable.
     *
     * v1.6: hardened — setExactAndAllowWhileIdle throws SecurityException
     * when the user revokes the exact-alarm permission, which used to kill
     * the whole chain (and the caller) with a crash. Now it falls back to
     * setAndAllowWhileIdle, and even the fallback is guarded: the tick must
     * never crash its caller, because the 15-minute WorkManager net is the
     * thing that retries it. */
    fun startClockTicks(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = tickPendingIntent(context)
        val nextMinute = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, 1)
        }.timeInMillis
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending)
                return
            }
        } catch (e: SecurityException) {
            // Exact-alarm permission was revoked after the check — fall
            // through to the inexact alarm instead of crashing the chain.
            Log.w(TAG, "exact alarm denied, falling back to inexact tick", e)
        }
        // Exact alarms are off by default on Android 14, and the old
        // setInexactRepeating fallback gets batched/deferred for hours
        // under battery optimisation / Doze — that is what froze the
        // clocks. A chained setAndAllowWhileIdle fires even in Doze and
        // the chain re-schedules the next minute on every tick.
        // Honest limit (v1.6): while the phone is idle, Android still
        // throttles this to about one delivery per ~9 minutes, so without
        // the exact-alarm permission the clock can lag on an idle phone —
        // the 15-minute WorkManager net is the floor, not the minute.
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending)
        } catch (e: SecurityException) {
            Log.w(TAG, "could not schedule clock tick at all", e)
        }
    }

    /** 15-minute safety net (v1.6): re-arms the per-minute tick and
     *  re-draws every time-based widget, so a broken alarm chain can freeze
     *  the clocks for at most ~15 minutes. Unique work with KEEP, so
     *  calling this from every app open / boot / widget enable never
     *  duplicates it. 15 minutes is WorkManager's minimum interval, and
     *  the work has no network constraint — it must run even offline. */
    fun startClockWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<ClockRefreshWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            CLOCK_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    /** Schedule the next tick after one fires (exact-alarm chain). */
    fun rescheduleAfterTick(context: Context) = startClockTicks(context)

    fun stopClockTicks(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(tickPendingIntent(context))
    }

    /** Periodic weather refresh, unique — calling twice does not duplicate it. */
    fun startWeatherWork(context: Context) {
        val request = PeriodicWorkRequestBuilder<WeatherWorker>(30, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WEATHER_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun stopWeatherWork(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WEATHER_WORK_NAME)
    }

    /** One immediate weather fetch (used when a weather widget is first added). */
    fun refreshWeatherNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<WeatherWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }
}
