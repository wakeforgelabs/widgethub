package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.TypedValue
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
                val bitmap = WidgetUtils.drawRing(context, 512, percent / 100f, accent)
                views.setImageViewBitmap(R.id.battery_ring, bitmap)
                views.setTextViewText(R.id.battery_percent, "$percent%")
                views.setTextViewText(
                    R.id.battery_label,
                    if (charging) "Charging" else "Battery",
                )
            } else {
                views.setTextViewText(R.id.battery_percent, "—")
                views.setTextViewText(R.id.battery_label, "Battery unavailable")
            }
            views.setTextColor(R.id.battery_percent, WidgetUtils.inkColor())
            views.setTextColor(R.id.battery_label, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.battery_percent, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 30f),
            )
            views.setTextViewTextSize(
                R.id.battery_label, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, BatteryWidget::class.java, views)
        }
    }
}
