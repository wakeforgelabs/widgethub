package com.widgethub.app

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Single SharedPreferences store for the whole app.
 * Widgets read from here on every update so the companion app and the
 * home-screen widgets always agree (accent, text size, notes, countdowns…).
 */
object WidgetHubPrefs {

    private const val NAME = "widgethub_prefs"

    // Appearance
    const val KEY_ACCENT = "accent_color"          // Int (ARGB)
    const val KEY_TEXT_SCALE = "text_size_scale"   // Float, 0.85–1.3

    // Weather (Open-Meteo, no key). Default: New Delhi.
    const val KEY_WEATHER_CITY = "weather_city"
    const val KEY_WEATHER_LAT = "weather_lat"
    const val KEY_WEATHER_LON = "weather_lon"
    const val KEY_WEATHER_TEMP = "weather_temp_c"
    const val KEY_WEATHER_CODE = "weather_code"
    const val KEY_WEATHER_WIND_SPEED = "weather_wind_speed_kmh"
    const val KEY_WEATHER_WIND_DIR = "weather_wind_dir_deg"
    const val KEY_WEATHER_UPDATED_AT = "weather_updated_at"
    const val KEY_WEATHER_IS_SAMPLE = "weather_is_sample"

    // Countdown, per widget id
    fun countdownTargetKey(id: Int) = "countdown_target_$id"
    fun countdownLabelKey(id: Int) = "countdown_label_$id"

    // Notes / to-do (3 slots)
    const val KEY_NOTE_0 = "note_0"
    const val KEY_NOTE_1 = "note_1"
    const val KEY_NOTE_2 = "note_2"

    // Steps (today's count, persisted so the widget survives a reboot)
    const val KEY_STEPS_DATE = "steps_date"       // yyyy-MM-dd
    const val KEY_STEPS_TODAY = "steps_today"
    const val KEY_STEPS_BASELINE = "steps_baseline"
    const val KEY_STEPS_AVAILABLE = "steps_available"
    const val KEY_STEPS_GOAL = "steps_goal"

    const val DEFAULT_ACCENT = 0xFFF2500E.toInt() // WidgetHub orange
    const val DEFAULT_TEXT_SCALE = 1.0f
    const val DEFAULT_CITY = "New Delhi"
    const val DEFAULT_LAT = 28.6139f
    const val DEFAULT_LON = 77.2090f
    const val DEFAULT_STEPS_GOAL = 10_000

    /** The 8 accent colours offered in the app. */
    val ACCENTS: List<Int> = listOf(
        0xFFF2500E.toInt(), // Orange (default)
        0xFF1A1A1A.toInt(), // Ink black
        0xFF2563EB.toInt(), // Blue
        0xFF059669.toInt(), // Green
        0xFFDB2777.toInt(), // Pink
        0xFF7C3AED.toInt(), // Purple
        0xFFB45309.toInt(), // Amber
        0xFF0891B2.toInt(), // Teal
    )

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun accent(context: Context): Int =
        prefs(context).getInt(KEY_ACCENT, DEFAULT_ACCENT)

    fun textScale(context: Context): Float =
        prefs(context).getFloat(KEY_TEXT_SCALE, DEFAULT_TEXT_SCALE)

    fun setAccent(context: Context, color: Int) =
        prefs(context).edit { putInt(KEY_ACCENT, color) }

    fun setTextScale(context: Context, scale: Float) =
        prefs(context).edit { putFloat(KEY_TEXT_SCALE, scale) }

    fun notes(context: Context): List<String> {
        val p = prefs(context)
        return listOf(
            p.getString(KEY_NOTE_0, "") ?: "",
            p.getString(KEY_NOTE_1, "") ?: "",
            p.getString(KEY_NOTE_2, "") ?: "",
        )
    }

    fun setNotes(context: Context, notes: List<String>) {
        prefs(context).edit {
            putString(KEY_NOTE_0, notes.getOrNull(0) ?: "")
            putString(KEY_NOTE_1, notes.getOrNull(1) ?: "")
            putString(KEY_NOTE_2, notes.getOrNull(2) ?: "")
        }
    }
}
