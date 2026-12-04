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
                views.setViewVisibility(R.id.steps_count, View.GONE)
                views.setViewVisibility(R.id.steps_goal_label, View.GONE)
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
                views.setViewVisibility(R.id.steps_count, View.VISIBLE)
                views.setViewVisibility(R.id.steps_goal_label, View.VISIBLE)
                views.setViewVisibility(R.id.steps_unavailable, View.GONE)
                val bitmap = WidgetUtils.drawRing(
                    context, 512, steps.toFloat() / goal.toFloat(), accent,
                )
                views.setImageViewBitmap(R.id.steps_ring, bitmap)
                views.setTextViewText(R.id.steps_count, steps.toString())
                views.setTextViewText(R.id.steps_goal_label, "of $goal steps")
                views.setTextColor(R.id.steps_count, WidgetUtils.inkColor())
                views.setTextColor(R.id.steps_goal_label, WidgetUtils.inkSecondary())
                views.setTextViewTextSize(
                    R.id.steps_count, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 26f),
                )
                views.setTextViewTextSize(
                    R.id.steps_goal_label, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 12f),
                )
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, StepsWidget::class.java, views)
        }
    }
}
