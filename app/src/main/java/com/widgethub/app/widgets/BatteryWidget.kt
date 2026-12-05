package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/** 8. Battery Ring — 2×2. Real battery % in a thin ring.
 *  Reads the sticky ACTION_BATTERY_CHANGED intent on every update.
 *  Limit: the system only re-fires onUpdate every 30 min (updatePeriodMillis)
 *  plus when the widget is added — the app also refreshes it on resume. */
class BatteryWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val accent = WidgetHubPrefs.accent(context)
            val batteryIntent = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            val views = RemoteViews(context.packageName, R.layout.widget_battery)
            if (percent >= 0) {
                // 3D donut with the % and label drawn INTO the ring, so the
                // value can never drift off the ring or overlap it. Green
                // while charging, accent otherwise.
                val ringColor = if (charging) {
                    android.graphics.Color.parseColor("#34A853")
                } else {
                    accent
                }
                val bitmap = WidgetUtils.drawDonut3D(
                    512, percent / 100f, ringColor,
                    android.graphics.Color.parseColor("#22000000"),
                    "$percent%", if (charging) "charging" else "battery",
                )
                views.setImageViewBitmap(R.id.battery_ring, bitmap)
            } else {
                val bitmap = WidgetUtils.drawDonut3D(
                    512, 0f, accent,
                    android.graphics.Color.parseColor("#22000000"),
                    "—", "battery",
                )
                views.setImageViewBitmap(R.id.battery_ring, bitmap)
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, BatteryWidget::class.java, views)
        }
    }
}
