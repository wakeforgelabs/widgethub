package com.widgethub.app

import android.content.ComponentName
import android.content.Context
import com.widgethub.app.widgets.AnalogDarkWidget
import com.widgethub.app.widgets.BannerMusicWidget
import com.widgethub.app.widgets.BluetoothToggleWidget
import com.widgethub.app.widgets.BrightnessWidget
import com.widgethub.app.widgets.CalculatorWidget
import com.widgethub.app.widgets.ChecklistWidget
import com.widgethub.app.widgets.DailyQuoteWidget
import com.widgethub.app.widgets.AnalogDateWidget
import com.widgethub.app.widgets.AnalogScallopedDarkWidget
import com.widgethub.app.widgets.AnalogScallopedMintWidget
import com.widgethub.app.widgets.AnalogWhiteWidget
import com.widgethub.app.widgets.BatteryWidget
import com.widgethub.app.widgets.CalendarWidget
import com.widgethub.app.widgets.CountdownWidget
import com.widgethub.app.widgets.DateDayWidget
import com.widgethub.app.widgets.DigitalClockWidget
import com.widgethub.app.widgets.DigitalDateWidget
import com.widgethub.app.widgets.LineClockWidget
import com.widgethub.app.widgets.MinimalMusicWidget
import com.widgethub.app.widgets.MoonPhaseWidget
import com.widgethub.app.widgets.MusicWidget
import com.widgethub.app.widgets.PhotoFrameWidget
import com.widgethub.app.widgets.NotesWidget
import com.widgethub.app.widgets.NothingClipboardWidget
import com.widgethub.app.widgets.NothingCountdownWidget
import com.widgethub.app.widgets.NothingCpuWidget
import com.widgethub.app.widgets.NothingDotClockWidget
import com.widgethub.app.widgets.NothingFidgetWidget
import com.widgethub.app.widgets.NothingMusicWidget
import com.widgethub.app.widgets.NothingPomodoroWidget
import com.widgethub.app.widgets.NothingSunriseWidget
import com.widgethub.app.widgets.NothingWorldClockWidget
import com.widgethub.app.widgets.PixelOutlineWidget
import com.widgethub.app.widgets.PixelSignatureWidget
import com.widgethub.app.widgets.SearchWidget
import com.widgethub.app.widgets.ShortcutsWidget
import com.widgethub.app.widgets.SoundModeWidget
import com.widgethub.app.widgets.SpotifyMusicWidget
import com.widgethub.app.widgets.StorageWidget
import com.widgethub.app.widgets.StopwatchWidget
import com.widgethub.app.widgets.StepsWidget
import com.widgethub.app.widgets.QuickNoteWidget
import com.widgethub.app.widgets.TimerWidget
import com.widgethub.app.widgets.TodayAlarmWidget
import com.widgethub.app.widgets.ToolsClipboardWidget
import com.widgethub.app.widgets.TorchWidget
import com.widgethub.app.widgets.WeatherWidget
import com.widgethub.app.widgets.WifiToggleWidget
import com.widgethub.app.widgets.WindCompassWidget
import com.widgethub.app.widgets.YtMusicWidget
import com.widgethub.app.widgets.VinylMusicWidget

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
) {
    fun componentName(context: Context) = ComponentName(context, providerClass)
}

/**
 * Five categories, so the catalogue stays scannable:
 * Clocks is the biggest, then Weather, Music, Tools (everything else —
 * search, battery, steps, notes, calendar, countdown, calculators…),
 * and the Nothing section last.
 */
enum class Category(val label: String) {
    CLOCK("Clocks"),
    WEATHER("Weather"),
    MUSIC("Music"),
    TOOLS("Tools"),
    NOTHING("Nothing"),
}

/**
 * The 51 widgets, in catalogue order (Clocks first — the biggest category,
 * then Weather, Music, Tools, and the Nothing section last).
 * Preview drawables live in res/drawable and are generated from the same
 * drawing code / layout values as the live widget, so the preview in the
 * picker and the widget on the home screen look the same. See
 * tools/gen_previews.py.
 */
object WidgetCatalog {

    val all: List<WidgetInfo> = listOf(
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
            id = "digital_clock",
            name = "Digital Clock",
            description = "Clean HH:mm time with the day and date underneath. Updates every minute.",
            sizeLabel = "2 × 1",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_digital,
            providerClass = DigitalClockWidget::class.java,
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
            id = "digital_date",
            name = "Digital + Date",
            description = "Big white time with the day and date below, fully transparent — no sky photo, no block. Reads best on darker wallpapers.",
            sizeLabel = "2 × 1",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_clock_digital_date,
            providerClass = DigitalDateWidget::class.java,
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
            id = "today_alarm",
            name = "Today + Next Alarm",
            description = "Today's date and your next real alarm (from the system, whatever app set it). Tap to open the Clock app.",
            sizeLabel = "2 × 1",
            category = Category.CLOCK,
            previewRes = R.drawable.preview_today_alarm,
            providerClass = TodayAlarmWidget::class.java,
        ),
        WidgetInfo(
            id = "weather_minimal",
            name = "Weather",
            description = "Temperature, condition and city. Live from Open-Meteo when online, clearly-labelled sample data when offline.",
            sizeLabel = "2 × 1",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_weather_minimal,
            providerClass = WeatherWidget::class.java,
        ),
        WidgetInfo(
            id = "wind_compass",
            name = "Wind Compass",
            description = "Minimal compass with a wind needle, speed and direction. Live from Open-Meteo, sample fallback offline.",
            sizeLabel = "2 × 2",
            category = Category.WEATHER,
            previewRes = R.drawable.preview_wind_compass,
            providerClass = WindCompassWidget::class.java,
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
            id = "countdown",
            name = "Countdown",
            description = "Days left to your date — birthday, exam, trip. Pick the date when you add it.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_countdown,
            providerClass = CountdownWidget::class.java,
            needsConfig = true,
        ),
        WidgetInfo(
            id = "calendar_mini",
            name = "Calendar Mini",
            description = "This month at a glance. Today is highlighted with your accent colour.",
            sizeLabel = "3 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_calendar_mini,
            providerClass = CalendarWidget::class.java,
        ),
        WidgetInfo(
            id = "battery_ring",
            name = "Battery Ring",
            description = "Battery percentage in a thin ring. Reads the real battery level — no fake numbers.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_battery_ring,
            providerClass = BatteryWidget::class.java,
        ),
        WidgetInfo(
            id = "music_player",
            name = "Music Player",
            description = "Song title, artist, progress and prev / play / next. Plays songs that are actually on this phone (MediaStore).",
            sizeLabel = "4 × 1",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_player,
            providerClass = MusicWidget::class.java,
        ),
        WidgetInfo(
            id = "music_spotify",
            name = "Music · Spotify Style",
            description = "Big album-art banner, song + artist, progress bar, prev / play / next / stop. Green accent. Style only — it plays this phone's songs, not the Spotify app.",
            sizeLabel = "4 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_spotify,
            providerClass = SpotifyMusicWidget::class.java,
        ),
        WidgetInfo(
            id = "music_yt",
            name = "Music · YT Music Style",
            description = "Big thumbnail banner, song + artist, progress, controls. Red accent. Style only — it plays this phone's songs, not the YouTube Music app.",
            sizeLabel = "4 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_yt,
            providerClass = YtMusicWidget::class.java,
        ),
        WidgetInfo(
            id = "music_minimal",
            name = "Music · Minimal",
            description = "Small transparent player — just the song name and prev / play / next / stop. No banner, no progress bar.",
            sizeLabel = "4 × 1",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_minimal,
            providerClass = MinimalMusicWidget::class.java,
        ),
        WidgetInfo(
            id = "music_banner",
            name = "Music · Big Banner",
            description = "The whole widget is the album art (or an accent placeholder when the song has none), with the song and white controls overlaid at the bottom.",
            sizeLabel = "4 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_banner,
            providerClass = BannerMusicWidget::class.java,
        ),
        WidgetInfo(
            id = "music_vinyl",
            name = "Music · Vinyl",
            description = "A round vinyl disc with the album art as its label, song + artist below, and the usual controls. The disc is a still image — widgets can't spin.",
            sizeLabel = "2 × 2",
            category = Category.MUSIC,
            previewRes = R.drawable.preview_music_vinyl,
            providerClass = VinylMusicWidget::class.java,
        ),
        WidgetInfo(
            id = "search_bar",
            name = "Search Bar",
            description = "Tap and search Google. Nothing else — just a clean transparent bar.",
            sizeLabel = "4 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_search_bar,
            providerClass = SearchWidget::class.java,
        ),
        WidgetInfo(
            id = "steps_ring",
            name = "Steps Ring",
            description = "Today's steps in a ring towards your daily goal. Needs a step-counter sensor — if this phone has none, it says so instead of faking a number.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_steps_ring,
            providerClass = StepsWidget::class.java,
        ),
        WidgetInfo(
            id = "notes_todo",
            name = "Notes / To-do",
            description = "Three quick notes on your home screen. Edit them in the app — the widget follows.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_notes_todo,
            providerClass = NotesWidget::class.java,
        ),
        WidgetInfo(
            id = "quick_note",
            name = "Quick Note",
            description = "One big note on the home screen. Tap anywhere to open the editor and write.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_quick_note,
            providerClass = QuickNoteWidget::class.java,
        ),
        WidgetInfo(
            id = "checklist",
            name = "Checklist",
            description = "Three tickable items. Tapping a row really ticks or unticks it.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_checklist,
            providerClass = ChecklistWidget::class.java,
        ),
        WidgetInfo(
            id = "calculator",
            name = "Calculator",
            description = "A real working calculator on the home screen — digits, + − × ÷, =, C, backspace.",
            sizeLabel = "3 × 3",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_calculator,
            providerClass = CalculatorWidget::class.java,
        ),
        WidgetInfo(
            id = "torch",
            name = "Torch",
            description = "One tap turns the flashlight on/off for real. Needs the camera permission — tap opens Settings to allow it.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_torch,
            providerClass = TorchWidget::class.java,
        ),
        WidgetInfo(
            id = "wifi",
            name = "Wi-Fi",
            description = "Shows the real Wi-Fi state. Android 10+ won't let an app switch Wi-Fi directly, so tapping opens the real Wi-Fi panel — no fake toggle.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_wifi,
            providerClass = WifiToggleWidget::class.java,
        ),
        WidgetInfo(
            id = "bluetooth",
            name = "Bluetooth",
            description = "Shows the real Bluetooth state. Android 13+ won't let an app switch it directly, so tapping opens the real Bluetooth panel — no fake toggle.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_bluetooth,
            providerClass = BluetoothToggleWidget::class.java,
        ),
        WidgetInfo(
            id = "stopwatch",
            name = "Stopwatch",
            description = "Start / pause / reset with live time — the launcher ticks it every second by itself.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_stopwatch,
            providerClass = StopwatchWidget::class.java,
        ),
        WidgetInfo(
            id = "timer",
            name = "Timer",
            description = "Set minutes, start the countdown — the phone's alarm sound plays when it hits zero.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_timer,
            providerClass = TimerWidget::class.java,
        ),
        WidgetInfo(
            id = "sound_mode",
            name = "Sound Mode",
            description = "One tap cycles Ring → Vibrate → Silent → Ring, for real. Always shows the phone's actual mode.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_sound_mode,
            providerClass = SoundModeWidget::class.java,
        ),
        WidgetInfo(
            id = "brightness",
            name = "Brightness",
            description = "Real screen brightness % with − / + buttons. Needs 'modify system settings' — if not granted, tapping opens that page.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_brightness,
            providerClass = BrightnessWidget::class.java,
        ),
        WidgetInfo(
            id = "shortcuts",
            name = "Quick Shortcuts",
            description = "Camera, Gallery, Settings and Clock — one tap each, real system intents.",
            sizeLabel = "4 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_shortcuts,
            providerClass = ShortcutsWidget::class.java,
        ),
        WidgetInfo(
            id = "tools_clipboard",
            name = "Clipboard",
            description = "Shows the last text you copied (captured while the app is open). Tap to save it as a note.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_tools_clipboard,
            providerClass = ToolsClipboardWidget::class.java,
        ),
        WidgetInfo(
            id = "storage",
            name = "Storage",
            description = "Real internal storage from the phone — used / total and free space. Tap opens storage settings.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_storage,
            providerClass = StorageWidget::class.java,
        ),
        WidgetInfo(
            id = "photo_frame",
            name = "Photo Frame",
            description = "Your own newest photo on the home screen. Tap cycles to the next one. Needs photo access.",
            sizeLabel = "2 × 2",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_photo_frame,
            providerClass = PhotoFrameWidget::class.java,
        ),
        WidgetInfo(
            id = "daily_quote",
            name = "Daily Quote",
            description = "One Hindi thought a day (Roman script), offline. Tap for the next one.",
            sizeLabel = "2 × 1",
            category = Category.TOOLS,
            previewRes = R.drawable.preview_daily_quote,
            providerClass = DailyQuoteWidget::class.java,
        ),
        WidgetInfo(
            id = "nothing_dot_clock",
            name = "Nothing Dot Clock",
            description = "Black circle, current time in Nothing's white dot-matrix digits. No background block.",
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
            description = "Black circle with a sun icon and today's sunrise time in dot digits — computed for your city, not a fixed sample.",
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
            description = "Black minimal player with a dot-matrix song title and one big red round play button. Plays this phone's songs.",
            sizeLabel = "2 × 2",
            category = Category.NOTHING,
            previewRes = R.drawable.preview_nothing_music,
            providerClass = NothingMusicWidget::class.java,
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
    )

    fun byId(id: String): WidgetInfo? = all.firstOrNull { it.id == id }

    fun byCategory(category: Category): List<WidgetInfo> =
        all.filter { it.category == category }
}
