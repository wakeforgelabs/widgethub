package com.widgethub.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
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
 */
object WidgetUpdateScheduler {

    const val ACTION_MINUTE_TICK = "com.widgethub.app.ACTION_MINUTE_TICK"
    private const val WEATHER_WORK_NAME = "weather_refresh"
    private const val REQUEST_CODE_TICK = 1001

    private fun tickPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClockTickReceiver::class.java).apply {
            action = ACTION_MINUTE_TICK
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE_TICK, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** (Re)start the per-minute clock tick. Safe to call on every boot / enable. */
    fun startClockTicks(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = tickPendingIntent(context)
        val nextMinute = Calendar.getInstance().apply {
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, 1)
        }.timeInMillis
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextMinute, pending)
        } else {
            // Inexact repeating is the fallback when exact alarms are not allowed;
            // the tick still lands roughly once a minute.
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP, nextMinute, 60_000L, pending,
            )
        }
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
