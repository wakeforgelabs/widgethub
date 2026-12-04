package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import kotlin.math.roundToInt

/** 5. Wind Compass Minimal — 2×2. Compass with a wind needle + speed/direction.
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
            val bitmap = WidgetUtils.drawCompass(
                context, 512, weather.windDirDeg.toFloat(), accent,
            )
            views.setImageViewBitmap(R.id.compass_face, bitmap)
            val point = WeatherRepository.windCompassPoint(weather.windDirDeg)
            val speedText = "${weather.windSpeedKmh.roundToInt()} km/h"
            val dirText = if (weather.isSample) {
                "Wind $point · sample"
            } else {
                "Wind $point · ${weather.windDirDeg.roundToInt()}°"
            }
            views.setTextViewText(R.id.wind_speed_text, speedText)
            views.setTextViewText(R.id.wind_dir_text, dirText)
            views.setTextColor(R.id.wind_speed_text, WidgetUtils.inkColor())
            views.setTextColor(R.id.wind_dir_text, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.wind_speed_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 20f),
            )
            views.setTextViewTextSize(
                R.id.wind_dir_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppTabPendingIntent(context, "settings"),
            )
            WidgetUtils.updateAll(context, WindCompassWidget::class.java, views)
        }
    }
}
