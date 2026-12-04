package com.widgethub.app

import android.content.ComponentName
import android.content.Context
import com.widgethub.app.widgets.BatteryWidget
import com.widgethub.app.widgets.CalendarWidget
import com.widgethub.app.widgets.CountdownWidget
import com.widgethub.app.widgets.DateDayWidget
import com.widgethub.app.widgets.DigitalClockWidget
import com.widgethub.app.widgets.LineClockWidget
import com.widgethub.app.widgets.MusicWidget
import com.widgethub.app.widgets.NotesWidget
import com.widgethub.app.widgets.SearchWidget
import com.widgethub.app.widgets.StepsWidget
import com.widgethub.app.widgets.WeatherWidget
import com.widgethub.app.widgets.WindCompassWidget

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

enum class Category(val label: String) {
    CLOCK("Clock"),
    WEATHER("Weather"),
    CALENDAR("Calendar"),
    MUSIC("Music"),
    HEALTH("Battery & Health"),
    TOOLS("Tools"),
}

/** The 12 widgets, in catalogue order. Preview drawables live in res/drawable. */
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
            id = "countdown",
            name = "Countdown",
            description = "Days left to your date — birthday, exam, trip. Pick the date when you add it.",
            sizeLabel = "2 × 1",
            category = Category.CALENDAR,
            previewRes = R.drawable.preview_countdown,
            providerClass = CountdownWidget::class.java,
            needsConfig = true,
        ),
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
            id = "battery_ring",
            name = "Battery Ring",
            description = "Battery percentage in a thin ring. Reads the real battery level — no fake numbers.",
            sizeLabel = "2 × 2",
            category = Category.HEALTH,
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
            category = Category.HEALTH,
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
    )

    fun byId(id: String): WidgetInfo? = all.firstOrNull { it.id == id }

    fun byCategory(category: Category): List<WidgetInfo> =
        all.filter { it.category == category }
}
