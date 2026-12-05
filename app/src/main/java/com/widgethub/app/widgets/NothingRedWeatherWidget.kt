package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetUpdateScheduler
import kotlin.math.roundToInt

/**
 * Nothing Red 6. Weather Dark — 4×2. Black card, temperature in big
 * red dot-matrix digits with a dotted sun icon, city + condition in
 * white dots — like the "New York 28°" reference card. Live from
 * Open-Meteo when online; when offline it shows the cached value or
 * clearly-labelled sample data — never a fake "live" reading.
 */
class NothingRedWeatherWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_red_weather)
            val bitmap = NothingRedDraw.drawRedWeather(
                1024, 512,
                weather.temperatureC.roundToInt(),
                WeatherRepository.conditionText(weather.code),
                weather.city,
            )
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppTabPendingIntent(context, "settings"),
            )
            WidgetUtils.updateAll(context, NothingRedWeatherWidget::class.java, views)
        }
    }
}
