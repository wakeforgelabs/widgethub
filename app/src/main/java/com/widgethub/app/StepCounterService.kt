package com.widgethub.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import com.widgethub.app.widgets.ActivityWidget
import com.widgethub.app.widgets.NothingRedStepsWidget
import com.widgethub.app.widgets.StepsWidget
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Foreground service that listens to the hardware step-counter sensor and
 * persists today's step count, so the Steps widget can show a real number.
 *
 * Honest limits:
 *  - TYPE_STEP_COUNTER counts steps since the last reboot. We store a daily
 *    baseline (first reading of the day) and show total − baseline.
 *  - If the phone has no step-counter sensor, this service stops itself and
 *    the widget says so — it never invents a step count.
 *  - If the service is killed (battery optimisation, swipe-away), counting
 *    pauses until it restarts; the widget then shows the last saved count.
 */
class StepCounterService : Service(), SensorEventListener {

    companion object {
        const val CHANNEL_ID = "steps_counter"
        const val NOTIFICATION_ID = 102

        fun todayString(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        /** Start counting if the device has a step sensor. Returns false if not.
         *  v2.0: guarded end to end — startForegroundService can throw
         *  (background-start restrictions, missing service) and a throw
         *  here used to escape into the widget refresh / Settings tap
         *  that called it. A missing sensor is a normal false, never a
         *  crash. */
        fun startIfAvailable(context: Context): Boolean {
            return try {
                startIfAvailableUnsafe(context)
            } catch (_: Exception) {
                false
            }
        }

        private fun startIfAvailableUnsafe(context: Context): Boolean {
            val sensorManager =
                context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            if (sensor == null) {
                WidgetHubPrefs.prefs(context).edit {
                    putBoolean(WidgetHubPrefs.KEY_STEPS_AVAILABLE, false)
                }
                return false
            }
            WidgetHubPrefs.prefs(context).edit {
                putBoolean(WidgetHubPrefs.KEY_STEPS_AVAILABLE, true)
            }
            val intent = Intent(context, StepCounterService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            return true
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, StepCounterService::class.java))
        }
    }

    private var sensorManager: SensorManager? = null

    // v2.1: sensor events fire on the main thread, and every step used
    // to redraw 3 widgets on the main thread — a walk could queue a
    // redraw per step. Redraws are now throttled (10s) and run on a
    // background thread; the count itself is still saved on every
    // event, so the next redraw always shows the right number.
    private var lastDrawAtMs = 0L
    private val drawScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(
            NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("WidgetHub steps")
                .setContentText("Counting today's steps for your widget")
                .setSmallIcon(R.mipmap.ic_launcher)
                .setOngoing(true)
                .build(),
        )
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        if (sensor == null) {
            stopSelf()
            return
        }
        sensorManager?.registerListener(
            this, sensor, SensorManager.SENSOR_DELAY_NORMAL,
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_STEP_COUNTER) return
        val totalSinceBoot = event.values[0].toInt()
        val prefs = WidgetHubPrefs.prefs(this)
        val today = todayString()
        val storedDate = prefs.getString(WidgetHubPrefs.KEY_STEPS_DATE, "")
        prefs.edit {
            if (storedDate != today) {
                // New day: today's baseline is the current counter value.
                putString(WidgetHubPrefs.KEY_STEPS_DATE, today)
                putInt(WidgetHubPrefs.KEY_STEPS_BASELINE, totalSinceBoot)
                putInt(WidgetHubPrefs.KEY_STEPS_TODAY, 0)
            } else {
                val baseline = prefs.getInt(WidgetHubPrefs.KEY_STEPS_BASELINE, totalSinceBoot)
                val steps = (totalSinceBoot - baseline).coerceAtLeast(0)
                putInt(WidgetHubPrefs.KEY_STEPS_TODAY, steps)
            }
        }
        // Throttle: at most one redraw every 10 seconds, off the main
        // thread. The saved count above is always current, so a
        // throttled redraw never shows a stale number.
        val now = System.currentTimeMillis()
        if (now - lastDrawAtMs < 10_000L) return
        lastDrawAtMs = now
        drawScope.launch {
            WidgetUtils.safeRefresh("steps-draw") {
                StepsWidget.refresh(this@StepCounterService)
                ActivityWidget.refresh(this@StepCounterService)
                NothingRedStepsWidget.refresh(this@StepCounterService)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Step counting",
                        NotificationManager.IMPORTANCE_LOW,
                    ).apply { description = "Keeps the Steps widget counting" },
                )
            }
        }
    }

    override fun onDestroy() {
        sensorManager?.unregisterListener(this)
        drawScope.cancel()
        super.onDestroy()
    }
}
