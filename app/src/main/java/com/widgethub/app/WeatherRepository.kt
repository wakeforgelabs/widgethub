package com.widgethub.app

import android.content.Context
import androidx.core.content.edit
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Weather via Open-Meteo — free, no API key.
 * https://open-meteo.com (current weather + geocoding endpoints)
 *
 * Honest fallback: when there is no internet / no location, the widgets show
 * clearly-labelled sample data ("Sample — live weather needs internet")
 * instead of pretending to be live.
 */
object WeatherRepository {

    data class Weather(
        val temperatureC: Double,
        val code: Int,
        val windSpeedKmh: Double,
        val windDirDeg: Double,
        val city: String,
        val isSample: Boolean,
        val updatedAt: Long,
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /** Sample shown offline — labelled as sample everywhere it is displayed. */
    fun sample(context: Context): Weather {
        val prefs = WidgetHubPrefs.prefs(context)
        return Weather(
            temperatureC = 28.0,
            code = 0,
            windSpeedKmh = 12.0,
            windDirDeg = 90.0,
            city = prefs.getString(WidgetHubPrefs.KEY_WEATHER_CITY, WidgetHubPrefs.DEFAULT_CITY)
                ?: WidgetHubPrefs.DEFAULT_CITY,
            isSample = true,
            updatedAt = System.currentTimeMillis(),
        )
    }

    /** WMO weather-code → short plain-English condition. */
    fun conditionText(code: Int): String = when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing rain"
        71, 73, 75 -> "Snow"
        77 -> "Snow grains"
        80, 81, 82 -> "Rain showers"
        85, 86 -> "Snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Storm with hail"
        else -> "—"
    }

    /** Compass point (N, NE, …) for a wind direction in degrees. */
    fun windCompassPoint(deg: Double): String {
        val points = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        // Round to nearest point.
        val rounded = (((deg % 360 + 360) % 360 + 22.5) / 45.0).toInt() % 8
        return points[rounded]
    }

    /** Fetch live weather for the stored location. Returns null on any failure. */
    fun fetchCurrent(context: Context): Weather? {
        val prefs = WidgetHubPrefs.prefs(context)
        val lat = prefs.getFloat(WidgetHubPrefs.KEY_WEATHER_LAT, WidgetHubPrefs.DEFAULT_LAT)
        val lon = prefs.getFloat(WidgetHubPrefs.KEY_WEATHER_LON, WidgetHubPrefs.DEFAULT_LON)
        val city = prefs.getString(WidgetHubPrefs.KEY_WEATHER_CITY, WidgetHubPrefs.DEFAULT_CITY)
            ?: WidgetHubPrefs.DEFAULT_CITY
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code,wind_speed_10m,wind_direction_10m"
        return try {
            val response = client.newCall(Request.Builder().url(url).build()).execute()
            if (!response.isSuccessful) return null
            val json = JSONObject(response.body?.string() ?: return null)
            val current = json.getJSONObject("current")
            Weather(
                temperatureC = current.getDouble("temperature_2m"),
                code = current.getInt("weather_code"),
                windSpeedKmh = current.getDouble("wind_speed_10m"),
                windDirDeg = current.getDouble("wind_direction_10m"),
                city = city,
                isSample = false,
                updatedAt = System.currentTimeMillis(),
            )
        } catch (e: Exception) {
            null
        }
    }

    /** Resolve a city name to lat/lon via Open-Meteo geocoding. Null on failure. */
    fun geocode(city: String): Pair<Float, Float>? {
        val url = "https://geocoding-api.open-meteo.com/v1/search" +
            "?name=${java.net.URLEncoder.encode(city, "UTF-8")}&count=1&language=en&format=json"
        return try {
            val response = client.newCall(Request.Builder().url(url).build()).execute()
            if (!response.isSuccessful) return null
            val json = JSONObject(response.body?.string() ?: return null)
            val results = json.optJSONArray("results") ?: return null
            if (results.length() == 0) return null
            val first = results.getJSONObject(0)
            Pair(first.getDouble("latitude").toFloat(), first.getDouble("longitude").toFloat())
        } catch (e: Exception) {
            null
        }
    }

    /** Persist a weather result so widgets can read it without networking. */
    fun save(context: Context, weather: Weather) {
        WidgetHubPrefs.prefs(context).edit {
            putFloat(WidgetHubPrefs.KEY_WEATHER_TEMP, weather.temperatureC.toFloat())
            putInt(WidgetHubPrefs.KEY_WEATHER_CODE, weather.code)
            putFloat(WidgetHubPrefs.KEY_WEATHER_WIND_SPEED, weather.windSpeedKmh.toFloat())
            putFloat(WidgetHubPrefs.KEY_WEATHER_WIND_DIR, weather.windDirDeg.toFloat())
            putLong(WidgetHubPrefs.KEY_WEATHER_UPDATED_AT, weather.updatedAt)
            putBoolean(WidgetHubPrefs.KEY_WEATHER_IS_SAMPLE, weather.isSample)
        }
    }

    /** Last cached weather, or the labelled sample if nothing was ever fetched. */
    fun cached(context: Context): Weather {
        val prefs = WidgetHubPrefs.prefs(context)
        val updatedAt = prefs.getLong(WidgetHubPrefs.KEY_WEATHER_UPDATED_AT, 0L)
        if (updatedAt == 0L) return sample(context)
        return Weather(
            temperatureC = prefs.getFloat(WidgetHubPrefs.KEY_WEATHER_TEMP, 28f).toDouble(),
            code = prefs.getInt(WidgetHubPrefs.KEY_WEATHER_CODE, 0),
            windSpeedKmh = prefs.getFloat(WidgetHubPrefs.KEY_WEATHER_WIND_SPEED, 12f).toDouble(),
            windDirDeg = prefs.getFloat(WidgetHubPrefs.KEY_WEATHER_WIND_DIR, 90f).toDouble(),
            city = prefs.getString(WidgetHubPrefs.KEY_WEATHER_CITY, WidgetHubPrefs.DEFAULT_CITY)
                ?: WidgetHubPrefs.DEFAULT_CITY,
            isSample = prefs.getBoolean(WidgetHubPrefs.KEY_WEATHER_IS_SAMPLE, true),
            updatedAt = updatedAt,
        )
    }
}
