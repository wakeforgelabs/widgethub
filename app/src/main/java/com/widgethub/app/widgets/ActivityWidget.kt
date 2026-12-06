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
import com.widgethub.app.WidgetUpdateScheduler
import java.util.Locale
import kotlin.math.roundToInt

/** Activity — 2×2. Today's steps, distance and calories in one widget,
 *  all from the REAL hardware step-counter sensor via prefs — never fake
 *  numbers. Honest limits (same as StepsWidget): needs a hardware
 *  step-counter sensor; if the phone has none, the widget says so instead
 *  of faking a number.
 *
 *  distance = steps × 0.762 m (shown in km, 2 decimals)
 *  calories = steps × 0.04 kcal (rounded to a whole number)
 */
class ActivityWidget : AppWidgetProvider() {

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
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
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
            val views = RemoteViews(context.packageName, R.layout.widget_activity)

            val available = prefs.getBoolean(WidgetHubPrefs.KEY_STEPS_AVAILABLE, true)
            val sensorManager =
                context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val hasSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

            if (!hasSensor || !available) {
                views.setViewVisibility(R.id.activity_ring, View.GONE)
                views.setViewVisibility(R.id.activity_steps, View.GONE)
                views.setViewVisibility(R.id.activity_distance, View.GONE)
                views.setViewVisibility(R.id.activity_calories, View.GONE)
                views.setViewVisibility(R.id.activity_unavailable, View.VISIBLE)
                views.setTextViewText(
                    R.id.activity_unavailable,
                    "Steps need a step sensor — not available on this device",
                )
                views.setTextColor(R.id.activity_unavailable, WidgetUtils.inkSecondary())
                views.setTextViewTextSize(
                    R.id.activity_unavailable, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 13f),
                )
            } else {
                val steps = prefs.getInt(WidgetHubPrefs.KEY_STEPS_TODAY, 0)
                val goal = prefs.getInt(
                    WidgetHubPrefs.KEY_STEPS_GOAL,
                    WidgetHubPrefs.DEFAULT_STEPS_GOAL,
                )
                val distanceKm = steps * 0.762 / 1000.0
                val calories = (steps * 0.04).roundToInt()
                views.setViewVisibility(R.id.activity_ring, View.VISIBLE)
                views.setViewVisibility(R.id.activity_steps, View.VISIBLE)
                views.setViewVisibility(R.id.activity_distance, View.VISIBLE)
                views.setViewVisibility(R.id.activity_calories, View.VISIBLE)
                views.setViewVisibility(R.id.activity_unavailable, View.GONE)
                val bitmap = WidgetUtils.drawRing(
                    context, 512, steps.toFloat() / goal.toFloat(), accent,
                )
                views.setImageViewBitmap(R.id.activity_ring, bitmap)
                views.setTextViewText(R.id.activity_steps, "$steps steps")
                views.setTextViewText(
                    R.id.activity_distance,
                    String.format(Locale.US, "%.2f km", distanceKm),
                )
                views.setTextViewText(R.id.activity_calories, "$calories kcal")
                views.setTextColor(R.id.activity_steps, WidgetUtils.inkColor())
                views.setTextColor(R.id.activity_distance, WidgetUtils.inkSecondary())
                views.setTextColor(R.id.activity_calories, WidgetUtils.inkSecondary())
                views.setTextViewTextSize(
                    R.id.activity_steps, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 26f),
                )
                views.setTextViewTextSize(
                    R.id.activity_distance, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 14f),
                )
                views.setTextViewTextSize(
                    R.id.activity_calories, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 14f),
                )
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, ActivityWidget::class.java, views)
        }
    }
}
