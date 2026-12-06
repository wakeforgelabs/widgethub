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

    // Favorites (hearted widget ids) + bokeh theme (v1.2).
    const val KEY_FAVORITES = "favorite_widget_ids" // StringSet of catalog ids
    const val KEY_THEME = "bokeh_theme"             // "lavender" | "peach" | "mint"

    // Water intake (v1.2): glasses drunk today + date, so the count resets daily.
    const val KEY_WATER_DATE = "water_date"         // yyyy-MM-dd
    const val KEY_WATER_GLASSES = "water_glasses"
    const val KEY_WATER_TARGET = "water_target"     // glasses per day, default 8

    // Habit streak (v1.2): habit name + last day marked done + current streak.
    const val KEY_HABIT_NAME = "habit_name"
    const val KEY_HABIT_LAST_DONE = "habit_last_done" // yyyy-MM-dd
    const val KEY_HABIT_STREAK = "habit_streak"

    // Quick Dial (v1.2): contact picked in the config activity (per widget id).
    // Per-widget display style: "3d" (depth/shadow, default), "simple", "minimal".
    // v1.3: "sketch" (hand-drawn paper) — the default for the Notes family.
    const val STYLE_3D = "3d"
    const val STYLE_SIMPLE = "simple"
    const val STYLE_MINIMAL = "minimal"
    const val STYLE_SKETCH = "sketch"
    fun widgetStyleKey(widgetId: String) = "widget_style_$widgetId"
    fun widgetStyle(context: Context, widgetId: String): String =
        prefs(context).getString(widgetStyleKey(widgetId), STYLE_3D) ?: STYLE_3D
    fun widgetStyle(context: Context, widgetId: String, default: String): String =
        prefs(context).getString(widgetStyleKey(widgetId), default) ?: default
    // Notes / Quick Note / Sketch Checklist default to the Sketch style.
    fun notesStyle(context: Context, widgetId: String): String =
        widgetStyle(context, widgetId, STYLE_SKETCH)
    fun setWidgetStyle(context: Context, widgetId: String, style: String) =
        prefs(context).edit { putString(widgetStyleKey(widgetId), style) }

    // v1.9: per-widget time format for digital clocks: "system" (follow
    // the phone setting, default), "12" or "24". Keyed by catalog id,
    // same pattern as widget_style_<id>.
    const val TIME_FORMAT_SYSTEM = "system"
    const val TIME_FORMAT_12 = "12"
    const val TIME_FORMAT_24 = "24"
    fun widgetTimeFormatKey(widgetId: String) = "widget_time_format_$widgetId"
    fun widgetTimeFormat(context: Context, widgetId: String): String =
        prefs(context).getString(widgetTimeFormatKey(widgetId), TIME_FORMAT_SYSTEM)
            ?: TIME_FORMAT_SYSTEM
    fun setWidgetTimeFormat(context: Context, widgetId: String, format: String) =
        prefs(context).edit { putString(widgetTimeFormatKey(widgetId), format) }

    // v2.0: Screen Time digit style — "classic" (default, clean bold
    // TextView numbers, now larger) or one of the AOD num-clock glyph
    // styles (same PNG digit sheets as the AOD chunky/playful/sage
    // faces). Picked on the widget's detail screen.
    const val KEY_SCREEN_TIME_STYLE = "screen_time_style"
    const val SCREEN_TIME_CLASSIC = "classic"
    const val SCREEN_TIME_CHUNKY = "chunky"
    const val SCREEN_TIME_PLAYFUL = "playful"
    const val SCREEN_TIME_SAGE = "sage"
    fun screenTimeStyle(context: Context): String =
        prefs(context).getString(KEY_SCREEN_TIME_STYLE, SCREEN_TIME_CLASSIC)
            ?: SCREEN_TIME_CLASSIC
    fun setScreenTimeStyle(context: Context, style: String) =
        prefs(context).edit { putString(KEY_SCREEN_TIME_STYLE, style) }

    // v2.0: per-widget clock face colour + shadow (#8). Tint is an ARGB
    // int, 0 = the face's own colours (default). Shadow is off by
    // default. Stored per widget, picked on the detail screen; applied
    // by WidgetUtils.styleClockBitmap at draw time.
    fun widgetTintKey(widgetId: String) = "widget_tint_$widgetId"
    fun widgetShadowKey(widgetId: String) = "widget_shadow_$widgetId"
    fun widgetOutlineKey(widgetId: String) = "widget_outline_$widgetId"
    fun widgetTint(context: Context, widgetId: String): Int =
        prefs(context).getInt(widgetTintKey(widgetId), 0)
    fun setWidgetTint(context: Context, widgetId: String, color: Int) =
        prefs(context).edit { putInt(widgetTintKey(widgetId), color) }
    fun widgetShadow(context: Context, widgetId: String): Boolean =
        prefs(context).getBoolean(widgetShadowKey(widgetId), false)
    fun setWidgetShadow(context: Context, widgetId: String, on: Boolean) =
        prefs(context).edit { putBoolean(widgetShadowKey(widgetId), on) }
    fun widgetOutline(context: Context, widgetId: String): Boolean =
        prefs(context).getBoolean(widgetOutlineKey(widgetId), false)
    fun setWidgetOutline(context: Context, widgetId: String, outline: Boolean) =
        prefs(context).edit { putBoolean(widgetOutlineKey(widgetId), outline) }
    /** True when this widget must render hours 00-23. "system" follows
     *  the phone setting (DateFormat.is24HourFormat), so a widget added
     *  on a 12-hour phone shows 12-hour time until the user picks
     *  otherwise on its detail screen. */
    fun is24Hour(context: Context, widgetId: String): Boolean =
        when (widgetTimeFormat(context, widgetId)) {
            TIME_FORMAT_24 -> true
            TIME_FORMAT_12 -> false
            else -> android.text.format.DateFormat.is24HourFormat(context)
        }

    fun quickDialNameKey(id: Int) = "quick_dial_name_$id"
    fun quickDialNumberKey(id: Int) = "quick_dial_number_$id"

    // Steps (today's count, persisted so the widget survives a reboot)
    const val KEY_STEPS_DATE = "steps_date"       // yyyy-MM-dd
    const val KEY_STEPS_TODAY = "steps_today"
    const val KEY_STEPS_BASELINE = "steps_baseline"
    const val KEY_STEPS_AVAILABLE = "steps_available"
    const val KEY_STEPS_GOAL = "steps_goal"

    // Music source key REMOVED in v1.2: WidgetHub no longer plays music
    // itself — widgets only control the active external session, and open
    // the phone's music app when nothing is playing (see WidgetUtils).

    // Nothing widgets: CPU samples (last 12, comma-separated), Pomodoro
    // session end (epoch ms, 0 = not running), fidget spinner angle.
    const val KEY_CPU_SAMPLES = "nothing_cpu_samples"
    const val KEY_POMODORO_END = "nothing_pomodoro_end_ms"
    const val KEY_POMODORO_MIN = "nothing_pomodoro_min"

    fun pomodoroMinutes(context: Context): Int =
        prefs(context).getInt(KEY_POMODORO_MIN, 25).coerceIn(1, 180)

    fun setPomodoroMinutes(context: Context, minutes: Int) =
        prefs(context).edit { putInt(KEY_POMODORO_MIN, minutes.coerceIn(1, 180)) }
    const val KEY_FIDGET_ANGLE = "nothing_fidget_angle"

    // Tools (v1.1): checklist items ("a|b|c") + done bitmask ("101"),
    // calculator state, torch, stopwatch, timer, last clipboard text.
    const val KEY_CHECK_ITEMS = "checklist_items"
    const val KEY_CHECK_DONE = "checklist_done"
    const val KEY_CALC_DISPLAY = "calc_display"
    const val KEY_CALC_ACC = "calc_acc"
    const val KEY_CALC_OP = "calc_op"
    const val KEY_CALC_FRESH = "calc_fresh"
    const val KEY_TORCH_ON = "torch_on"
    const val KEY_SW_BASE = "stopwatch_base_ms"
    const val KEY_SW_OFFSET = "stopwatch_offset_ms"
    const val KEY_SW_RUNNING = "stopwatch_running"
    const val KEY_TIMER_MINUTES = "timer_minutes"
    const val KEY_TIMER_END = "timer_end_ms"
    const val KEY_TIMER_RUNNING = "timer_running"
    const val KEY_TIMER_REMAIN = "timer_remain_ms"
    const val KEY_LAST_CLIP = "last_clipboard"

    // v1.3 tools: network-speed sampling (TrafficStats deltas), data-usage
    // daily baseline (TrafficStats counts since boot), sketch-checklist done.
    const val KEY_NET_LAST_RX = "net_last_rx"
    const val KEY_NET_LAST_TX = "net_last_tx"
    const val KEY_NET_LAST_TIME = "net_last_time_ms"
    const val KEY_DATA_DATE = "data_usage_date" // yyyy-MM-dd of the baseline
    const val KEY_DATA_BASE_MOBILE = "data_base_mobile"
    const val KEY_DATA_BASE_TOTAL = "data_base_total"
    const val KEY_SKETCH_CHECK_DONE = "sketch_checklist_done" // "000"

    // v2.1: the Photo Frame no longer cycles photos (tap picks one
    // instead) — KEY_PHOTO_INDEX was removed with the cycle path.
    // WidgetHub's own widgets (v1.1): daily quote day.

    // v1.7: permission trampoline — per-permission "asked before" flag, so
    // a permanently denied permission goes straight to system settings.
    const val KEY_PERMISSION_ASKED_PREFIX = "perm_asked_"
    const val KEY_QUOTE_DAY = "quote_day"
    const val KEY_QUOTE_INDEX = "quote_index"

    // v1.6: exact-alarm nudge card on the Home tab — shown while the
    // Alarms & reminders permission is missing, until dismissed once.
    const val KEY_EXACT_ALARM_NUDGE_DISMISSED = "exact_alarm_nudge_dismissed"

    fun exactAlarmNudgeDismissed(context: Context): Boolean =
        prefs(context).getBoolean(KEY_EXACT_ALARM_NUDGE_DISMISSED, false)

    fun setExactAlarmNudgeDismissed(context: Context, dismissed: Boolean) =
        prefs(context).edit { putBoolean(KEY_EXACT_ALARM_NUDGE_DISMISSED, dismissed) }

    // v1.9: battery gate on app open — the user has decided (allowed or
    // skipped) once, so the gate never nags on every launch. The grant
    // itself is a system setting (PowerManager), not a pref — this flag
    // only records that the user made a choice.
    // v2.0: the blocking gate is GONE (Jeetu: permissions must never
    // block app entry). The flag stays for backwards compatibility —
    // old installs already have it set — but nothing reads it anymore.
    const val KEY_BATTERY_GATE_DECIDED = "battery_gate_decided"

    fun batteryGateDecided(context: Context): Boolean =
        prefs(context).getBoolean(KEY_BATTERY_GATE_DECIDED, false)

    fun setBatteryGateDecided(context: Context, decided: Boolean) =
        prefs(context).edit { putBoolean(KEY_BATTERY_GATE_DECIDED, decided) }

    // v2.0: splash + permission-cards onboarding (replaces the battery
    // gate). One card per permission; each card's decision (allowed or
    // skipped) is remembered separately, so a granted or skipped card is
    // never asked again on the next app open. The user can change any
    // decision later from Profile > Permissions.
    const val KEY_ONBOARDING_DONE = "onboarding_done"
    const val KEY_ONBOARD_SKIPPED_PREFIX = "onboard_skipped_"

    // v2.1: Always On Display, set like other AOD apps — pick a face,
    // grant "Display over other apps", turn the service on. The service
    // wakes the phone on screen-off and shows the chosen face over the
    // lock screen (AodModeActivity). The face id is the single source of
    // truth for what the lock screen shows; the timeout turns the AOD
    // off again so the screen can sleep (0 = never, stays on).
    const val KEY_AOD_ENABLED = "aod_enabled"
    const val KEY_AOD_FACE_ID = "aod_face_id"
    const val KEY_AOD_TIMEOUT_MIN = "aod_timeout_min"
    const val KEY_AOD_TIMEOUT_SEC = "aod_timeout_sec"
    const val KEY_AOD_CLOCK_SCALE = "aod_clock_scale"
    const val DEFAULT_AOD_FACE_ID = "aod_sage_stacked"
    const val DEFAULT_AOD_TIMEOUT_MIN = 10
    const val DEFAULT_AOD_TIMEOUT_SEC = 15
    const val DEFAULT_AOD_CLOCK_SCALE = 1.0f

    fun isAodEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AOD_ENABLED, false)

    fun setAodEnabled(context: Context, enabled: Boolean) =
        prefs(context).edit { putBoolean(KEY_AOD_ENABLED, enabled) }

    fun aodFaceId(context: Context): String =
        prefs(context).getString(KEY_AOD_FACE_ID, DEFAULT_AOD_FACE_ID)
            ?: DEFAULT_AOD_FACE_ID

    fun setAodFaceId(context: Context, faceId: String) =
        prefs(context).edit { putString(KEY_AOD_FACE_ID, faceId) }

    fun aodTimeoutMin(context: Context): Int =
        prefs(context).getInt(KEY_AOD_TIMEOUT_MIN, DEFAULT_AOD_TIMEOUT_MIN)

    fun setAodTimeoutMin(context: Context, minutes: Int) =
        prefs(context).edit { putInt(KEY_AOD_TIMEOUT_MIN, minutes) }

    fun aodTimeoutSec(context: Context): Int =
        prefs(context).getInt(KEY_AOD_TIMEOUT_SEC, DEFAULT_AOD_TIMEOUT_SEC)

    fun setAodTimeoutSec(context: Context, seconds: Int) =
        prefs(context).edit { putInt(KEY_AOD_TIMEOUT_SEC, seconds) }

    // AOD loop fix (2026-12-07): when the AOD timeout turns the screen
    // off with DevicePolicyManager.lockNow(), the SCREEN_OFF that
    // follows must NOT relaunch the AOD — that is the loop. The service
    // reads this timestamp on screen-off and skips the launch for a
    // few seconds after a timeout lock. 0 = no timeout lock happened.
    const val KEY_AOD_TIMEOUT_LOCK_AT = "aod_timeout_lock_at"

    fun aodTimeoutLockAt(context: Context): Long =
        prefs(context).getLong(KEY_AOD_TIMEOUT_LOCK_AT, 0L)

    fun setAodTimeoutLockAt(context: Context, at: Long) =
        prefs(context).edit { putLong(KEY_AOD_TIMEOUT_LOCK_AT, at) }

    fun aodClockScale(context: Context): Float =
        prefs(context).getFloat(KEY_AOD_CLOCK_SCALE, DEFAULT_AOD_CLOCK_SCALE)
            .coerceIn(0.6f, 1.4f)

    fun setAodClockScale(context: Context, scale: Float) =
        prefs(context).edit { putFloat(KEY_AOD_CLOCK_SCALE, scale.coerceIn(0.6f, 1.4f)) }

    // v2.1: Photo Frame — the photo the user CHOSE for one widget
    // instance (tap the widget, pick an image). Stored per appWidgetId
    // as the content Uri string, with a persistable Uri permission taken
    // at pick time so it survives a reboot. Empty = no choice yet, the
    // frame shows the newest gallery photo instead.
    fun photoFrameUriKey(appWidgetId: Int) = "photo_frame_uri_$appWidgetId"

    fun photoFrameUri(context: Context, appWidgetId: Int): String? =
        prefs(context).getString(photoFrameUriKey(appWidgetId), null)

    fun setPhotoFrameUri(context: Context, appWidgetId: Int, uri: String?) {
        prefs(context).edit {
            if (uri == null) remove(photoFrameUriKey(appWidgetId))
            else putString(photoFrameUriKey(appWidgetId), uri)
        }
    }

    fun onboardingDone(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingDone(context: Context, done: Boolean) =
        prefs(context).edit { putBoolean(KEY_ONBOARDING_DONE, done) }

    fun onboardSkipped(context: Context, key: String): Boolean =
        prefs(context).getBoolean(KEY_ONBOARD_SKIPPED_PREFIX + key, false)

    fun setOnboardSkipped(context: Context, key: String, skipped: Boolean) =
        prefs(context).edit { putBoolean(KEY_ONBOARD_SKIPPED_PREFIX + key, skipped) }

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

    /** Bokeh themes (v1.2): soft pastel backgrounds for the app screens
     *  and the widget-preview area. Home-screen widgets themselves stay
     *  transparent — the theme never puts a block behind a widget. */
    val THEMES: List<Triple<String, String, Int>> = listOf(
        Triple("lavender", "Lavender Purple Bokeh", 0xFFF3F0FF.toInt()),
        Triple("peach", "Warm Peach-Pink Bokeh", 0xFFFFF1EC.toInt()),
        Triple("mint", "Mint Breeze Bokeh", 0xFFECF8F1.toInt()),
    )
    const val DEFAULT_THEME = "lavender"

    fun themeId(context: Context): String =
        prefs(context).getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME

    fun setTheme(context: Context, id: String) =
        prefs(context).edit { putString(KEY_THEME, id) }

    fun themeBackground(themeId: String): Int =
        THEMES.firstOrNull { it.first == themeId }?.third
            ?: THEMES[0].third

    /** Hearted widget ids (Favorites tab). */
    fun favorites(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    fun isFavorite(context: Context, widgetId: String): Boolean =
        favorites(context).contains(widgetId)

    fun setFavorite(context: Context, widgetId: String, favorite: Boolean) {
        val current = favorites(context).toMutableSet()
        if (favorite) current.add(widgetId) else current.remove(widgetId)
        prefs(context).edit { putStringSet(KEY_FAVORITES, current) }
    }

    fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // Stored accent 0 = follow the system (Material You dynamic colour,
    // Android 12+; older phones fall back to DEFAULT_ACCENT). MainActivity
    // resolves it; the app never stores a real colour 0.
    const val ACCENT_SYSTEM = 0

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
