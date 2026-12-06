package com.widgethub.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.util.Log
import com.widgethub.app.widgets.WidgetUtils

/**
 * v2.0: the per-second tick that moves the second hand.
 *
 * Why widgets only tick once a minute: the clock tick is a chained
 * AlarmManager alarm, and a 1-second chain for every widget would burn
 * battery for nothing. So the second hand gets its OWN chain, with
 * three guards:
 *  - it only runs while at least one second-hand analog widget is
 *    actually placed (WidgetUtils.SECOND_HAND_PROVIDERS);
 *  - it only runs while the screen is on (PowerManager.isInteractive)
 *    — a stopped second hand on a dark screen is invisible anyway;
 *  - it only redraws the placed second-hand widgets, never all 108.
 *
 * Restart points (the chain stops itself on screen-off, so it needs
 * restarts): the per-minute ClockTickReceiver tick, BOOT_COMPLETED,
 * and MainActivity.onResume (app open). Worst case the hand resumes
 * within a minute of the screen turning on.
 *
 * Honest limit: per-second updates cost battery while the screen is on
 * (one alarm + one small bitmap redraw per second), and Android
 * throttles alarms in Doze — so the guarantee is "ticks every second
 * while the screen is on", not forever while idle. Without the exact
 * alarm permission the inexact fallback still fires on time while the
 * screen is on (Doze does not apply then), so the hand still moves.
 */
object SecondHandScheduler {

    const val ACTION_SECOND_TICK = "com.widgethub.app.ACTION_SECOND_TICK"
    private const val REQUEST_CODE_SECOND = 1002
    private const val TAG = "SecondHandScheduler"

    private fun secondPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClockTickReceiver::class.java).apply {
            action = ACTION_SECOND_TICK
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE_SECOND, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** True when the screen is on. Any failure reads as "on" so a broken
     *  check never silently kills the second hand. */
    fun isScreenOn(context: Context): Boolean {
        return try {
            val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            power.isInteractive
        } catch (_: Exception) {
            true
        }
    }

    /** True when at least one second-hand widget is placed. */
    fun hasPlacedSecondHandWidget(context: Context): Boolean {
        return WidgetUtils.SECOND_HAND_PROVIDERS.any {
            WidgetUtils.hasPlacedInstances(context, it)
        }
    }

    /** Start (or continue) the 1-second chain — only when a second-hand
     *  widget is placed AND the screen is on. Safe to call often. */
    fun startIfNeeded(context: Context) {
        if (!hasPlacedSecondHandWidget(context)) return
        if (!isScreenOn(context)) return
        scheduleNextSecond(context)
    }

    /** Schedule the next 1-second tick. Same hardened pattern as the
     *  per-minute tick: exact when allowed, inexact fallback otherwise,
     *  never a crash. */
    fun scheduleNextSecond(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = secondPendingIntent(context)
        val nextSecond = System.currentTimeMillis() + 1000
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                alarmManager.canScheduleExactAlarms()
            ) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, nextSecond, pending,
                )
                return
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "exact alarm denied for second tick, falling back", e)
        }
        try {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSecond, pending)
        } catch (e: SecurityException) {
            Log.w(TAG, "could not schedule second tick at all", e)
        }
    }

    /** Stop the chain (screen off, or no second-hand widget placed). */
    fun stop(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarmManager.cancel(secondPendingIntent(context))
        } catch (_: Exception) {
            // Nothing scheduled, or the alarm service is unavailable.
        }
    }
}
