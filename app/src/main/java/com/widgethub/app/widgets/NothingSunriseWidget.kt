package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.SunriseCalculator
import com.widgethub.app.WidgetHubPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Nothing 4. Sunrise — 2×2. Black circle, sun icon, dot-matrix sunrise
 * time. The time is computed for today from the stored weather
 * latitude/longitude (SunriseCalculator), not a fixed sample.
 */
class NothingSunriseWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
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
            val text = if (sunriseMs > 0L) {
                SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(sunriseMs))
            } else {
                "--:--"
            }
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_sunrise)
            val bitmap = WidgetUtils.drawNothingSunrise(context, 512, text)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, NothingSunriseWidget::class.java, views)
        }
    }
}
