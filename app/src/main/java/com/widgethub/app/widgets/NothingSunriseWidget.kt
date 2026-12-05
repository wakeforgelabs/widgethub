package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.SunriseCalculator
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Nothing 4. Sunrise — 2×2. Black rounded-square face, sun icon,
 * dot-matrix sunrise time. The time is computed for today from the stored
 * weather latitude/longitude (SunriseCalculator), not a fixed sample. The
 * face bitmap is drawn per instance at the widget's real size
 * (nothingWidgetSizePx) so it always fills the widget exactly.
 */
class NothingSunriseWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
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
                ComponentName(context, NothingSunriseWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val lat = prefs.getFloat(
                WidgetHubPrefs.KEY_WEATHER_LAT, WidgetHubPrefs.DEFAULT_LAT,
            ).toDouble()
            val lon = prefs.getFloat(
                WidgetHubPrefs.KEY_WEATHER_LON, WidgetHubPrefs.DEFAULT_LON,
            ).toDouble()
            val sunriseMs = SunriseCalculator.sunriseTodayMillis(lat, lon)
            val text = if (sunriseMs > 0L) {
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(sunriseMs))
            } else {
                "--:--"
            }
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 250, 250)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_sunrise)
            val bitmap = WidgetUtils.drawNothingSunrise(context, minOf(wPx, hPx), text)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateOne(context, NothingSunriseWidget::class.java, appWidgetId, views)
        }
    }
}
