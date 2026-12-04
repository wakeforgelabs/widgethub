package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import kotlin.math.roundToInt

/** 4. Weather Minimal — 2×1. Temperature + condition + city.
 *  Live from Open-Meteo when online; when offline it shows the cached value
 *  or clearly-labelled sample data — never a fake "live" reading. */
class WeatherWidget : AppWidgetProvider() {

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

    // NOTE: intentionally no onDisabled stop — WindCompassWidget shares the
    // same 30-min WorkManager refresh. The work is cheap and network-gated.

    companion object {
        fun refresh(context: Context) {
            val weather = WeatherRepository.cached(context)
            val views = RemoteViews(context.packageName, R.layout.widget_weather)
            views.setTextViewText(R.id.temp_text, "${weather.temperatureC.roundToInt()}°")
            views.setTextViewText(R.id.condition_text, WeatherRepository.conditionText(weather.code))
            views.setTextViewText(R.id.city_text, weather.city)
            views.setTextColor(R.id.temp_text, WidgetUtils.inkColor())
            views.setTextColor(R.id.condition_text, WidgetUtils.inkSecondary())
            views.setTextColor(R.id.city_text, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.temp_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 32f),
            )
            views.setTextViewTextSize(
                R.id.condition_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 14f),
            )
            views.setTextViewTextSize(
                R.id.city_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            if (weather.isSample) {
                views.setViewVisibility(R.id.sample_text, View.VISIBLE)
                views.setTextViewText(R.id.sample_text, "Sample data — live weather needs internet")
            } else {
                views.setViewVisibility(R.id.sample_text, View.GONE)
            }
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppTabPendingIntent(context, "settings"),
            )
            WidgetUtils.updateAll(context, WeatherWidget::class.java, views)
        }
    }
}
