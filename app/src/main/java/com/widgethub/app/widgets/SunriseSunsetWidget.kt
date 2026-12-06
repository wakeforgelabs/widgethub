package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.SunriseCalculator
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Sunrise / Sunset — 4×2, transparent. A sun arc over a horizon line,
 * the sun dot placed along the arc by the current time, sunrise time
 * left, sunset time right, daylight length underneath.
 *
 * Fresh code, inspired by the SuntimesWidget idea — nothing copied: the
 * times come from our own SunriseCalculator (NOAA solar-position math,
 * no network, no location permission — the stored weather lat/lon,
 * default New Delhi). Distinct from NothingSunriseWidget, which shows
 * only the sunrise time in dot-matrix on a black face.
 */
class SunriseSunsetWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val lat = prefs.getFloat(
                WidgetHubPrefs.KEY_WEATHER_LAT, WidgetHubPrefs.DEFAULT_LAT,
            ).toDouble()
            val lon = prefs.getFloat(
                WidgetHubPrefs.KEY_WEATHER_LON, WidgetHubPrefs.DEFAULT_LON,
            ).toDouble()
            val sunriseMs = SunriseCalculator.sunriseTodayMillis(lat, lon)
            val sunsetMs = SunriseCalculator.sunsetTodayMillis(lat, lon)
            val views = RemoteViews(context.packageName, R.layout.widget_digital_wide)
            val bitmap = WidgetUtils.drawSunriseSunset(1024, 512, sunriseMs, sunsetMs)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, SunriseSunsetWidget::class.java, views)
        }
    }
}
