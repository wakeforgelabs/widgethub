package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.StepCounterService
import com.widgethub.app.WidgetHubPrefs

/**
 * Nothing Red 5. Steps Dot — 2×2. A dotted running figure with today's
 * total steps in big white dot-matrix digits and "TOTAL STEPS TODAY"
 * underneath, on a black card — like the "3,200 TOTAL STEP TODAY"
 * reference card. Honest limits: needs a hardware step-counter sensor;
 * if the phone has none, the widget says so instead of faking a number.
 * Counting pauses while the StepCounterService is stopped.
 */
class NothingRedStepsWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // Re-start counting after a reboot: the service is only started
        // in onEnabled (widget added) and from the app, so after a reboot
        // the steps froze until the app was opened. Guarded: starting a
        // foreground service from the background can be refused on
        // Android 12+, in which case the last saved count still shows.
        try {
            StepCounterService.startIfAvailable(context)
        } catch (_: Exception) {
        }
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if (sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) {
            WidgetHubPrefs.prefs(context).edit {
                putBoolean(WidgetHubPrefs.KEY_STEPS_AVAILABLE, false)
            }
        } else {
            StepCounterService.startIfAvailable(context)
        }
        refresh(context)
    }

    override fun onDisabled(context: Context) {
        StepCounterService.stop(context)
    }

    companion object {
        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val available = prefs.getBoolean(WidgetHubPrefs.KEY_STEPS_AVAILABLE, true)
            val sensorManager =
                context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val hasSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
            val steps = prefs.getInt(WidgetHubPrefs.KEY_STEPS_TODAY, 0)

            val views = RemoteViews(context.packageName, R.layout.widget_nothing_red_steps)
            val bitmap = NothingRedDraw.drawRedSteps(512, steps, hasSensor && available)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, NothingRedStepsWidget::class.java, views)
        }
    }
}
