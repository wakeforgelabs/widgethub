package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Nothing 2. CPU — 2×2. Black rounded-square face: live CPU % (from
 * /proc/stat), real chip model, real battery temperature, and a dot bar
 * graph of the last 12 CPU samples (kept in prefs, one per refresh). No
 * made-up numbers — if /proc/stat cannot be read, the last known value
 * is shown. The face bitmap is drawn per instance at the widget's real
 * size (nothingWidgetSizePx) so it always fills the widget exactly.
 */
class NothingCpuWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingCpuWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val cpu = readCpuPercent()
            val samples = prefs.getString(WidgetHubPrefs.KEY_CPU_SAMPLES, "")
                ?.split(",")?.mapNotNull { it.toIntOrNull() }?.toMutableList()
                ?: mutableListOf()
            if (cpu >= 0) {
                samples.add(cpu)
                while (samples.size > 12) samples.removeAt(0)
                prefs.edit { putString(WidgetHubPrefs.KEY_CPU_SAMPLES, samples.joinToString(",")) }
            }
            val shown = cpu.takeIf { it >= 0 } ?: samples.lastOrNull() ?: 0

            val batteryIntent = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
            val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
            val tempC = if (tempTenths > 0) tempTenths / 10f else 0f

            val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL ?: Build.HARDWARE ?: "SOC"
            } else {
                Build.HARDWARE ?: "SOC"
            }

            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 250, 250)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_cpu)
            val bitmap = WidgetUtils.drawNothingCpu(
                context, minOf(wPx, hPx), shown, tempC, soc, samples,
            )
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateOne(context, NothingCpuWidget::class.java, appWidgetId, views)
        }

        /** Overall CPU busy % since boot, from /proc/stat. -1 if unreadable. */
        private fun readCpuPercent(): Int {
            return try {
                val line = java.io.File("/proc/stat").bufferedReader().readLine()
                    ?: return -1
                val parts = line.trim().split(Regex("\\s+"))
                if (parts.size < 5 || parts[0] != "cpu") return -1
                val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
                if (values.size < 4) return -1
                val idle = values[3] + values.getOrElse(4) { 0L }
                val total = values.sum()
                if (total <= 0) return -1
                ((total - idle) * 100 / total).toInt().coerceIn(0, 100)
            } catch (e: Exception) {
                -1
            }
        }
    }
}
