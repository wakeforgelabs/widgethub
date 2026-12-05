package com.widgethub.app

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 15-minute safety net for the clocks (v1.6).
 *
 * The per-minute tick is a single chained AlarmManager alarm: if the chain
 * breaks once (force-stop, app update, system-cancelled alarm, revoked
 * exact-alarm permission), nothing restarts it until the app opens, a
 * widget is added, or the phone reboots — and that is exactly how the
 * clocks kept freezing. This worker re-arms the tick and re-draws every
 * time-based widget, so a broken chain can freeze the clocks for at most
 * ~15 minutes. Periodic WorkManager work survives reboots and app updates,
 * and 15 minutes is WorkManager's minimum interval.
 *
 * Best effort on purpose: the whole body is guarded, and failures return
 * success — retrying a broken tick on backoff would only burn battery,
 * and the next periodic run comes around in 15 minutes anyway. The tick
 * itself (startClockTicks) is also guarded, so a revoked exact-alarm
 * permission can never crash this worker.
 */
class ClockRefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            WidgetUpdateScheduler.startClockTicks(applicationContext)
            ClockTickReceiver.refreshAll(applicationContext)
        } catch (e: Exception) {
            Log.w(TAG, "clock safety-net refresh failed", e)
        }
        Result.success()
    }

    companion object {
        private const val TAG = "ClockRefreshWorker"
    }
}
