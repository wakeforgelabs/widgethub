package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.StepCounterService
import com.widgethub.app.WidgetHubPrefs

/** 11. Steps Ring — 2×2. Today's steps in a ring towards the daily goal.
 *  Honest limits: needs a hardware step-counter sensor. If the phone has
 *  none, the widget says so instead of faking a number. Counting pauses
 *  while the StepCounterService is stopped (battery optimisation etc.). */
class StepsWidget : AppWidgetProvider() {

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
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_steps)

            val available = prefs.getBoolean(WidgetHubPrefs.KEY_STEPS_AVAILABLE, true)
            val sensorManager =
                context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val hasSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

            if (!hasSensor || !available) {
                views.setViewVisibility(R.id.steps_ring, View.GONE)
                views.setViewVisibility(R.id.steps_unavailable, View.VISIBLE)
                views.setTextViewText(
                    R.id.steps_unavailable,
                    "Steps need a step sensor — not available on this device",
                )
                views.setTextColor(R.id.steps_unavailable, WidgetUtils.inkSecondary())
                views.setTextViewTextSize(
                    R.id.steps_unavailable, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 13f),
                )
            } else {
                val steps = prefs.getInt(WidgetHubPrefs.KEY_STEPS_TODAY, 0)
                val goal = prefs.getInt(
                    WidgetHubPrefs.KEY_STEPS_GOAL,
                    WidgetHubPrefs.DEFAULT_STEPS_GOAL,
                )
                views.setViewVisibility(R.id.steps_ring, View.VISIBLE)
                views.setViewVisibility(R.id.steps_unavailable, View.GONE)
                // 3D donut with the count and goal drawn INTO the ring, so
                // the value can never drift off the ring or overlap it.
                val bitmap = WidgetUtils.drawDonut3D(
                    512, steps.toFloat() / goal.toFloat(), accent,
                    android.graphics.Color.parseColor("#22000000"),
                    steps.toString(), "of $goal steps",
                )
                views.setImageViewBitmap(R.id.steps_ring, bitmap)
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, StepsWidget::class.java, views)
        }
    }
}
