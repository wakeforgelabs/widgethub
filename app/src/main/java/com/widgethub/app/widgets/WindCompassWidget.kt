package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import kotlin.math.roundToInt

/** 5. Wind Compass — 2×2. Bold frosted compass with a filled-arrow needle
 *  + speed/direction. v1.2 FIX: the old layout used a 0dp + weight
 *  ImageView that collapsed to 0 on some launchers, and the old face was
 *  thin black lines on transparent — invisible on busy wallpapers. Now
 *  the whole widget is ONE bitmap on ONE full-size ImageView.
 *  Live from Open-Meteo, sample fallback labelled as sample when offline. */
class WindCompassWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startWeatherWork(context)
        WidgetUpdateScheduler.refreshWeatherNow(context)
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val weather = WeatherRepository.cached(context)
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_wind_compass)
            val point = WeatherRepository.windCompassPoint(weather.windDirDeg)
            val speedText = "${weather.windSpeedKmh.roundToInt()} km/h"
            val dirText = if (weather.isSample) {
                "Wind $point · sample"
            } else {
                "Wind $point · ${weather.windDirDeg.roundToInt()}°"
            }
            // One bitmap, whole widget — no weight-based views to collapse.
            val bitmap = WidgetUtils.drawWindCompassFull(
                context, 512, 512, weather.windDirDeg.toFloat(), accent,
                speedText, dirText,
            )
            views.setImageViewBitmap(R.id.compass_full, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppTabPendingIntent(context, "settings"),
            )
            WidgetUtils.updateAll(context, WindCompassWidget::class.java, views)
        }
    }
}
