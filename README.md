# WidgetHub — transparent home-screen widgets (native Android)

A native Kotlin Android app (package `com.widgethub.app`, minSdk 26,
targetSdk 35) with **12 transparent widgets** — thin black lines and text
floating on the wallpaper, no card, no black block. The 12 preview images in
`previews/` were used as the design reference and are copied (downscaled) into
`app/src/main/res/drawable/` as each widget's `android:previewImage` for the
widget picker. The real widget layouts are truly transparent; the previews are
opaque renders only for the picker.

## The 12 widgets

| # | Widget | Size | What it does |
|---|--------|------|--------------|
| 1 | Line Clock | 2×2 | Thin circle + ticks + hands, drawn on a transparent bitmap. Per-minute updates via AlarmManager (updatePeriodMillis is capped at 30 min, so it can never drive a clock). |
| 2 | Digital Clock | 2×1 | HH:mm (or h:mm a) + day/date. Per-minute updates. |
| 3 | Date & Day | 2×1 | Big day name + full date. |
| 4 | Weather Minimal | 2×1 | Temp + condition + city from Open-Meteo (free, no key). |
| 5 | Wind Compass | 2×2 | Compass + needle + wind speed/direction, live from Open-Meteo. |
| 6 | Countdown | 2×1 | Days left to a date picked in the config activity on add (tap widget to change it). |
| 7 | Calendar Mini | 3×2 | This month as a 6×7 grid, today in accent colour. |
| 8 | Battery Ring | 2×2 | Real battery % in a thin ring (sticky `ACTION_BATTERY_CHANGED`). |
| 9 | Music Player | 4×1 | Title/artist, progress, prev/play/next. Plays songs from MediaStore via a foreground service. |
| 10 | Search Bar | 4×1 | Tap → Google search (`ACTION_WEB_SEARCH`, browser fallback). |
| 11 | Steps Ring | 2×2 | Today's steps in a ring towards a goal, from the hardware step-counter sensor via a foreground service. |
| 12 | Notes / To-do | 2×2 | 3 notes from SharedPreferences, editable in the app. |

## Companion app

Jetpack Compose (Material 3, dark-first), 3 tabs:

- **Widgets** — category filter, each widget card shows its real preview
  image, description and size, plus an **Add to Home Screen** button (1-tap
  pinning via `requestPinAppWidget` when the launcher supports it, otherwise
  a dialog with the manual long-press route). Accent colour picker
  (8 colours) + text-size slider at the top — both apply to all widgets.
- **Music** — song list from MediaStore with permission request and an
  honest empty state.
- **Settings** — accent, text size, weather city (Open-Meteo geocoding),
  steps goal, about, refresh-all-widgets.

## Honest limits (shown in the app/widgets, not hidden)

- **Weather** needs internet. Offline it shows clearly-labelled sample data
  ("Sample data — live weather needs internet"), never a fake live reading.
- **Music** only plays songs actually on the phone. No songs → the widget
  and the Music tab say "No songs found on this phone — add music files first".
- **Steps** need a hardware step-counter sensor. No sensor → the widget says
  so instead of faking a number. Counting pauses while the step service is
  stopped (battery optimisation, reboot before first unlock, etc.).
- **Pinning** depends on the launcher. Some launchers don't support 1-tap
  pinning — the app then shows the manual steps.
- **Battery** refreshes on the 30-minute widget cycle and when the app opens.
- **Clock exactness**: per-minute ticks use `setExactAndAllowWhileIdle` when
  exact alarms are allowed, otherwise inexact repeating (roughly per minute).
  Doze can delay ticks.
- **Search** opens Google search; needs a search app or a browser.

## Why the old widgets showed only the app logo

A widget shows the launcher icon when its provider is not registered, its
`RemoteViews` are never set, or it has no `previewImage`. This project fixes
all three: every `<receiver>` is registered in `AndroidManifest.xml` with the
`APPWIDGET_UPDATE` action + `android.appwidget.provider` meta-data, every
provider's `onUpdate` builds real `RemoteViews`, and every widget has a real
`previewImage` drawable.

## Build

No Android SDK is installed on this machine, so the project has **not** been
compiled here — Codemagic (see `codemagic.yaml`) is the verification step.

```bash
./gradlew assembleRelease   # needs Android SDK 35 + JDK 17
```

## Structure

```
settings.gradle.kts / build.gradle.kts / gradle.properties
app/build.gradle.kts            # Compose BOM 2024.09.00, WorkManager, OkHttp
app/src/main/AndroidManifest.xml
app/src/main/java/com/widgethub/app/
  MainActivity.kt               # Compose host, 3 tabs
  WidgetHubPrefs.kt             # SharedPreferences (accent, notes, weather…)
  WidgetCatalog.kt              # the 12 widgets (metadata + providers)
  WeatherRepository.kt          # Open-Meteo current + geocoding, sample fallback
  MusicRepository.kt            # MediaStore query
  MusicPlaybackService.kt       # foreground MediaPlayer service
  StepCounterService.kt         # foreground step-counter service
  WeatherWorker.kt              # 30-min WorkManager weather refresh
  WidgetUpdateScheduler.kt      # AlarmManager minute tick + weather work
  ClockTickReceiver.kt          # minute tick / time / date / boot
  CountdownConfigActivity.kt    # countdown date picker
  NotesEditActivity.kt          # notes editor
  ui/Theme.kt ui/HomeScreen.kt ui/MusicScreen.kt ui/SettingsScreen.kt
  widgets/                      # 12 AppWidgetProviders + WidgetUtils
app/src/main/res/
  drawable/preview_*.png        # picker previews (from previews/)
  layout/widget_*.xml           # all roots transparent
  xml/widget_info_*.xml         # one per widget
  values/strings.xml colors.xml themes.xml
```

## Audit

After building, an audit script checked: all 12 receivers registered, all 12
`widget_info` files present and pointing at a real layout + preview drawable,
all 12 widget layout roots transparent with no CardView/solid background,
every `R.*` reference resolves, manifest permissions correct, single companion
object per file, balanced braces/parens. Result: **0 failures** (3 apparent
`R.drawable.ic_media_*` hits were `android.R.drawable.*` framework icons used
in the playback notification — valid).
```

## Still needs a real-phone test

- All 12 widgets added to a real home screen (does the launcher render them
  transparently, does pinning work on that launcher).
- Clock ticking every minute, including after Doze/reboot.
- Weather live fetch + sample fallback with internet off.
- Music widget play/pause/next with real MP3s on the phone, and the empty
  state on a phone with no music.
- Steps counting on a phone with/without a step sensor.
- Countdown config flow on add.
- Battery % accuracy.
- Accent + text-size changes propagating to widgets.
