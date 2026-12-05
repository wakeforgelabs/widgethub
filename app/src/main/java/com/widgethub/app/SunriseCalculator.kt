package com.widgethub.app

import java.util.Calendar
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Approximate sunrise time for a latitude/longitude and a date, using the
 * standard solar-position algorithm (NOAA method, zenith 90.833°).
 *
 * No network and no location permission needed — it uses the latitude /
 * longitude already stored for weather (default: New Delhi). Accuracy is
 * roughly ±10 minutes, which is fine for a home-screen widget; it is a
 * real calculation for today, not a fixed sample time.
 */
object SunriseCalculator {

    /** Sunrise today as epoch millis in the device timezone, or 0 if the
     *  sun does not rise today at this latitude (polar night). */
    fun sunriseTodayMillis(lat: Double, lon: Double): Long {
        val now = Calendar.getInstance()
        val dayOfYear = now.get(Calendar.DAY_OF_YEAR)
        val zenith = 90.833

        val lngHour = lon / 15.0
        val t = dayOfYear + ((6.0 - lngHour) / 24.0)
        val m = 0.9856 * t - 3.289
        var l = m + 1.916 * sin(Math.toRadians(m)) +
            0.020 * sin(Math.toRadians(2 * m)) + 282.634
        l = ((l % 360.0) + 360.0) % 360.0
        var ra = Math.toDegrees(atan(0.91764 * tan(Math.toRadians(l))))
        ra = ((ra % 360.0) + 360.0) % 360.0
        val lQuadrant = (l / 90.0).toInt() * 90.0
        val raQuadrant = (ra / 90.0).toInt() * 90.0
        ra += lQuadrant - raQuadrant
        ra /= 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(asin(sinDec))
        val latRad = Math.toRadians(lat)
        val cosH = (cos(Math.toRadians(zenith)) - sinDec * sin(latRad)) /
            (cosDec * cos(latRad))
        if (cosH > 1.0 || cosH < -1.0) return 0L // No sunrise today.
        val h = 360.0 - Math.toDegrees(acos(cosH))
        val hHours = h / 15.0
        val tRise = hHours + ra - 0.06571 * t - 6.622
        var ut = tRise - lngHour
        ut = ((ut % 24.0) + 24.0) % 24.0

        // Convert UTC hours to the device timezone.
        val tzOffsetHours =
            java.util.TimeZone.getDefault().getOffset(now.timeInMillis) / 3600000.0
        val localHours = ut + tzOffsetHours
        val result = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, (localHours * 60.0).toInt())
        }
        return result.timeInMillis
    }

    /** Sunset today as epoch millis in the device timezone, or 0 if the
     *  sun does not set today at this latitude (polar day). Same NOAA
     *  solar-position algorithm as sunrise, mirrored: the day fraction
     *  uses 18:00 instead of 06:00 and the hour angle is acos(cosH)
     *  instead of 360° − acos(cosH). */
    fun sunsetTodayMillis(lat: Double, lon: Double): Long {
        val now = Calendar.getInstance()
        val dayOfYear = now.get(Calendar.DAY_OF_YEAR)
        val zenith = 90.833

        val lngHour = lon / 15.0
        val t = dayOfYear + ((18.0 - lngHour) / 24.0)
        val m = 0.9856 * t - 3.289
        var l = m + 1.916 * sin(Math.toRadians(m)) +
            0.020 * sin(Math.toRadians(2 * m)) + 282.634
        l = ((l % 360.0) + 360.0) % 360.0
        var ra = Math.toDegrees(atan(0.91764 * tan(Math.toRadians(l))))
        ra = ((ra % 360.0) + 360.0) % 360.0
        val lQuadrant = (l / 90.0).toInt() * 90.0
        val raQuadrant = (ra / 90.0).toInt() * 90.0
        ra += lQuadrant - raQuadrant
        ra /= 15.0

        val sinDec = 0.39782 * sin(Math.toRadians(l))
        val cosDec = cos(asin(sinDec))
        val latRad = Math.toRadians(lat)
        val cosH = (cos(Math.toRadians(zenith)) - sinDec * sin(latRad)) /
            (cosDec * cos(latRad))
        if (cosH > 1.0 || cosH < -1.0) return 0L // No sunset today.
        val h = Math.toDegrees(acos(cosH))
        val hHours = h / 15.0
        val tSet = hHours + ra - 0.06571 * t - 6.622
        var ut = tSet - lngHour
        ut = ((ut % 24.0) + 24.0) % 24.0

        // Convert UTC hours to the device timezone.
        val tzOffsetHours =
            java.util.TimeZone.getDefault().getOffset(now.timeInMillis) / 3600000.0
        val localHours = ut + tzOffsetHours
        val result = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.MINUTE, (localHours * 60.0).toInt())
        }
        return result.timeInMillis
    }
}
