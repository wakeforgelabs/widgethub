package com.widgethub.app

import android.content.ComponentName
import android.content.Context
import com.widgethub.app.widgets.ActivityWidget
import com.widgethub.app.widgets.AnalogDarkWidget
import com.widgethub.app.widgets.BannerMusicWidget
import com.widgethub.app.widgets.BluetoothToggleWidget
import com.widgethub.app.widgets.BrightnessWidget
import com.widgethub.app.widgets.CalculatorWidget
import com.widgethub.app.widgets.CapsuleMusicWidget
import com.widgethub.app.widgets.ChecklistWidget
import com.widgethub.app.widgets.DailyQuoteWidget
import com.widgethub.app.widgets.AnalogDateWidget
import com.widgethub.app.widgets.AnalogRoman3DWidget
import com.widgethub.app.widgets.AnalogSunset3DWidget
import com.widgethub.app.widgets.AnalogScallopedDarkWidget
import com.widgethub.app.widgets.AnalogScallopedMintWidget
import com.widgethub.app.widgets.AnalogWhiteWidget
import com.widgethub.app.widgets.AodAnalogClockWidget
import com.widgethub.app.widgets.AodBatteryWidget
import com.widgethub.app.widgets.AodBinaryClockWidget
import com.widgethub.app.widgets.AodBlobAnalogWidget
import com.widgethub.app.widgets.AodBoldCondensedDateWidget
import com.widgethub.app.widgets.AodChunkyNumeralsWidget
import com.widgethub.app.widgets.AodDateClockWidget
import com.widgethub.app.widgets.AodDigitalClockWidget
import com.widgethub.app.widgets.AodEdgeClockWidget
import com.widgethub.app.widgets.AodMoonRingWidget
import com.widgethub.app.widgets.AodMusicWidget
import com.widgethub.app.widgets.AodNotesWidget
import com.widgethub.app.widgets.AodPlayfulHanddrawnWidget
import com.widgethub.app.widgets.AodSerifStackedWidget
import com.widgethub.app.widgets.AodWordClockWidget
import com.widgethub.app.widgets.BatteryWidget
import com.widgethub.app.widgets.CalendarWidget
import com.widgethub.app.widgets.ChunkyDateWidget
import com.widgethub.app.widgets.ChunkyDigitalWidget
import com.widgethub.app.widgets.CountdownWidget
import com.widgethub.app.widgets.DataUsageWidget
import com.widgethub.app.widgets.DateDayWidget
import com.widgethub.app.widgets.Digital3DBlockWidget
import com.widgethub.app.widgets.DigitalAurora3DWidget
import com.widgethub.app.widgets.DigitalClay3DWidget
import com.widgethub.app.widgets.DigitalCondensedOutlineWidget
import com.widgethub.app.widgets.DigitalDotAccentWidget
import com.widgethub.app.widgets.DigitalDotMatrixWidget
import com.widgethub.app.widgets.DigitalGlass3DWidget
import com.widgethub.app.widgets.DigitalGold3DWidget
import com.widgethub.app.widgets.DigitalMetal3DWidget
import com.widgethub.app.widgets.DigitalMinimal3DWidget
import com.widgethub.app.widgets.DigitalNeon3DWidget
import com.widgethub.app.widgets.DigitalOutlineNeon3DWidget
import com.widgethub.app.widgets.DigitalStencilBoldWidget
import com.widgethub.app.widgets.DigitalStripedRetroWidget
import com.widgethub.app.widgets.DigitalWood3DWidget
import com.widgethub.app.widgets.GlassBarMusicWidget
import com.widgethub.app.widgets.HabitStreakWidget
import com.widgethub.app.widgets.LineClockWidget
import com.widgethub.app.widgets.MinimalMusicWidget
import com.widgethub.app.widgets.MoonPhaseWidget
import com.widgethub.app.widgets.MoonPhaseProWidget
import com.widgethub.app.widgets.MusicWidget
import com.widgethub.app.widgets.NetworkSpeedWidget
import com.widgethub.app.widgets.PhotoFrameWidget
import com.widgethub.app.widgets.NotesWidget
import com.widgethub.app.widgets.NothingClipboardWidget
import com.widgethub.app.widgets.NothingCountdownWidget
import com.widgethub.app.widgets.NothingCpuWidget
import com.widgethub.app.widgets.NothingDotClockWidget
import com.widgethub.app.widgets.NothingFidgetWidget
import com.widgethub.app.widgets.NothingMusicWidget
import com.widgethub.app.widgets.NothingPomodoroWidget
import com.widgethub.app.widgets.NothingRedAnalogWidget
import com.widgethub.app.widgets.OutlineDigitalWidget
import com.widgethub.app.widgets.NothingRedBatteryWidget
import com.widgethub.app.widgets.NothingRedDotClockWidget
import com.widgethub.app.widgets.NothingRedOutlineDateWidget
import com.widgethub.app.widgets.NothingRedStepsWidget
import com.widgethub.app.widgets.NothingRedWeatherWidget
import com.widgethub.app.widgets.NothingSunriseWidget
import com.widgethub.app.widgets.NothingWorldClockWidget
import com.widgethub.app.widgets.PixelOutlineWidget
import com.widgethub.app.widgets.PixelSignatureBlueWidget
import com.widgethub.app.widgets.PixelSignatureMintWidget
import com.widgethub.app.widgets.PixelSignaturePinkWidget
import com.widgethub.app.widgets.PixelSignatureWhiteWidget
import com.widgethub.app.widgets.PixelSignatureWidget
import com.widgethub.app.widgets.PlayfulDateWidget
import com.widgethub.app.widgets.PlayfulAnalogWidget
import com.widgethub.app.widgets.QrCustomWidget
import com.widgethub.app.widgets.QrUpiWidget
import com.widgethub.app.widgets.QuickDialWidget
import com.widgethub.app.widgets.RetroPixelClockWidget
import com.widgethub.app.widgets.SageStackedClockWidget
import com.widgethub.app.widgets.SageAnalogWidget
import com.widgethub.app.widgets.SageDateWidget
import com.widgethub.app.widgets.ScreenTimeWidget
import com.widgethub.app.widgets.SearchWidget
import com.widgethub.app.widgets.ShortcutsWidget
import com.widgethub.app.widgets.SketchChecklistWidget
import com.widgethub.app.widgets.SoundModeWidget
import com.widgethub.app.widgets.SpotifyMusicWidget
import com.widgethub.app.widgets.SquareArtMusicWidget
import com.widgethub.app.widgets.StorageWidget
import com.widgethub.app.widgets.SunriseSunsetWidget
import com.widgethub.app.widgets.StopwatchWidget
import com.widgethub.app.widgets.StepsWidget
import com.widgethub.app.widgets.TapCounterWidget
import com.widgethub.app.widgets.QuickNoteWidget
import com.widgethub.app.widgets.RamMemoryWidget
import com.widgethub.app.widgets.TimerWidget
import com.widgethub.app.widgets.TodayAlarmWidget
import com.widgethub.app.widgets.TodayScheduleWidget
import com.widgethub.app.widgets.ToolsClipboardWidget
import com.widgethub.app.widgets.TorchWidget
import com.widgethub.app.widgets.VolumeControlWidget
import com.widgethub.app.widgets.WaterIntakeWidget
import com.widgethub.app.widgets.WeatherWidget
import com.widgethub.app.widgets.WifiToggleWidget
import com.widgethub.app.widgets.WindCompassWidget
import com.widgethub.app.widgets.YtMusicWidget
import com.widgethub.app.widgets.VinylMusicWidget

/**
 * Permission-first Add flow (v1.2): every widget declares what it needs,
 * in ONE place — this file. The detail screen lists them before adding,
 * and the Add button asks for them FIRST; the widget is only pinned after
 * everything is granted. Deny = no widget + a clear message saying which
 * permission is missing and why it is needed.
 *
 * Kinds:
 *  - RUNTIME: normal runtime permission (Activity Result API prompt).
 *  - SPECIAL: system special access — opens the system settings page for
 *    it (notification access, write settings, exact alarm, usage access);
 *    re-checked when the user comes back.
 *  - INFO_ONLY: declared in the manifest, never prompted (e.g. the
 *    foreground-service type for step counting). Shown in the list only.
 *  - optional = true: shown in the list but NEVER blocks adding (e.g.
 *    weather location — only needed if the user picks "Use my location").
 */
enum class PermissionKind { RUNTIME, SPECIAL, INFO_ONLY }

data class WidgetPermission(
    val permission: String? = null,   // Manifest permission (RUNTIME)
    val specialAction: String? = null, // Settings.ACTION_* (SPECIAL)
    val label: String,
    val reason: String,
    val minSdk: Int = 1,
    val maxSdk: Int = Int.MAX_VALUE,
    val kind: PermissionKind = PermissionKind.RUNTIME,
    val optional: Boolean = false,
)

private fun runtimePerm(
    permission: String,
    label: String,
    reason: String,
    minSdk: Int = 1,
    maxSdk: Int = Int.MAX_VALUE,
    optional: Boolean = false,
) = WidgetPermission(
    permission = permission, label = label, reason = reason,
    minSdk = minSdk, maxSdk = maxSdk, kind = PermissionKind.RUNTIME,
    optional = optional,
)

private fun specialPerm(action: String, label: String, reason: String) =
    WidgetPermission(
        specialAction = action, label = label, reason = reason,
        kind = PermissionKind.SPECIAL,
    )

private fun infoPerm(label: String, reason: String) =
    WidgetPermission(
        label = label, reason = reason, kind = PermissionKind.INFO_ONLY,
    )

/** Shared permission sets (one definition, used by every widget that needs them). */
private val STEP_PERMISSIONS = listOf(
    runtimePerm(
        android.Manifest.permission.ACTIVITY_RECOGNITION,
        "Step counting",
        "Android 10+ only delivers step events with this permission — without it the counter stays at 0.",
        minSdk = 29,
    ),
    infoPerm(
        "Background step service",
        "Declared in the manifest so steps keep counting — no prompt needed.",
    ),
)

private val MUSIC_CONTROL_PERMISSIONS = listOf(
    specialPerm(
        android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
        "Notification access",
        "Lets the widgets control Spotify / YT Music that is ALREADY playing (play/pause, next, previous, stop, track name and art).",
    ),
)

private val WEATHER_LOCATION_OPTIONAL = listOf(
    runtimePerm(
        android.Manifest.permission.ACCESS_FINE_LOCATION,
        "Location (optional)",
        "Only if you choose “Use my location” in the detail screen — the default city (New Delhi) needs no permission.",
        optional = true,
    ),
)

private val EXACT_ALARM_PERMISSION = listOf(
    specialPerm(
        android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        "Exact alarms",
        "Needed so the timer / countdown rings at the exact minute you set.",
    ),
)

/** One entry in the in-app widget catalogue. */
data class WidgetInfo(
    val id: String,
    val name: String,
    val description: String,
    val sizeLabel: String,      // e.g. "2 × 2"
    val category: Category,
    val previewRes: Int,        // drawable used in-app AND as picker previewImage
    val providerClass: Class<*>,
    val needsConfig: Boolean = false,
    val permissions: List<WidgetPermission> = emptyList(),
    val rating: Float = 0f,     // > 0 = shown in "Popular Widgets"
) {
    fun componentName(context: Context) = ComponentName(context, providerClass)
}

/**
 * Ten categories (v1.2, matching the reference app UI): Clocks is the
 * biggest, then Weather, Calendar, Battery, Health, Steps, Music, More
 * (tools), the Nothing section, and the AOD section last — kept separate,
 * never merged.
 */
enum class Category(val label: String) {
    CLOCK("Clock"),
    WEATHER("Weather"),
    CALENDAR("Calendar"),
    BATTERY("Battery"),
    HEALTH("Health"),
    STEPS("Steps"),
    MUSIC("Music"),
    MORE("More"),
    NOTHING("Nothing"),
    AOD("AOD"),
}

/**
 * The 100 widgets, in catalogue order. Preview drawables live in
 * res/drawable and are generated from the same drawing code / layout
 * values as the live widget, so the preview in the picker and the widget
 * on the home screen look the same. See tools/gen_previews.py.
 */
object WidgetCatalog {

    /** Digital clocks: faces that render the hour as digits (v1.9). Only
     *  these offer the Time format option (System default / 12-hour /
     *  24-hour) on their detail screen, and only these read the
     *  widget_time_format_<id> pref. Analog faces, date-only faces, the
     *  binary clock (hours are 0-23 by convention) and the word clock
     *  (words are inherently 12-hour) are not in this set. */
    val DIGITAL_CLOCK_IDS: Set<String> = setOf(
        "pixel_signature", "pixel_sig_blue", "retro_pixel", "pixel_outline",
        "digital_3d_block", "digital_neon_3d", "digital_glass_3d",
        "digital_metal_3d", "digital_clay_3d", "digital_minimal_3d",
        "digital_aurora_3d", "digital_gold_3d", "digital_outline_neon_3d",
        "digital_wood_3d",
        "digital_condensed_outline", "digital_dot_accent",
        "digital_stencil_bold", "digital_striped_retro", "digital_dot_matrix",
        "aod_digital_clock", "aod_date_clock", "aod_bold_condensed_date",
        "aod_playful_handdrawn", "aod_serif_stacked", "aod_sage_stacked",
        "aod_chunky_digital", "aod_outline_digital", "aod_edge_clock",
        "nothing_dot_clock", "nothing_world_clock",
        "nothing_red_dot_clock", "nothing_red_outline_date",
    )

    val all: List<WidgetInfo> = listOf(
        // ---------------------------------------------------------- Clocks (26)
        WidgetInfo(
            id = "line_clock",
            name = "Line Clock",
            description = "Thin minimal line clock — circle, ticks and hands floating on your wallpaper. No background, no block.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_line,
            providerClass = LineClockWidget::class.java,
        ),
        WidgetInfo(
            id = "date_day",
            name = "Date & Day",
            description = "Big day name with the full date — “Friday, 5 December”.",
            sizeLabel = "2 × 1",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_date_day,
            providerClass = DateDayWidget::class.java,
        ),
        WidgetInfo(
            id = "pixel_signature",
            name = "Pixel Signature",
            description = "Pixel's signature clock — huge bold stacked hours over minutes in your accent colour. No background at all.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_pixel_signature,
            providerClass = PixelSignatureWidget::class.java,
        ),
        WidgetInfo(
            id = "pixel_sig_blue",
            name = "Pixel Signature · Crystal Blue",
            description = "Huge bold stacked digits — light-blue fill with a white outline, like Pixel's signature clock on a dark crystal wallpaper. Transparent, no block.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_pixel_sig_blue,
            providerClass = PixelSignatureBlueWidget::class.java,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "retro_pixel",
            name = "Retro Pixel",
            description = "Stacked time in chunky 8-bit square pixels, amber phosphor. Transparent, no block.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_retro_pixel,
            providerClass = RetroPixelClockWidget::class.java,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "pixel_outline",
            name = "Pixel Outline",
            description = "Same huge stacked time, drawn as bold outlines in your accent colour. Or go bolder.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_pixel_outline,
            providerClass = PixelOutlineWidget::class.java,
        ),
        WidgetInfo(
            id = "analog_white",
            name = "Analog White",
            description = "Pixel-style white round face, accent-coloured 12 / 3 / 6 / 9, black hands. Follows your accent colour.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_white,
            providerClass = AnalogWhiteWidget::class.java,
        ),
        WidgetInfo(
            id = "analog_dark",
            name = "Analog Dark",
            description = "Dark round face with light numbers and hands and a mint second hand — made for dark wallpapers.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_dark,
            providerClass = AnalogDarkWidget::class.java,
        ),
        WidgetInfo(
            id = "analog_scalloped_dark",
            name = "Analog Scalloped Dark",
            description = "Dark face with a wavy scalloped rim, lavender hands and a pink dot at 9 o'clock.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_scalloped_dark,
            providerClass = AnalogScallopedDarkWidget::class.java,
        ),
        WidgetInfo(
            id = "analog_scalloped_mint",
            name = "Analog Scalloped Mint",
            description = "Pale mint face with a mint scalloped outline and white hands — soft and light.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_scalloped_mint,
            providerClass = AnalogScallopedMintWidget::class.java,
        ),
        WidgetInfo(
            id = "analog_date",
            name = "Analog + Date",
            description = "The thin line-clock face with the day and date underneath it.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_date,
            providerClass = AnalogDateWidget::class.java,
        ),
        WidgetInfo(
            id = "digital_3d_block",
            name = "3D Block Digital",
            description = "Chunky white digits extruded off dark slate blocks — real depth you can see from the front.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_3d_block,
            providerClass = Digital3DBlockWidget::class.java,
            rating = 4.9f,
        ),
        WidgetInfo(
            id = "digital_neon_3d",
            name = "Neon 3D Digital",
            description = "Hot-pink neon digits with a glow halo and magenta extrusion — bright, even on dark wallpapers.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_neon_3d,
            providerClass = DigitalNeon3DWidget::class.java,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "digital_glass_3d",
            name = "Glass 3D Digital",
            description = "Frosted glass panel with raised glossy digits and the date — the premium glass look, 4 wide.",
            sizeLabel = "4 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_glass_3d,
            providerClass = DigitalGlass3DWidget::class.java,
            rating = 4.9f,
        ),
        WidgetInfo(
            id = "digital_metal_3d",
            name = "Metal 3D Digital",
            description = "Brushed-metal digits with a silver gradient, white top bevel and dark-steel extrusion.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_metal_3d,
            providerClass = DigitalMetal3DWidget::class.java,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "digital_clay_3d",
            name = "Clay 3D Digital",
            description = "Soft pastel clay digits — puffy, rounded, with a big soft shadow. Cute and clearly 3D.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_clay_3d,
            providerClass = DigitalClay3DWidget::class.java,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "digital_minimal_3d",
            name = "Minimal 3D Digital",
            description = "Thin digits with one long soft shadow stretching down-right — minimal, but the depth is obvious.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_minimal_3d,
            providerClass = DigitalMinimal3DWidget::class.java,
            rating = 4.6f,
        ),
        WidgetInfo(
            id = "digital_aurora_3d",
            name = "Aurora 3D Digital",
            description = "Digits with an aurora gradient face — cyan over violet over pink — and deep-violet extrusion. Bright on dark wallpapers.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_aurora_3d,
            providerClass = DigitalAurora3DWidget::class.java,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "digital_gold_3d",
            name = "Gold 3D Digital",
            description = "Gold digits with a pale-to-deep gold gradient face and dark-gold extrusion — premium, warm, clearly 3D.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_gold_3d,
            providerClass = DigitalGold3DWidget::class.java,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "digital_outline_neon_3d",
            name = "Outline Neon 3D Digital",
            description = "Cyan neon outline digits with a glow halo and extrusion — all outline, no fill. Bright and light at the same time.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_outline_neon_3d,
            providerClass = DigitalOutlineNeon3DWidget::class.java,
        ),
        WidgetInfo(
            id = "digital_wood_3d",
            name = "Wood 3D Digital",
            description = "Warm wood-tone digits — light-to-deep wood gradient, darker wood edge, brown extrusion. Natural and clearly 3D.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_wood_3d,
            providerClass = DigitalWood3DWidget::class.java,
        ),
        WidgetInfo(
            id = "digital_condensed_outline",
            name = "Condensed Outline",
            description = "Ultra-tall narrow condensed digits drawn in a crisp outline.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_condensed_outline,
            providerClass = DigitalCondensedOutlineWidget::class.java,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "digital_dot_accent",
            name = "Chunky Dot Accent",
            description = "Heavy rounded digits accented with bright orange dots.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_dot_accent,
            providerClass = DigitalDotAccentWidget::class.java,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "digital_stencil_bold",
            name = "Stencil Bold",
            description = "Bold condensed digits with crisp geometric stencil cuts.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_stencil_bold,
            providerClass = DigitalStencilBoldWidget::class.java,
        ),
        WidgetInfo(
            id = "digital_striped_retro",
            name = "Striped Retro",
            description = "Bold italic display digits sliced with retro horizontal scanlines.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_striped_retro,
            providerClass = DigitalStripedRetroWidget::class.java,
        ),
        WidgetInfo(
            id = "digital_dot_matrix",
            name = "Dot Matrix",
            description = "5×7 LED dot-matrix HH:MM grid with lit and dim dots.",
            sizeLabel = "4 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_digital_dot_matrix,
            providerClass = DigitalDotMatrixWidget::class.java,
            rating = 4.9f,
        ),
        WidgetInfo(
            id = "analog_roman_3d",
            name = "Roman 3D Analog",
            description = "Ivory face, gold ring, Roman numerals XII / III / VI / IX, dark hands with 3D shadows and a gold second hand.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_roman_3d,
            providerClass = AnalogRoman3DWidget::class.java,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "analog_sunset_3d",
            name = "Sunset 3D Analog",
            description = "Warm gradient face — amber over rose over dusk violet — with white hands and a gold second hand. The only gradient analog.",
            sizeLabel = "2 × 2",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_analog_sunset_3d,
            providerClass = AnalogSunset3DWidget::class.java,
        ),
        // --------------------------------------------------------- Weather (5)
        WidgetInfo(
            id = "weather_minimal",
            name = "Weather",
            description = "Temperature, condition and city. Live from Open-Meteo when online, clearly-labelled sample data when offline.",
            sizeLabel = "2 × 1",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_weather_minimal,
            providerClass = WeatherWidget::class.java,
            permissions = WEATHER_LOCATION_OPTIONAL,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "wind_compass",
            name = "Wind Compass",
            description = "Bold frosted compass with a filled-arrow wind needle, speed and direction. Live from Open-Meteo, sample fallback offline.",
            sizeLabel = "2 × 2",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_wind_compass,
            providerClass = WindCompassWidget::class.java,
            permissions = WEATHER_LOCATION_OPTIONAL,
        ),
        WidgetInfo(
            id = "moon_phase",
            name = "Moon Phase",
            description = "Tonight's moon — phase name and how much is lit, computed from the real lunar cycle. No internet needed.",
            sizeLabel = "2 × 2",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_moon_phase,
            providerClass = MoonPhaseWidget::class.java,
        ),
        WidgetInfo(
            id = "moon_phase_pro",
            name = "Moon Phase Pro",
            description = "The fuller moon widget — a large moon disc plus phase name, illumination % and moon age in days, all computed from the real lunar cycle. No internet needed.",
            sizeLabel = "4 × 2",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_moon_phase_pro,
            providerClass = MoonPhaseProWidget::class.java,
        ),
        WidgetInfo(
            id = "sunrise_sunset",
            name = "Sunrise / Sunset",
            description = "A sun arc over the horizon with the sun's position right now, today's sunrise and sunset times and the daylight length — computed on-device for your city, no internet needed.",
            sizeLabel = "4 × 2",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_sunrise_sunset,
            providerClass = SunriseSunsetWidget::class.java,
            permissions = WEATHER_LOCATION_OPTIONAL,
        ),
        // -------------------------------------------------------- Calendar (4)
        WidgetInfo(
            id = "calendar_mini",
            name = "Calendar Mini",
            description = "This month at a glance. Today is highlighted with your accent colour.",
            sizeLabel = "3 × 2",
            category = Category.CALENDAR,
            previewRes = R.drawable.preview_calendar_mini,
            providerClass = CalendarWidget::class.java,
        ),
        WidgetInfo(
            id = "countdown",
            name = "Countdown",
            description = "Days left to your date — birthday, exam, trip. Pick the date when you add it.",
            sizeLabel = "2 × 1",
            category = Category.CALENDAR,
            previewRes = R.drawable.preview_countdown,
            providerClass = CountdownWidget::class.java,
            needsConfig = true,
            permissions = EXACT_ALARM_PERMISSION,
        ),
        WidgetInfo(
            id = "today_alarm",
            name = "Today + Next Alarm",
            description = "Today's date and your next real alarm (from the system, whatever app set it). Tap to open the Clock app.",
            sizeLabel = "2 × 1",
            category = Category.CALENDAR,
            previewRes = R.drawable.preview_today_alarm,
            providerClass = TodayAlarmWidget::class.java,
        ),
        WidgetInfo(
            id = "today_schedule",
            name = "Today's Schedule",
            description = "Today's real calendar events with times — straight from the phone's calendar. Empty days say so honestly.",
            sizeLabel = "2 × 2",
            category = Category.CALENDAR,
            previewRes = R.drawable.preview_today_schedule,
            providerClass = TodayScheduleWidget::class.java,
            permissions = listOf(
                runtimePerm(
                    android.Manifest.permission.READ_CALENDAR,
                    "Calendar access",
                    "Needed to read today's events from the phone's calendar.",
                ),
            ),
        ),
        // --------------------------------------------------------- Battery (1)
        WidgetInfo(
            id = "battery_ring",
            name = "Battery Ring",
            description = "Battery percentage in a thin ring. Reads the real battery level — no fake numbers.",
            sizeLabel = "2 × 2",
            category = Category.BATTERY,
            previewRes = R.drawable.preview_battery_ring,
            providerClass = BatteryWidget::class.java,
        ),
        // ---------------------------------------------------------- Health (3)
        WidgetInfo(
            id = "activity",
            name = "Activity",
            description = "Today's steps, distance and calories in one widget — all estimated from the real step sensor, never faked.",
            sizeLabel = "2 × 2",
            category = Category.HEALTH,
            previewRes = R.drawable.preview_activity,
            providerClass = ActivityWidget::class.java,
            permissions = STEP_PERMISSIONS,
        ),
        WidgetInfo(
            id = "water_intake",
            name = "Water Intake",
            description = "Tap a glass every time you drink — real count saved on the phone, daily target of 8 glasses, resets every morning.",
            sizeLabel = "2 × 2",
            category = Category.HEALTH,
            previewRes = R.drawable.preview_water_intake,
            providerClass = WaterIntakeWidget::class.java,
        ),
        WidgetInfo(
            id = "habit_streak",
            name = "Habit Streak",
            description = "One habit, one tap a day. The streak counts real consecutive days — miss a day and it restarts honestly.",
            sizeLabel = "2 × 2",
            category = Category.HEALTH,
            previewRes = R.drawable.preview_habit_streak,
            providerClass = HabitStreakWidget::class.java,
            needsConfig = true,
        ),
        // ----------------------------------------------------------- Steps (1)
        WidgetInfo(
            id = "steps_ring",
            name = "Steps Ring",
            description = "Today's steps in a ring towards your daily goal. Needs a step-counter sensor — if this phone has none, it says so instead of faking a number.",
            sizeLabel = "2 × 2",
            category = Category.STEPS,
            previewRes = R.drawable.preview_steps_ring,
            providerClass = StepsWidget::class.java,
            permissions = STEP_PERMISSIONS,
        ),
        // ----------------------------------------------------------- Music (6)
        WidgetInfo(
            id = "music_player",
            name = "Music Player",
            description = "Song title, artist, progress and prev / play / next / stop. Controls whatever is playing in Spotify, YT Music or any player — tap when nothing is playing and your music app opens.",
            sizeLabel = "4 × 1",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_player,
            providerClass = MusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "music_spotify",
            name = "Music · Spotify Style",
            description = "Big album-art banner, song + artist, progress bar, prev / play / next / stop. Green accent. Controls the Spotify app that is already playing — tap when nothing is playing and your music app opens.",
            sizeLabel = "4 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_spotify,
            providerClass = SpotifyMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "music_yt",
            name = "Music · YT Music Style",
            description = "Big thumbnail banner, song + artist, progress, controls. Red accent. Controls the YT Music app that is already playing — tap when nothing is playing and your music app opens.",
            sizeLabel = "4 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_yt,
            providerClass = YtMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "music_minimal",
            name = "Music · Minimal",
            description = "Small transparent player — just the song name and prev / play / next / stop. Controls the app that is already playing.",
            sizeLabel = "4 × 1",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_minimal,
            providerClass = MinimalMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "music_banner",
            name = "Music · Big Banner",
            description = "The whole widget is the album art (or an accent placeholder when the song has none), with the song and white controls overlaid at the bottom.",
            sizeLabel = "4 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_banner,
            providerClass = BannerMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "music_vinyl",
            name = "Music · Vinyl",
            description = "A round vinyl disc with the album art as its label, song + artist below, and the usual controls. The disc is a still image — widgets can't spin.",
            sizeLabel = "2 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_vinyl,
            providerClass = VinylMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "music_capsule",
            name = "Music · Dynamic Pill",
            description = "Floating capsule player with circular album art, track info, and compact controls.",
            sizeLabel = "4 × 1",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_capsule,
            providerClass = CapsuleMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
            rating = 4.9f,
        ),
        WidgetInfo(
            id = "music_square_art",
            name = "Music · Square Art",
            description = "2×2 album-art square with translucent bottom controls for play/pause and next.",
            sizeLabel = "2 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_square_art,
            providerClass = SquareArtMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "music_glass_bar",
            name = "Music · Glass Bar",
            description = "Clean horizontal bar with album art, track progress bar, and playback controls.",
            sizeLabel = "4 × 1",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_glass_bar,
            providerClass = GlassBarMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        // ------------------------------------------------------------- More (24)
        WidgetInfo(
            id = "qr_upi",
            name = "GPay / UPI QR",
            description = "Scannable UPI payment QR code right on your home screen — tap to set your UPI ID.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_qr_upi,
            providerClass = QrUpiWidget::class.java,
            needsConfig = true,
            rating = 4.9f,
        ),
        WidgetInfo(
            id = "qr_custom",
            name = "Quick QR Code",
            description = "Generate a scannable QR code for any link, Wi-Fi password, or contact text.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_qr_custom,
            providerClass = QrCustomWidget::class.java,
            needsConfig = true,
            rating = 4.8f,
        ),
        WidgetInfo(
            id = "tap_counter",
            name = "Tap Counter",
            description = "Simple +1 / Reset counter right on your home screen for daily tracking.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tap_counter,
            providerClass = TapCounterWidget::class.java,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "search_bar",
            name = "Search Bar",
            description = "Tap and search Google. Nothing else — just a clean transparent bar.",
            sizeLabel = "4 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_search_bar,
            providerClass = SearchWidget::class.java,
        ),
        WidgetInfo(
            id = "notes_todo",
            name = "Notes / To-do",
            description = "Three quick notes on your home screen. Edit them in the app — the widget follows.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_notes_todo,
            providerClass = NotesWidget::class.java,
        ),
        WidgetInfo(
            id = "quick_note",
            name = "Quick Note",
            description = "One big note on the home screen. Tap anywhere to open the editor and write.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_quick_note,
            providerClass = QuickNoteWidget::class.java,
        ),
        WidgetInfo(
            id = "checklist",
            name = "Checklist",
            description = "Three tickable items. Tapping a row really ticks or unticks it.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_checklist,
            providerClass = ChecklistWidget::class.java,
        ),
        WidgetInfo(
            id = "sketch_checklist",
            name = "Sketch Checklist",
            description = "The same three tickable items, hand-drawn: pencil paper, wobbly borders, sketchy tick boxes. Tapping a row really ticks it.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_sketch_checklist,
            providerClass = SketchChecklistWidget::class.java,
            rating = 4.7f,
        ),
        WidgetInfo(
            id = "calculator",
            name = "Calculator",
            description = "A real working calculator on the home screen — digits, + − × ÷, =, C, backspace.",
            sizeLabel = "3 × 3",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_calculator,
            providerClass = CalculatorWidget::class.java,
        ),
        WidgetInfo(
            id = "torch",
            name = "Torch",
            description = "One tap turns the flashlight on/off for real. Needs the camera permission — asked before adding.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_torch,
            providerClass = TorchWidget::class.java,
            permissions = listOf(
                runtimePerm(
                    android.Manifest.permission.CAMERA,
                    "Camera",
                    "The flashlight is part of the camera — Android only switches it on with the camera permission.",
                ),
            ),
        ),
        WidgetInfo(
            id = "wifi",
            name = "Wi-Fi",
            description = "Shows the real Wi-Fi state. Android 10+ won't let an app switch Wi-Fi directly, so tapping opens the real Wi-Fi panel — no fake toggle.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_wifi,
            providerClass = WifiToggleWidget::class.java,
        ),
        WidgetInfo(
            id = "bluetooth",
            name = "Bluetooth",
            description = "Shows the real Bluetooth state. Android 13+ won't let an app switch it directly, so tapping opens the real Bluetooth panel — no fake toggle.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_bluetooth,
            providerClass = BluetoothToggleWidget::class.java,
        ),
        WidgetInfo(
            id = "stopwatch",
            name = "Stopwatch",
            description = "Start / pause / reset with live time — the launcher ticks it every second by itself.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_stopwatch,
            providerClass = StopwatchWidget::class.java,
        ),
        WidgetInfo(
            id = "timer",
            name = "Timer",
            description = "Set minutes, start the countdown — the phone's alarm sound plays when it hits zero.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_timer,
            providerClass = TimerWidget::class.java,
            permissions = EXACT_ALARM_PERMISSION,
        ),
        WidgetInfo(
            id = "sound_mode",
            name = "Sound Mode",
            description = "One tap cycles Ring → Vibrate → Silent → Ring, for real. Always shows the phone's actual mode.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_sound_mode,
            providerClass = SoundModeWidget::class.java,
        ),
        WidgetInfo(
            id = "brightness",
            name = "Brightness",
            description = "Real screen brightness % with − / + buttons. Asked before adding — needs “modify system settings”, granted on the system page.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_brightness,
            providerClass = BrightnessWidget::class.java,
            permissions = listOf(
                specialPerm(
                    android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS,
                    "Modify system settings",
                    "Needed to change the screen brightness from the widget — granted on the system settings page.",
                ),
            ),
        ),
        WidgetInfo(
            id = "shortcuts",
            name = "Quick Shortcuts",
            description = "Camera, Gallery, Settings and Clock — one tap each, real system intents.",
            sizeLabel = "4 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_shortcuts,
            providerClass = ShortcutsWidget::class.java,
        ),
        WidgetInfo(
            id = "tools_clipboard",
            name = "Clipboard",
            description = "Shows the last text you copied (captured while the app is open). Tap to save it as a note.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_tools_clipboard,
            providerClass = ToolsClipboardWidget::class.java,
        ),
        WidgetInfo(
            id = "storage",
            name = "Storage",
            description = "Real internal storage from the phone — used / total and free space. Tap opens storage settings.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_storage,
            providerClass = StorageWidget::class.java,
        ),
        WidgetInfo(
            id = "ram_memory",
            name = "RAM / Memory",
            description = "Real RAM use from the phone — used / total and free, in a 3D ring. Tap opens app settings.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_ram_memory,
            providerClass = RamMemoryWidget::class.java,
        ),
        WidgetInfo(
            id = "network_speed",
            name = "Network Speed",
            description = "Live download / upload speed from the phone's traffic counters. Tap to re-sample now.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_network_speed,
            providerClass = NetworkSpeedWidget::class.java,
        ),
        WidgetInfo(
            id = "data_usage",
            name = "Data Usage",
            description = "Mobile + Wi-Fi data used today, from the phone's traffic counters. Tap opens data-usage settings.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_data_usage,
            providerClass = DataUsageWidget::class.java,
        ),
        WidgetInfo(
            id = "volume_control",
            name = "Volume Control",
            description = "Real media volume with − / + keys that adjust it for real. Tap the body for the system volume panel.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_volume_control,
            providerClass = VolumeControlWidget::class.java,
        ),
        WidgetInfo(
            id = "photo_frame",
            name = "Photo Frame",
            description = "Your own newest photo on the home screen. Tap cycles to the next one. Needs photo access — asked before adding.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_photo_frame,
            providerClass = PhotoFrameWidget::class.java,
            permissions = listOf(
                runtimePerm(
                    android.Manifest.permission.READ_MEDIA_IMAGES,
                    "Photo access",
                    "Needed to show your gallery photos on the home screen.",
                    minSdk = 33,
                ),
                runtimePerm(
                    android.Manifest.permission.READ_EXTERNAL_STORAGE,
                    "Photo access",
                    "Needed to show your gallery photos on the home screen.",
                    maxSdk = 32,
                ),
            ),
        ),
        WidgetInfo(
            id = "daily_quote",
            name = "Daily Quote",
            description = "One Hindi thought a day (Roman script), offline. Tap for the next one.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_daily_quote,
            providerClass = DailyQuoteWidget::class.java,
        ),
        WidgetInfo(
            id = "screen_time",
            name = "Screen Time",
            description = "Today's real screen-on time from the phone's usage stats — no estimates. Needs usage access, asked before adding.",
            sizeLabel = "2 × 2",
            category = Category.MORE,
            previewRes = R.drawable.preview_screen_time,
            providerClass = ScreenTimeWidget::class.java,
            permissions = listOf(
                specialPerm(
                    android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS,
                    "Usage access",
                    "Needed to read today's real screen time from usage stats.",
                ),
            ),
        ),
        WidgetInfo(
            id = "quick_dial",
            name = "Quick Dial",
            description = "One tap calls your favourite contact. Pick the contact when you add it.",
            sizeLabel = "2 × 1",
            category = Category.MORE,
            previewRes = R.drawable.preview_quick_dial,
            providerClass = QuickDialWidget::class.java,
            needsConfig = true,
            permissions = listOf(
                runtimePerm(
                    android.Manifest.permission.READ_CONTACTS,
                    "Contacts",
                    "Needed to pick the contact to call.",
                ),
            ),
        ),
        // ---------------------------------------------------------- Nothing (15)
        WidgetInfo(
            id = "nothing_dot_clock",
            name = "Nothing Dot Clock",
            description = "Black face, current time in Nothing's white dot-matrix digits. Everything stays inside the black block.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_dot_clock,
            providerClass = NothingDotClockWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_cpu",
            name = "Nothing CPU",
            description = "Live CPU %, chip model and temperature with a dot bar graph of recent usage. Real numbers from this phone.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_cpu,
            providerClass = NothingCpuWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_world_clock",
            name = "Nothing World Clock",
            description = "Kochi, New York and Dublin in one black bar — day/night icon, time, offset, and a day timeline.",
            sizeLabel = "4 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_world_clock,
            providerClass = NothingWorldClockWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_sunrise",
            name = "Nothing Sunrise",
            description = "Black face with a sun icon and today's sunrise time in dot digits — computed for your city, not a fixed sample.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_sunrise,
            providerClass = NothingSunriseWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_pomodoro",
            name = "Nothing Pomodoro",
            description = "PO / MO / DO / RO stacked in dot letters. Tap to start a 25-minute focus session — the time left shows in red.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_pomodoro,
            providerClass = NothingPomodoroWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_music",
            name = "Nothing Music",
            description = "Black minimal player with a readable dot-matrix song title and play / pause / stop buttons INSIDE the black block. Controls the app that is already playing.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_music,
            providerClass = NothingMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "nothing_clipboard",
            name = "Nothing Clipboard",
            description = "Black square, white lock, dot 'CLIPBOARD' text. Tap to open the quick-note editor.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_clipboard,
            providerClass = NothingClipboardWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_countdown",
            name = "Nothing Countdown",
            description = "Wide black pill counting down in dot-matrix DD:HH:MM:SS. Tap to pick your date — same date as the normal Countdown.",
            sizeLabel = "4 × 1",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_countdown,
            providerClass = NothingCountdownWidget::class.java,
            needsConfig = true,
            permissions = EXACT_ALARM_PERMISSION,
        ),
        WidgetInfo(
            id = "nothing_fidget",
            name = "Nothing Fidget",
            description = "The 3-lobe spinner from the Nothing set. Tap it and it spins +120° — widgets can't animate, so each tap jumps it round.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_fidget,
            providerClass = NothingFidgetWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_red_dot_clock",
            name = "Nothing Red Dot Clock",
            description = "Big white dot-matrix time with the date underneath and a red dot divider, on a black card.",
            sizeLabel = "4 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_red_dot_clock,
            providerClass = NothingRedDotClockWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_red_outline_date",
            name = "Nothing Red Outline Date",
            description = "Date in thin white outline type, time in solid red — THU 31ST 02:30 AM style.",
            sizeLabel = "4 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_red_outline_date,
            providerClass = NothingRedOutlineDateWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_red_analog",
            name = "Nothing Red Analog",
            description = "Black face, white ticks, red second hand, date in small white dots at the bottom.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_red_analog,
            providerClass = NothingRedAnalogWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_red_battery",
            name = "Nothing Red Battery",
            description = "Real battery percent in big white dots, a red battery icon filled to the level, and the STILL GOING STRONG tagline.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_red_battery,
            providerClass = NothingRedBatteryWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_red_steps",
            name = "Nothing Red Steps",
            description = "A dotted running figure with todays total steps in big white dots. Needs a step sensor — says so if the phone has none.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_red_steps,
            providerClass = NothingRedStepsWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_red_weather",
            name = "Nothing Red Weather",
            description = "Temperature in big red dots with a dotted sun icon, city and condition in white dots. Live when online, labelled sample when offline.",
            sizeLabel = "4 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_red_weather,
            providerClass = NothingRedWeatherWidget::class.java,
        ),
        // -------------------------------------------------------------- AOD (15)
        // Always On Display style (v1.4, v1.5): thin white lines/text, red
        // only as a small accent. v1.5: FULLY TRANSPARENT faces (no black
        // background) with a soft dark shadow under lines/text.
        WidgetInfo(
            id = "aod_digital_clock",
            name = "AOD Digital Clock",
            description = "Big thin white digits on a transparent face, small date line underneath — the classic Always On Display look.",
            sizeLabel = "4 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_digital_clock,
            providerClass = AodDigitalClockWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_analog_clock",
            name = "AOD Analog Clock",
            description = "Transparent face, thin white ring and hands, red second hand — minimal AOD analog.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_analog_clock,
            providerClass = AodAnalogClockWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_date_clock",
            name = "AOD Date Clock",
            description = "Big thin white outline digits on a transparent face, date line underneath.",
            sizeLabel = "4 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_date_clock,
            providerClass = AodDateClockWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_music",
            name = "AOD Music",
            description = "Transparent minimal player — song title, thin progress bar with a red fill, white controls. Controls the app that is already playing.",
            sizeLabel = "4 × 1",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_music,
            providerClass = AodMusicWidget::class.java,
            permissions = MUSIC_CONTROL_PERMISSIONS,
        ),
        WidgetInfo(
            id = "aod_battery",
            name = "AOD Battery",
            description = "Thin white ring with a red progress arc and the real battery % in white on a transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_battery,
            providerClass = AodBatteryWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_notes",
            name = "AOD Notes",
            description = "Your first three notes in thin white text inside a hairline frame on a transparent face. Tap to edit.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_notes,
            providerClass = AodNotesWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_moon_ring",
            name = "AOD Moon Ring",
            description = "Tonight's real moon inside a thin white date-dial ring on a transparent face, with phase name and illumination.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_moon_ring,
            providerClass = AodMoonRingWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_blob_analog",
            name = "AOD Blob Analog",
            description = "Scalloped blob outline with 'Sat 05' on top, thick white hour hand and light-grey minute hand.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_blob_analog,
            providerClass = AodBlobAnalogWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_bold_condensed_date",
            name = "AOD Bold Condensed Date",
            description = "Very large condensed bold digits — hour white, minute grey-blue — with SATURDAY and 12/5 stacked below, all left-aligned.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_bold_condensed_date,
            providerClass = AodBoldCondensedDateWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_playful_handdrawn",
            name = "AOD Playful Hand-Drawn",
            description = "Big cream hand-drawn digits on a transparent face, DECEMBER top right, the date in a circle, TODAY IS SATURDAY in a pill.",
            sizeLabel = "4 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_playful_handdrawn,
            providerClass = AodPlayfulHanddrawnWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_serif_stacked",
            name = "AOD Serif Stacked",
            description = "Elegant serif digits stacked — 10 in light blue-grey, 08 in light beige-pink — with 'Sat, 5 Dec' top left.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_serif_stacked,
            providerClass = AodSerifStackedWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_chunky_numerals",
            name = "AOD Chunky Numerals",
            description = "Big chunky rounded 12 / 3 / 6 / 9 in light grey, thick grey hour hand, thick cream minute hand, thin grey second hand.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_chunky_numerals,
            providerClass = AodChunkyNumeralsWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_sage_stacked",
            name = "AOD Iconic Green",
            description = "Heavy sage-green digits stacked — 10 over 05 — in the iconic style, drawn from image glyphs on a transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_sage_stacked,
            providerClass = SageStackedClockWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_playful_date",
            name = "AOD Playful Date",
            description = "Hand-drawn date face — DECEMBER in grey, the big cream date 05, weekday in an ink-on-grey pill. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_playful_date,
            providerClass = PlayfulDateWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_chunky_date",
            name = "AOD Chunky Date",
            description = "Chunky rounded date face — SATURDAY, the big date 05, DECEMBER — all in light grey. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_chunky_date,
            providerClass = ChunkyDateWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_playful_analog",
            name = "AOD Playful Analog",
            description = "Hand-drawn analog face — playful-cream 12/3/6/9, grey Sat, 5 Dec label, thick grey hour hand, cream minute hand, thin grey second hand. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_playful_analog,
            providerClass = PlayfulAnalogWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_chunky_digital",
            name = "AOD Chunky Digital",
            description = "Huge chunky-grey 10:08 with solid-dot colon, centred Sat, 5 Dec line below. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_chunky_digital,
            providerClass = ChunkyDigitalWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_sage_analog",
            name = "AOD Sage Analog",
            description = "Sage analog face — sage 12/3/6/9, sage Sat, 5 Dec label, sage hour and minute hands, thin grey second hand. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_sage_analog,
            providerClass = SageAnalogWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_sage_date",
            name = "AOD Sage Date",
            description = "Sage date face — DECEMBER, the big date 05, SATURDAY — all in sage green. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_sage_date,
            providerClass = SageDateWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_outline_digital",
            name = "AOD Outline Digital",
            description = "Huge outline 10:08 — stroke-only chunky digits with a solid-dot colon, centred solid Sat, 5 Dec line below. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_outline_digital,
            providerClass = OutlineDigitalWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_binary_clock",
            name = "AOD Binary Clock",
            description = "HH:MM as dots — four columns of binary (8/4/2/1). Lit dots are solid white, the rest dim outlines. Transparent face.",
            sizeLabel = "2 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_binary_clock,
            providerClass = AodBinaryClockWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_word_clock",
            name = "AOD Word Clock",
            description = "The time in words — IT IS TEN PAST TEN — in a word grid on a transparent face. The words of the current time glow white, the rest stay dim.",
            sizeLabel = "4 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_word_clock,
            providerClass = AodWordClockWidget::class.java,
        ),
        WidgetInfo(
            id = "aod_edge_clock",
            name = "AOD Edge Clock",
            description = "Big thin-line time left-aligned edge to edge on a transparent face, with the date and the real battery % underneath.",
            sizeLabel = "4 × 2",
            category = Category.AOD,
            previewRes = R.drawable.preview_aod_edge_clock,
            providerClass = AodEdgeClockWidget::class.java,
        ),
    )

    fun byId(id: String): WidgetInfo? = all.firstOrNull { it.id == id }

    fun byCategory(category: Category): List<WidgetInfo> =
        all.filter { it.category == category }

    /** Widgets with a rating, highest first — the "Popular Widgets" row. */
    fun popular(): List<WidgetInfo> =
        all.filter { it.rating > 0f }.sortedByDescending { it.rating }
}
