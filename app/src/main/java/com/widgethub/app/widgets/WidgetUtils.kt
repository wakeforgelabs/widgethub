package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ContentUris
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.BatteryManager
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import android.os.Build
import android.provider.AlarmClock
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.MainActivity
import com.widgethub.app.WidgetHubPrefs
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Shared helpers for all 51 widgets.
 *
 * Two rules every widget follows:
 *  1. The widget layout root is transparent — no CardView, no solid background.
 *  2. All drawing is dark-on-transparent (black lines/text) so it reads on any
 *     wallpaper, with the user's accent colour used sparingly for highlights.
 */
object WidgetUtils {

    fun dp(context: Context, dp: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, dp, context.resources.displayMetrics,
        ).toInt()

    /** PendingIntent that opens the app (used as the default tap action). */
    fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** PendingIntent that opens the app on a given tab ("home" / "music" / "settings"). */
    fun openAppTabPendingIntent(context: Context, tab: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TAB, tab)
        }
        return PendingIntent.getActivity(
            context, tab.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** PendingIntent that opens the phone's Alarm (clock) app — the tap
     *  action for every clock widget (v1.9). Falls back to opening
     *  WidgetHub when no alarm app resolves (some ROMs ship none). */
    fun openAlarmAppPendingIntent(context: Context): PendingIntent {
        val alarmIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val intent = if (context.packageManager.queryIntentActivities(
                alarmIntent, PackageManager.MATCH_DEFAULT_ONLY,
            ).isNotEmpty()
        ) {
            alarmIntent
        } else {
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
        return PendingIntent.getActivity(
            context, 903, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** PendingIntent that opens the phone's Screen Time / Digital
     *  Wellbeing screen (v1.9): the Digital Wellbeing app when it is
     *  installed, else the system Settings screen. The Wellbeing package
     *  is declared in the manifest queries block so the lookup works
     *  on Android 11+. */
    fun openScreenTimePendingIntent(context: Context): PendingIntent {
        val wellbeing = context.packageManager.getLaunchIntentForPackage(
            "com.google.android.apps.wellbeing",
        )?.apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
        val intent = wellbeing ?: Intent(Settings.ACTION_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return PendingIntent.getActivity(
            context, 901, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * PendingIntent that opens the transparent permission trampoline
     * (PermissionRequestActivity) for one runtime permission. A widget tap
     * cannot request a permission directly, so the trampoline asks and
     * refreshes every widget with the result. Used by the widgets whose
     * permission-gated state had no in-place fix (Photo Frame, Torch,
     * Today's Schedule, Bluetooth) instead of opening the app's Settings
     * tab, where the toggle was buried.
     */
    fun permissionRequestPendingIntent(
        context: Context,
        permission: String,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(
            context, com.widgethub.app.PermissionRequestActivity::class.java,
        ).apply {
            putExtra(com.widgethub.app.PermissionRequestActivity.EXTRA_PERMISSION, permission)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Same, with an after-grant action (v2.1 Photo Frame): when the
     * permission is granted — or was already granted — the trampoline
     * runs the action instead of only refreshing. The widget id
     * travels with it so the picker opens for the right frame.
     */
    fun permissionRequestPendingIntent(
        context: Context,
        permission: String,
        requestCode: Int,
        afterGrant: String,
        appWidgetId: Int,
    ): PendingIntent {
        val intent = Intent(
            context, com.widgethub.app.PermissionRequestActivity::class.java,
        ).apply {
            putExtra(com.widgethub.app.PermissionRequestActivity.EXTRA_PERMISSION, permission)
            putExtra(com.widgethub.app.PermissionRequestActivity.EXTRA_AFTER_GRANT, afterGrant)
            putExtra(com.widgethub.app.PermissionRequestActivity.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Tap action for a music widget's empty state. When notification
     * access is missing the widgets can never see a session, so tapping
     * opens the system notification-access page (the only place it can be
     * granted); otherwise it opens the phone's music app as before.
     */
    fun musicEmptyTapPendingIntent(context: Context, requestCode: Int): PendingIntent {
        return if (!com.widgethub.app.MediaControlService.isListenerEnabled(context)) {
            val intent = Intent(
                android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        } else {
            openMusicAppPendingIntent(context, requestCode)
        }
    }

    /** Broadcast PendingIntent for a widget action (music buttons, refresh…). */
    fun broadcastPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        target: Class<*>,
    ): PendingIntent {
        val intent = Intent(context, target).apply { this.action = action }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Same, with extras on the intent (e.g. a calculator key or list index). */
    fun broadcastPendingIntent(
        context: Context,
        action: String,
        requestCode: Int,
        target: Class<*>,
        extras: Intent.() -> Unit,
    ): PendingIntent {
        val intent = Intent(context, target).apply {
            this.action = action
            extras()
        }
        return PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /** Push the given RemoteViews to every instance of the given provider. */
    fun updateAll(context: Context, providerClass: Class<*>, views: RemoteViews) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, providerClass))
        if (ids.isNotEmpty()) manager.updateAppWidget(ids, views)
    }

    /** Push the given RemoteViews to one widget instance. */
    fun updateOne(
        context: Context,
        providerClass: Class<*>,
        appWidgetId: Int,
        views: RemoteViews,
    ) {
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, views)
    }

    /**
     * Run one widget's refresh guarded: a failure is logged and the rest of
     * the widgets still update. One throwing refresh must never abort the
     * whole list (or crash the caller — MainActivity.onResume, the
     * permission trampoline, the detail screen). Public since v2.0 so
     * widget providers can guard their own onUpdate/onReceive the same
     * way (an unguarded refresh() in a receiver used to crash the app
     * process and leave the widget stuck on its initial layout with
     * dead taps — the Sketch Checklist failure).
     */
    fun safeRefresh(name: String, block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            // Throwable, not Exception: a bitmap decode can throw
            // OutOfMemoryError, and an uncaught Error would kill the
            // whole app process (the freeze-then-close Jeetu reported).
            Log.w("WidgetUtils", "refresh failed: $name", e)
        }
    }

    /** v2.0 lag fix: does this widget type have ANY instance placed on a
     *  home screen (or lock screen)? One cheap AppWidgetManager lookup.
     *  Used to skip drawing widgets nobody placed — see refreshAll. */
    fun hasPlacedInstances(context: Context, providerClass: Class<*>): Boolean {
        return try {
            val manager = AppWidgetManager.getInstance(context)
            manager.getAppWidgetIds(ComponentName(context, providerClass)).isNotEmpty()
        } catch (_: Exception) {
            true
        }
    }

    /** v2.0 lag fix: refresh one widget type ONLY if an instance is
     *  actually placed. Before this, refreshAll drew a 512px bitmap for
     *  every one of the 108 widget types on every app open / resume /
     *  minute tick — even when the user had zero widgets placed — which
     *  blocked the main thread for seconds (the freeze Jeetu reported).
     *  On failure to check, refresh anyway (fail open, never a dead widget). */
    fun safeRefreshPlaced(
        context: Context,
        providerClass: Class<*>,
        name: String,
        block: () -> Unit,
    ) {
        if (!hasPlacedInstances(context, providerClass)) return
        safeRefresh(name, block)
    }

    /** v2.0: run refreshAll off the main thread. Drawing every placed
     *  widget's bitmap on the caller's thread used to freeze the app on
     *  every open / resume / accent change — the lag Jeetu reported.
     *  Callers that must not block (MainActivity.onResume, Settings
     *  apply functions, detail-screen option picks) use this; the
     *  minute tick and receivers keep the synchronous refreshAll.
     *  Uses the application context so the background work never holds
     *  an Activity. One failure cannot cancel later refreshes. */
    private val refreshScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun refreshAllAsync(context: Context) {
        val appContext = context.applicationContext
        refreshScope.launch { refreshAll(appContext) }
    }

    /** v2.0: analog widgets whose face draws a second hand (verified
     *  against the draw code — analogHands with a non-null second colour,
     *  drawAnalogHands, drawLineClock, drawRedAnalog, drawAodAnalog,
     *  drawAodChunkyNumerals). Scalloped Dark / Scalloped Mint / Blob
     *  Analog draw no second hand, so they are NOT here. The per-second
     *  tick redraws only these — and only the ones actually placed. */
    val SECOND_HAND_PROVIDERS: List<Class<*>> = listOf(
        LineClockWidget::class.java,
        AnalogWhiteWidget::class.java,
        AnalogDarkWidget::class.java,
        AnalogRoman3DWidget::class.java,
        AnalogSunset3DWidget::class.java,
        NothingRedAnalogWidget::class.java,
        PlayfulAnalogWidget::class.java,
        SageAnalogWidget::class.java,
        AodAnalogClockWidget::class.java,
        AodChunkyNumeralsWidget::class.java,
    )

    /** Re-draw only the placed second-hand analog widgets. Called once a
     *  second by the second-hand tick while the screen is on. */
    fun refreshSecondHandWidgets(context: Context) {
        SECOND_HAND_PROVIDERS.forEach { provider ->
            safeRefreshPlaced(context, provider, provider.simpleName) {
                when (provider) {
                    LineClockWidget::class.java -> LineClockWidget.refresh(context)
                    AnalogWhiteWidget::class.java -> AnalogWhiteWidget.refresh(context)
                    AnalogDarkWidget::class.java -> AnalogDarkWidget.refresh(context)
                    AnalogRoman3DWidget::class.java -> AnalogRoman3DWidget.refresh(context)
                    AnalogSunset3DWidget::class.java -> AnalogSunset3DWidget.refresh(context)
                    NothingRedAnalogWidget::class.java -> NothingRedAnalogWidget.refresh(context)
                    PlayfulAnalogWidget::class.java -> PlayfulAnalogWidget.refresh(context)
                    SageAnalogWidget::class.java -> SageAnalogWidget.refresh(context)
                    AodAnalogClockWidget::class.java -> AodAnalogClockWidget.refresh(context)
                    AodChunkyNumeralsWidget::class.java -> AodChunkyNumeralsWidget.refresh(context)
                }
            }
        }
    }

    /** Re-draw every widget (used when accent / text size changes, and when
     *  the app comes back to the foreground). */
    fun refreshAll(context: Context) {
        safeRefreshPlaced(context, LineClockWidget::class.java, "LineClockWidget") { LineClockWidget.refresh(context) }
        safeRefreshPlaced(context, DateDayWidget::class.java, "DateDayWidget") { DateDayWidget.refresh(context) }
        safeRefreshPlaced(context, PixelSignatureWidget::class.java, "PixelSignatureWidget") { PixelSignatureWidget.refresh(context) }
        safeRefreshPlaced(context, PixelOutlineWidget::class.java, "PixelOutlineWidget") { PixelOutlineWidget.refresh(context) }
        safeRefreshPlaced(context, PixelSignatureBlueWidget::class.java, "PixelSignatureBlueWidget") { PixelSignatureBlueWidget.refresh(context) }
        safeRefreshPlaced(context, PixelSignaturePinkWidget::class.java, "PixelSignaturePinkWidget") { PixelSignaturePinkWidget.refresh(context) }
        safeRefreshPlaced(context, PixelSignatureWhiteWidget::class.java, "PixelSignatureWhiteWidget") { PixelSignatureWhiteWidget.refresh(context) }
        safeRefreshPlaced(context, PixelSignatureMintWidget::class.java, "PixelSignatureMintWidget") { PixelSignatureMintWidget.refresh(context) }
        safeRefreshPlaced(context, ActivityWidget::class.java, "ActivityWidget") { ActivityWidget.refresh(context) }
        safeRefreshPlaced(context, RetroPixelClockWidget::class.java, "RetroPixelClockWidget") { RetroPixelClockWidget.refresh(context) }
        safeRefreshPlaced(context, WaterIntakeWidget::class.java, "WaterIntakeWidget") { WaterIntakeWidget.refresh(context) }
        safeRefreshPlaced(context, ScreenTimeWidget::class.java, "ScreenTimeWidget") { ScreenTimeWidget.refresh(context) }
        safeRefreshPlaced(context, QuickDialWidget::class.java, "QuickDialWidget") { QuickDialWidget.refresh(context) }
        safeRefreshPlaced(context, TodayScheduleWidget::class.java, "TodayScheduleWidget") { TodayScheduleWidget.refresh(context) }
        safeRefreshPlaced(context, HabitStreakWidget::class.java, "HabitStreakWidget") { HabitStreakWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogWhiteWidget::class.java, "AnalogWhiteWidget") { AnalogWhiteWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogDarkWidget::class.java, "AnalogDarkWidget") { AnalogDarkWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogScallopedDarkWidget::class.java, "AnalogScallopedDarkWidget") { AnalogScallopedDarkWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogScallopedMintWidget::class.java, "AnalogScallopedMintWidget") { AnalogScallopedMintWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogDateWidget::class.java, "AnalogDateWidget") { AnalogDateWidget.refresh(context) }
        safeRefreshPlaced(context, Digital3DBlockWidget::class.java, "Digital3DBlockWidget") { Digital3DBlockWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalNeon3DWidget::class.java, "DigitalNeon3DWidget") { DigitalNeon3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalGlass3DWidget::class.java, "DigitalGlass3DWidget") { DigitalGlass3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalMetal3DWidget::class.java, "DigitalMetal3DWidget") { DigitalMetal3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalClay3DWidget::class.java, "DigitalClay3DWidget") { DigitalClay3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalMinimal3DWidget::class.java, "DigitalMinimal3DWidget") { DigitalMinimal3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalAurora3DWidget::class.java, "DigitalAurora3DWidget") { DigitalAurora3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalGold3DWidget::class.java, "DigitalGold3DWidget") { DigitalGold3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalOutlineNeon3DWidget::class.java, "DigitalOutlineNeon3DWidget") { DigitalOutlineNeon3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalWood3DWidget::class.java, "DigitalWood3DWidget") { DigitalWood3DWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalCondensedOutlineWidget::class.java, "DigitalCondensedOutlineWidget") { DigitalCondensedOutlineWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalDotAccentWidget::class.java, "DigitalDotAccentWidget") { DigitalDotAccentWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalStencilBoldWidget::class.java, "DigitalStencilBoldWidget") { DigitalStencilBoldWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalStripedRetroWidget::class.java, "DigitalStripedRetroWidget") { DigitalStripedRetroWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalDotMatrixWidget::class.java, "DigitalDotMatrixWidget") { DigitalDotMatrixWidget.refresh(context) }
        safeRefreshPlaced(context, QrUpiWidget::class.java, "QrUpiWidget") { QrUpiWidget.refresh(context) }
        safeRefreshPlaced(context, QrCustomWidget::class.java, "QrCustomWidget") { QrCustomWidget.refresh(context) }
        safeRefreshPlaced(context, TapCounterWidget::class.java, "TapCounterWidget") { TapCounterWidget.refresh(context) }
        safeRefreshPlaced(context, CapsuleMusicWidget::class.java, "CapsuleMusicWidget") { CapsuleMusicWidget.refresh(context) }
        safeRefreshPlaced(context, SquareArtMusicWidget::class.java, "SquareArtMusicWidget") { SquareArtMusicWidget.refresh(context) }
        safeRefreshPlaced(context, GlassBarMusicWidget::class.java, "GlassBarMusicWidget") { GlassBarMusicWidget.refresh(context) }
        safeRefreshPlaced(context, DigitalWood3DWidget::class.java, "DigitalWood3DWidget") { DigitalWood3DWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogRoman3DWidget::class.java, "AnalogRoman3DWidget") { AnalogRoman3DWidget.refresh(context) }
        safeRefreshPlaced(context, AnalogSunset3DWidget::class.java, "AnalogSunset3DWidget") { AnalogSunset3DWidget.refresh(context) }
        safeRefreshPlaced(context, RamMemoryWidget::class.java, "RamMemoryWidget") { RamMemoryWidget.refresh(context) }
        safeRefreshPlaced(context, NetworkSpeedWidget::class.java, "NetworkSpeedWidget") { NetworkSpeedWidget.refresh(context) }
        safeRefreshPlaced(context, DataUsageWidget::class.java, "DataUsageWidget") { DataUsageWidget.refresh(context) }
        safeRefreshPlaced(context, VolumeControlWidget::class.java, "VolumeControlWidget") { VolumeControlWidget.refresh(context) }
        safeRefreshPlaced(context, SketchChecklistWidget::class.java, "SketchChecklistWidget") { SketchChecklistWidget.refresh(context) }
        safeRefreshPlaced(context, NothingDotClockWidget::class.java, "NothingDotClockWidget") { NothingDotClockWidget.refresh(context) }
        safeRefreshPlaced(context, NothingCpuWidget::class.java, "NothingCpuWidget") { NothingCpuWidget.refresh(context) }
        safeRefreshPlaced(context, NothingWorldClockWidget::class.java, "NothingWorldClockWidget") { NothingWorldClockWidget.refresh(context) }
        safeRefreshPlaced(context, NothingSunriseWidget::class.java, "NothingSunriseWidget") { NothingSunriseWidget.refresh(context) }
        safeRefreshPlaced(context, NothingPomodoroWidget::class.java, "NothingPomodoroWidget") { NothingPomodoroWidget.refresh(context) }
        safeRefreshPlaced(context, NothingMusicWidget::class.java, "NothingMusicWidget") { NothingMusicWidget.refresh(context) }
        safeRefreshPlaced(context, NothingClipboardWidget::class.java, "NothingClipboardWidget") { NothingClipboardWidget.refresh(context) }
        safeRefreshPlaced(context, NothingCountdownWidget::class.java, "NothingCountdownWidget") { NothingCountdownWidget.refresh(context) }
        safeRefreshPlaced(context, NothingFidgetWidget::class.java, "NothingFidgetWidget") { NothingFidgetWidget.refresh(context) }
        safeRefreshPlaced(context, NothingRedDotClockWidget::class.java, "NothingRedDotClockWidget") { NothingRedDotClockWidget.refresh(context) }
        safeRefreshPlaced(context, NothingRedOutlineDateWidget::class.java, "NothingRedOutlineDateWidget") { NothingRedOutlineDateWidget.refresh(context) }
        safeRefreshPlaced(context, NothingRedAnalogWidget::class.java, "NothingRedAnalogWidget") { NothingRedAnalogWidget.refresh(context) }
        safeRefreshPlaced(context, NothingRedBatteryWidget::class.java, "NothingRedBatteryWidget") { NothingRedBatteryWidget.refresh(context) }
        safeRefreshPlaced(context, NothingRedStepsWidget::class.java, "NothingRedStepsWidget") { NothingRedStepsWidget.refresh(context) }
        safeRefreshPlaced(context, NothingRedWeatherWidget::class.java, "NothingRedWeatherWidget") { NothingRedWeatherWidget.refresh(context) }
        safeRefreshPlaced(context, WeatherWidget::class.java, "WeatherWidget") { WeatherWidget.refresh(context) }
        safeRefreshPlaced(context, WindCompassWidget::class.java, "WindCompassWidget") { WindCompassWidget.refresh(context) }
        safeRefreshPlaced(context, CountdownWidget::class.java, "CountdownWidget") { CountdownWidget.refresh(context) }
        safeRefreshPlaced(context, CalendarWidget::class.java, "CalendarWidget") { CalendarWidget.refresh(context) }
        safeRefreshPlaced(context, BatteryWidget::class.java, "BatteryWidget") { BatteryWidget.refresh(context) }
        safeRefreshPlaced(context, MusicWidget::class.java, "MusicWidget") { MusicWidget.refresh(context) }
        safeRefreshPlaced(context, SearchWidget::class.java, "SearchWidget") { SearchWidget.refresh(context) }
        safeRefreshPlaced(context, StepsWidget::class.java, "StepsWidget") { StepsWidget.refresh(context) }
        safeRefreshPlaced(context, NotesWidget::class.java, "NotesWidget") { NotesWidget.refresh(context) }
        safeRefreshPlaced(context, SpotifyMusicWidget::class.java, "SpotifyMusicWidget") { SpotifyMusicWidget.refresh(context) }
        safeRefreshPlaced(context, YtMusicWidget::class.java, "YtMusicWidget") { YtMusicWidget.refresh(context) }
        safeRefreshPlaced(context, MinimalMusicWidget::class.java, "MinimalMusicWidget") { MinimalMusicWidget.refresh(context) }
        safeRefreshPlaced(context, BannerMusicWidget::class.java, "BannerMusicWidget") { BannerMusicWidget.refresh(context) }
        safeRefreshPlaced(context, VinylMusicWidget::class.java, "VinylMusicWidget") { VinylMusicWidget.refresh(context) }
        safeRefreshPlaced(context, QuickNoteWidget::class.java, "QuickNoteWidget") { QuickNoteWidget.refresh(context) }
        safeRefreshPlaced(context, ChecklistWidget::class.java, "ChecklistWidget") { ChecklistWidget.refresh(context) }
        safeRefreshPlaced(context, CalculatorWidget::class.java, "CalculatorWidget") { CalculatorWidget.refresh(context) }
        safeRefreshPlaced(context, TorchWidget::class.java, "TorchWidget") { TorchWidget.refresh(context) }
        safeRefreshPlaced(context, WifiToggleWidget::class.java, "WifiToggleWidget") { WifiToggleWidget.refresh(context) }
        safeRefreshPlaced(context, BluetoothToggleWidget::class.java, "BluetoothToggleWidget") { BluetoothToggleWidget.refresh(context) }
        safeRefreshPlaced(context, StopwatchWidget::class.java, "StopwatchWidget") { StopwatchWidget.refresh(context) }
        safeRefreshPlaced(context, TimerWidget::class.java, "TimerWidget") { TimerWidget.refresh(context) }
        safeRefreshPlaced(context, SoundModeWidget::class.java, "SoundModeWidget") { SoundModeWidget.refresh(context) }
        safeRefreshPlaced(context, BrightnessWidget::class.java, "BrightnessWidget") { BrightnessWidget.refresh(context) }
        safeRefreshPlaced(context, ShortcutsWidget::class.java, "ShortcutsWidget") { ShortcutsWidget.refresh(context) }
        safeRefreshPlaced(context, ToolsClipboardWidget::class.java, "ToolsClipboardWidget") { ToolsClipboardWidget.refresh(context) }
        safeRefreshPlaced(context, TodayAlarmWidget::class.java, "TodayAlarmWidget") { TodayAlarmWidget.refresh(context) }
        safeRefreshPlaced(context, StorageWidget::class.java, "StorageWidget") { StorageWidget.refresh(context) }
        safeRefreshPlaced(context, MoonPhaseWidget::class.java, "MoonPhaseWidget") { MoonPhaseWidget.refresh(context) }
        safeRefreshPlaced(context, PhotoFrameWidget::class.java, "PhotoFrameWidget") { PhotoFrameWidget.refresh(context) }
        safeRefreshPlaced(context, DailyQuoteWidget::class.java, "DailyQuoteWidget") { DailyQuoteWidget.refresh(context) }
        safeRefreshPlaced(context, AodDigitalClockWidget::class.java, "AodDigitalClockWidget") { AodDigitalClockWidget.refresh(context) }
        safeRefreshPlaced(context, AodAnalogClockWidget::class.java, "AodAnalogClockWidget") { AodAnalogClockWidget.refresh(context) }
        safeRefreshPlaced(context, AodDateClockWidget::class.java, "AodDateClockWidget") { AodDateClockWidget.refresh(context) }
        safeRefreshPlaced(context, AodMusicWidget::class.java, "AodMusicWidget") { AodMusicWidget.refresh(context) }
        safeRefreshPlaced(context, AodBatteryWidget::class.java, "AodBatteryWidget") { AodBatteryWidget.refresh(context) }
        safeRefreshPlaced(context, AodNotesWidget::class.java, "AodNotesWidget") { AodNotesWidget.refresh(context) }
        safeRefreshPlaced(context, AodMoonRingWidget::class.java, "AodMoonRingWidget") { AodMoonRingWidget.refresh(context) }
        safeRefreshPlaced(context, AodBlobAnalogWidget::class.java, "AodBlobAnalogWidget") { AodBlobAnalogWidget.refresh(context) }
        safeRefreshPlaced(context, AodBoldCondensedDateWidget::class.java, "AodBoldCondensedDateWidget") { AodBoldCondensedDateWidget.refresh(context) }
        safeRefreshPlaced(context, AodPlayfulHanddrawnWidget::class.java, "AodPlayfulHanddrawnWidget") { AodPlayfulHanddrawnWidget.refresh(context) }
        safeRefreshPlaced(context, AodSerifStackedWidget::class.java, "AodSerifStackedWidget") { AodSerifStackedWidget.refresh(context) }
        safeRefreshPlaced(context, AodChunkyNumeralsWidget::class.java, "AodChunkyNumeralsWidget") { AodChunkyNumeralsWidget.refresh(context) }
        safeRefreshPlaced(context, SageStackedClockWidget::class.java, "SageStackedClockWidget") { SageStackedClockWidget.refresh(context) }
        safeRefreshPlaced(context, PlayfulDateWidget::class.java, "PlayfulDateWidget") { PlayfulDateWidget.refresh(context) }
        safeRefreshPlaced(context, ChunkyDateWidget::class.java, "ChunkyDateWidget") { ChunkyDateWidget.refresh(context) }
        safeRefreshPlaced(context, PlayfulAnalogWidget::class.java, "PlayfulAnalogWidget") { PlayfulAnalogWidget.refresh(context) }
        safeRefreshPlaced(context, ChunkyDigitalWidget::class.java, "ChunkyDigitalWidget") { ChunkyDigitalWidget.refresh(context) }
        safeRefreshPlaced(context, SageAnalogWidget::class.java, "SageAnalogWidget") { SageAnalogWidget.refresh(context) }
        safeRefreshPlaced(context, SageDateWidget::class.java, "SageDateWidget") { SageDateWidget.refresh(context) }
        safeRefreshPlaced(context, OutlineDigitalWidget::class.java, "OutlineDigitalWidget") { OutlineDigitalWidget.refresh(context) }
        safeRefreshPlaced(context, AodBinaryClockWidget::class.java, "AodBinaryClockWidget") { AodBinaryClockWidget.refresh(context) }
        safeRefreshPlaced(context, AodWordClockWidget::class.java, "AodWordClockWidget") { AodWordClockWidget.refresh(context) }
        safeRefreshPlaced(context, AodEdgeClockWidget::class.java, "AodEdgeClockWidget") { AodEdgeClockWidget.refresh(context) }
        safeRefreshPlaced(context, SunriseSunsetWidget::class.java, "SunriseSunsetWidget") { SunriseSunsetWidget.refresh(context) }
        safeRefreshPlaced(context, MoonPhaseProWidget::class.java, "MoonPhaseProWidget") { MoonPhaseProWidget.refresh(context) }
    }

    /** Text colour for a widget: dark ink, so it reads on any wallpaper. */
    fun inkColor(): Int = Color.BLACK

    /** Secondary text colour: dark grey. */
    fun inkSecondary(): Int = Color.parseColor("#555555")

    // ------------------------------------------------------------------ bitmaps
    // RemoteViews cannot rotate views or draw a clock face, so the analogue
    // faces (line clock, compass, rings) are drawn onto transparent bitmaps.

    private fun paint(color: Int, strokeWidth: Float, style: Paint.Style): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.strokeWidth = strokeWidth
            this.style = style
            strokeCap = Paint.Cap.ROUND
        }

    /** Hour digits for a digital face (v1.9): 24-hour mode renders
     *  "00".."23"; 12-hour mode renders "01".."12". AM/PM is NOT added
     *  here — only the faces that already render it (Nothing Red
     *  Outline Date) show it. */
    fun hourText(hour24: Int, is24: Boolean): String {
        if (is24) return "%02d".format(hour24)
        val hour12 = hour24 % 12
        return "%02d".format(if (hour12 == 0) 12 else hour12)
    }

    /** "HH:MM" for a digital face, honouring the same 12/24-hour choice. */
    fun timeText(hour24: Int, minute: Int, is24: Boolean): String =
        hourText(hour24, is24) + ":" + "%02d".format(minute)

    /** Thin line-clock face: outer circle, 12 tick marks, hour + minute hands.
     *  Style "3d": the face casts a soft shadow and every hand casts its own
     *  shadow, so the clock reads as raised off the wallpaper; "simple":
     *  flat, as before; "minimal": thinner hands, no second hand. */
    fun drawLineClock(
        context: Context,
        sizePx: Int,
        accent: Int,
        style: String = WidgetHubPrefs.STYLE_3D,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val thin = sizePx * 0.012f
        val now = Calendar.getInstance()
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL

        if (is3d) {
            // Face drop shadow: soft dark disc offset down-right.
            val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(60, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
        }

        // Outer circle.
        canvas.drawCircle(cx, cy, radius, paint(Color.BLACK, thin * 1.4f, Paint.Style.STROKE))

        // 12 tick marks.
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
            val r2 = radius - sizePx * 0.008f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                paint(Color.BLACK, if (long) thin * 1.6f else thin, Paint.Style.STROKE),
            )
        }

        val hour = now.get(Calendar.HOUR) % 12
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)

        fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
            val a = Math.toRadians(angleDeg)
            val x2 = (cx + length * sin(a)).toFloat()
            val y2 = (cy - length * cos(a)).toFloat()
            if (is3d) {
                // Each hand casts its own soft shadow, down-right.
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = Color.argb(80, 0, 0, 0)
                    this.strokeWidth = width
                    this.style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                val sx = sizePx * 0.008f
                val sy = sizePx * 0.010f
                canvas.drawLine(cx + sx, cy + sy, x2 + sx, y2 + sy, shadowPaint)
            }
            canvas.drawLine(
                cx, cy, x2, y2,
                paint(color, width, Paint.Style.STROKE),
            )
        }
        // Hour + minute hands (black), second hand (accent).
        val hw = if (isMinimal) thin * 1.6f else thin * 2.2f
        val mw = if (isMinimal) thin * 1.2f else thin * 1.6f
        hand((hour + minute / 60.0) * 30.0, radius * 0.52f, hw, Color.BLACK)
        hand((minute + second / 60.0) * 6.0, radius * 0.78f, mw, Color.BLACK)
        if (!isMinimal) {
            hand(second * 6.0, radius * 0.82f, thin * 0.9f, accent)
        }

        // Centre dot.
        canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
        return bitmap
    }

    /**
 * Shared analogue-hand drawing: hour + minute hands (thick) and an optional
 * thin second hand, from the current time. Used by every analogue face so
 * all clocks show the same time the same way.
 */
private fun analogHands(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    hourColor: Int,
    minuteColor: Int,
    secondColor: Int?,
    hourWidth: Float,
    minuteWidth: Float,
    secondWidth: Float,
    shadow: Boolean = false,
) {
    val now = Calendar.getInstance()
    val hour = now.get(Calendar.HOUR) % 12
    val minute = now.get(Calendar.MINUTE)
    val second = now.get(Calendar.SECOND)
    fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
        val a = Math.toRadians(angleDeg)
        val x2 = (cx + length * sin(a)).toFloat()
        val y2 = (cy - length * cos(a)).toFloat()
        if (shadow) {
            // Each hand casts its own soft shadow, down-right.
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.argb(80, 0, 0, 0)
                this.strokeWidth = width
                this.style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val sx = radius * 0.02f
            val sy = radius * 0.025f
            canvas.drawLine(cx + sx, cy + sy, x2 + sx, y2 + sy, shadowPaint)
        }
        canvas.drawLine(
            cx, cy, x2, y2,
            paint(color, width, Paint.Style.STROKE),
        )
    }
    hand((hour + minute / 60.0) * 30.0, radius * 0.52f, hourWidth, hourColor)
    hand((minute + second / 60.0) * 6.0, radius * 0.78f, minuteWidth, minuteColor)
    if (secondColor != null) {
        hand(second * 6.0, radius * 0.82f, secondWidth, secondColor)
    }
}

/** Bold number paint for clock faces (12 / 3 / 6 / 9). */
private fun numberPaint(color: Int, textSize: Float): Paint =
    Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

/** Draw "12", "3", "6", "9" around a face at the given radius. */
private fun faceNumbers(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    textSize: Float,
    color: Int,
) {
    val textPaint = numberPaint(color, textSize)
    val positions = listOf("12" to 0.0, "3" to 90.0, "6" to 180.0, "9" to 270.0)
    for ((label, deg) in positions) {
        val a = Math.toRadians(deg)
        canvas.drawText(
            label,
            (cx + radius * sin(a)).toFloat(),
            (cy - radius * cos(a)).toFloat() + textSize * 0.35f,
            textPaint,
        )
    }
}

/** Draw "XII", "III", "VI", "IX" around a face at the given radius. */
private fun faceRomanNumerals(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    textSize: Float,
    color: Int,
) {
    val textPaint = numberPaint(color, textSize)
    val positions = listOf("XII" to 0.0, "III" to 90.0, "VI" to 180.0, "IX" to 270.0)
    for ((label, deg) in positions) {
        val a = Math.toRadians(deg)
        canvas.drawText(
            label,
            (cx + radius * sin(a)).toFloat(),
            (cy - radius * cos(a)).toFloat() + textSize * 0.35f,
            textPaint,
        )
    }
}

/**
 * Wavy (scalloped) circle path: radius oscillates with [bumps] lobes.
 * Used by the two scalloped analogue clocks (Jeetu's reference images 4 & 5).
 */
private fun scallopedPath(
    cx: Float,
    cy: Float,
    radius: Float,
    bumps: Int,
    depth: Float,
): android.graphics.Path {
    val path = android.graphics.Path()
    val steps = 360
    for (i in 0..steps) {
        val angle = Math.toRadians(i.toDouble())
        val wobble = 0.5 + 0.5 * cos(bumps * angle)
        val r = radius - depth * wobble.toFloat()
        val x = (cx + r * sin(angle)).toFloat()
        val y = (cy - r * cos(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Pixel-style analogue: solid white face, accent-coloured 12/3/6/9,
 * black hands, accent second hand. Follows the user's accent colour.
 */
fun drawAnalogWhite(
    context: Context,
    sizePx: Int,
    accent: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(60, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    canvas.drawCircle(cx, cy, radius, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#22000000"), thin, Paint.Style.STROKE))
    faceNumbers(canvas, cx, cy, radius * 0.72f, sizePx * 0.13f, accent)
    analogHands(
        canvas, cx, cy, radius, Color.BLACK, Color.BLACK,
        if (isMinimal) null else accent,
        if (isMinimal) thin * 1.8f else thin * 2.4f,
        if (isMinimal) thin * 1.4f else thin * 1.8f, thin,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
    return bitmap
}

/** Dark round analogue: dark green-black face, light numbers and hands,
 *  mint second hand (Jeetu's reference image 3). */
fun drawAnalogDark(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val face = Color.parseColor("#1F2A24")
    val light = Color.parseColor("#C9D6CC")
    val mint = Color.parseColor("#8FE3B0")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    canvas.drawCircle(cx, cy, radius, paint(face, 0f, Paint.Style.FILL))
    faceNumbers(canvas, cx, cy, radius * 0.70f, sizePx * 0.16f, light)
    analogHands(
        canvas, cx, cy, radius, light, light,
        if (isMinimal) null else mint,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.6f else thin * 2.0f, thin * 1.1f,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(mint, 0f, Paint.Style.FILL))
    return bitmap
}

/** Scalloped-edge dark analogue: dark face, grey-lavender scalloped rim,
 *  lavender hands, pink dot at 9 o'clock (Jeetu's reference image 4). */
fun drawAnalogScallopedDark(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val rim = Color.parseColor("#6E6E7E")
    val lavender = Color.parseColor("#DCDCF2")
    val hourGrey = Color.parseColor("#9A9AB0")
    val pink = Color.parseColor("#F2A0B5")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    val path = scallopedPath(cx, cy, radius, 12, sizePx * 0.035f)
    if (is3d) {
        // Scalloped face shadow: same path, offset down-right, blurred dark.
        canvas.save()
        canvas.translate(sizePx * 0.012f, sizePx * 0.016f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawPath(path, shadowPaint)
        canvas.restore()
    }
    canvas.drawPath(path, paint(Color.parseColor("#2A2A32"), 0f, Paint.Style.FILL))
    canvas.drawPath(path, paint(rim, thin * 1.6f, Paint.Style.STROKE))
    analogHands(
        canvas, cx, cy, radius * 0.92f, hourGrey, lavender, null,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.8f else thin * 2.2f, thin,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(lavender, 0f, Paint.Style.FILL))
    // Pink dot at 9 o'clock.
    canvas.drawCircle(cx - radius * 0.72f, cy, sizePx * 0.035f, paint(pink, 0f, Paint.Style.FILL))
    return bitmap
}

/** Scalloped mint-outline analogue: mint scalloped rim, pale mint fill,
 *  white hands with a mint edge, small ring dot at 6 o'clock
 *  (Jeetu's reference image 5). */
fun drawAnalogScallopedMint(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val mint = Color.parseColor("#6FAF7E")
    val paleMint = Color.parseColor("#D9EDDC")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    val path = scallopedPath(cx, cy, radius, 12, sizePx * 0.035f)
    if (is3d) {
        canvas.save()
        canvas.translate(sizePx * 0.012f, sizePx * 0.016f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawPath(path, shadowPaint)
        canvas.restore()
    }
    canvas.drawPath(path, paint(paleMint, 0f, Paint.Style.FILL))
    canvas.drawPath(path, paint(mint, thin * 2.2f, Paint.Style.STROKE))
    // White hands with a mint edge: draw the mint line slightly wider first.
    val now = Calendar.getInstance()
    val hour = now.get(Calendar.HOUR) % 12
    val minute = now.get(Calendar.MINUTE)
    fun hand(angleDeg: Double, length: Float, width: Float) {
        val a = Math.toRadians(angleDeg)
        val x2 = (cx + length * sin(a)).toFloat()
        val y2 = (cy - length * cos(a)).toFloat()
        if (is3d) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(80, 0, 0, 0)
                strokeWidth = width + thin * 1.2f
                this.style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
            }
            val sx = sizePx * 0.008f
            val sy = sizePx * 0.010f
            canvas.drawLine(cx + sx, cy + sy, x2 + sx, y2 + sy, shadowPaint)
        }
        canvas.drawLine(cx, cy, x2, y2, paint(mint, width + thin * 1.2f, Paint.Style.STROKE))
        canvas.drawLine(cx, cy, x2, y2, paint(Color.WHITE, width, Paint.Style.STROKE))
    }
    hand((hour + minute / 60.0) * 30.0, radius * 0.45f, if (isMinimal) thin * 1.7f else thin * 2.2f)
    hand(minute * 6.0, radius * 0.62f, if (isMinimal) thin * 1.4f else thin * 1.8f)
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(mint, thin * 0.8f, Paint.Style.STROKE))
    // Small ring dot at 6 o'clock.
    canvas.drawCircle(cx, cy + radius * 0.72f, sizePx * 0.03f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy + radius * 0.72f, sizePx * 0.03f, paint(mint, thin * 0.9f, Paint.Style.STROKE))
    return bitmap
}

/** Roman 3D Analog: ivory face, gold ring, dark-brown Roman numerals
 *  (XII / III / VI / IX) with gold tick marks at the other hours, dark
 *  hands with 3D shadows and a gold second hand. */
fun drawAnalogRoman3D(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val ivory = Color.parseColor("#F7F1E3")
    val brown = Color.parseColor("#3B2F1E")
    val gold = Color.parseColor("#C9A227")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    canvas.drawCircle(cx, cy, radius, paint(ivory, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, radius, paint(gold, thin * 2.0f, Paint.Style.STROKE))
    canvas.drawCircle(cx, cy, radius - thin * 3.0f, paint(Color.parseColor("#E5D9B8"), thin, Paint.Style.STROKE))
    faceRomanNumerals(canvas, cx, cy, radius * 0.68f, sizePx * 0.115f, brown)
    // Gold tick marks at the other 8 hour positions.
    for (i in 0 until 12) {
        if (i % 3 == 0) continue
        val angle = Math.toRadians((i * 30).toDouble())
        val r1 = radius - sizePx * 0.055f
        val r2 = radius - sizePx * 0.015f
        canvas.drawLine(
            (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
            (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
            paint(gold, thin * 1.4f, Paint.Style.STROKE),
        )
    }
    analogHands(
        canvas, cx, cy, radius, brown, brown,
        if (isMinimal) null else gold,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.6f else thin * 2.0f, thin * 1.1f,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(gold, 0f, Paint.Style.FILL))
    return bitmap
}

/** Sunset 3D Analog: warm gradient face (amber over rose over dusk
 *  violet), white tick marks and hands with 3D shadows, gold second
 *  hand. The gradient is the design — no other analog has one. */
fun drawAnalogSunset3D(
    context: Context,
    sizePx: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val radius = sizePx * 0.44f
    val thin = sizePx * 0.012f
    val gold = Color.parseColor("#FFD166")
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    if (is3d) {
        val faceShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
        }
        canvas.drawCircle(cx + sizePx * 0.012f, cy + sizePx * 0.016f, radius, faceShadow)
    }
    val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, cy - radius, 0f, cy + radius,
            intArrayOf(
                Color.parseColor("#FFB347"),
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#7B2D8B"),
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
    }
    canvas.drawCircle(cx, cy, radius, facePaint)
    canvas.drawCircle(cx, cy, radius, paint(Color.argb(120, 255, 255, 255), thin * 1.2f, Paint.Style.STROKE))
    // White tick marks at all 12 hour positions.
    for (i in 0 until 12) {
        val angle = Math.toRadians((i * 30).toDouble())
        val long = i % 3 == 0
        val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
        val r2 = radius - sizePx * 0.008f
        canvas.drawLine(
            (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
            (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
            paint(Color.WHITE, if (long) thin * 1.8f else thin * 1.2f, Paint.Style.STROKE),
        )
    }
    analogHands(
        canvas, cx, cy, radius, Color.WHITE, Color.WHITE,
        if (isMinimal) null else gold,
        if (isMinimal) thin * 2.0f else thin * 2.6f,
        if (isMinimal) thin * 1.6f else thin * 2.0f, thin * 1.1f,
        shadow = is3d,
    )
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(Color.WHITE, 0f, Paint.Style.FILL))
    canvas.drawCircle(cx, cy, thin * 1.6f, paint(gold, thin * 0.8f, Paint.Style.STROKE))
    return bitmap
}

/**
 * Pixel Signature outline digital: huge stacked HH over MM drawn as
 * outlines only (stroke, no fill) in the accent colour — "or go Bolder!"
 * (Jeetu's reference image 8). RemoteViews TextViews cannot stroke text,
 * so this is drawn on a transparent bitmap.
 */
fun drawPixelOutlineDigital(
    context: Context,
    sizePx: Int,
    accent: Int,
    style: String = WidgetHubPrefs.STYLE_3D,
    is24: Boolean = true,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val now = Calendar.getInstance()
    val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
    val minute = "%02d".format(now.get(Calendar.MINUTE))
    val is3d = style == WidgetHubPrefs.STYLE_3D
    val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
    val textSize = when {
        isMinimal -> sizePx * 0.34f
        style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
        else -> sizePx * 0.40f
    }
    val strokeW = when {
        isMinimal -> sizePx * 0.014f
        style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.018f
        else -> sizePx * 0.022f
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accent
        this.textSize = textSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        this.style = Paint.Style.STROKE
        strokeWidth = strokeW
        strokeJoin = Paint.Join.ROUND
    }
    val hourY = sizePx * 0.44f
    val minuteY = sizePx * 0.86f
    if (is3d) {
        // Extruded outline: the stroke itself carries the depth — darker
        // outline layers stacked down-right, bright outline face on top.
        drawExtrudedText(canvas, hour, sizePx / 2f, hourY, textPaint, sizePx)
        drawExtrudedText(canvas, minute, sizePx / 2f, minuteY, textPaint, sizePx)
    } else {
        if (style == WidgetHubPrefs.STYLE_SIMPLE) {
            val shadowPaint = Paint(textPaint).apply {
                color = Color.argb(80, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.008f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawText(hour, sizePx / 2f + sizePx * 0.006f, hourY + sizePx * 0.012f, shadowPaint)
            canvas.drawText(minute, sizePx / 2f + sizePx * 0.006f, minuteY + sizePx * 0.012f, shadowPaint)
        }
        canvas.drawText(hour, sizePx / 2f, hourY, textPaint)
        canvas.drawText(minute, sizePx / 2f, minuteY, textPaint)
    }
    return bitmap
}

/**
     * BOLD compass (v1.2 redo - the old one was invisible on the home
     * screen). Two real bugs fixed:
     *  1. The old face was thin black strokes on a transparent bitmap - no
     *     fill, no contrast - so on a busy or dark wallpaper it vanished.
     *     The new face has a frosted white filled circle behind it
     *     (semi-transparent white, so the wallpaper still shows through
     *     faintly), a thick ring, big bold N/E/S/W, degree tick marks, and
     *     a thick needle with a FILLED triangle arrowhead.
     *  2. The old layout used a 0dp + layout_weight ImageView, which
     *     collapses to 0 size on some launchers - only the two TextViews
     *     below it ever showed. The new layout is ONE full-size ImageView
     *     (see drawWindCompassFull): face + speed + direction are all drawn
     *     on a single bitmap, so there is nothing to collapse or squeeze.
     * Needle points where the wind blows TO (from-direction + 180).
     */
    fun drawCompass(context: Context, sizePx: Int, windFromDeg: Float, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val thin = sizePx * 0.012f

        // Frosted face: translucent white fill + thick dark ring.
        canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#E6FFFFFF"), 0f, Paint.Style.FILL))
        canvas.drawCircle(cx, cy, radius, paint(Color.BLACK, thin * 2.6f, Paint.Style.STROKE))
        // Inner hairline ring for depth.
        canvas.drawCircle(cx, cy, radius * 0.86f, paint(Color.parseColor("#33000000"), thin * 0.8f, Paint.Style.STROKE))

        // Degree tick marks: long at 0/90/180/270, short elsewhere.
        for (i in 0 until 36) {
            val angle = Math.toRadians((i * 10).toDouble())
            val long = i % 9 == 0
            val r1 = radius - if (long) sizePx * 0.075f else sizePx * 0.045f
            val r2 = radius - sizePx * 0.012f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                paint(Color.BLACK, if (long) thin * 1.8f else thin, Paint.Style.STROKE),
            )
        }

        // Big bold N / E / S / W, inside the ring.
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = sizePx * 0.115f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val labels = listOf("N" to 0.0, "E" to 90.0, "S" to 180.0, "W" to 270.0)
        for ((label, deg) in labels) {
            val a = Math.toRadians(deg)
            val r = radius * 0.70f
            canvas.drawText(
                label,
                (cx + r * sin(a)).toFloat(),
                (cy - r * cos(a)).toFloat() + textPaint.textSize * 0.35f,
                textPaint,
            )
        }

        // Needle: thick accent shaft + FILLED triangle arrowhead, pointing
        // where the wind blows towards.
        val toDeg = (windFromDeg + 180f) % 360f
        val a = Math.toRadians(toDeg.toDouble())
        val tipX = (cx + radius * 0.78f * sin(a)).toFloat()
        val tipY = (cy - radius * 0.78f * cos(a)).toFloat()
        val tailX = (cx - radius * 0.38f * sin(a)).toFloat()
        val tailY = (cy + radius * 0.38f * cos(a)).toFloat()
        canvas.drawLine(tipX, tipY, tailX, tailY, paint(accent, thin * 3.4f, Paint.Style.STROKE))
        // Filled arrowhead: tip + two base corners perpendicular to the shaft.
        val headLen = sizePx * 0.11f
        val headHalf = sizePx * 0.045f
        val perp = toDeg + 90.0
        val pa = Math.toRadians(perp)
        val backX = (tipX - headLen * sin(a)).toFloat()
        val backY = (tipY + headLen * cos(a)).toFloat()
        val path = android.graphics.Path().apply {
            moveTo(tipX, tipY)
            lineTo((backX + headHalf * sin(pa)).toFloat(), (backY - headHalf * cos(pa)).toFloat())
            lineTo((backX - headHalf * sin(pa)).toFloat(), (backY + headHalf * cos(pa)).toFloat())
            close()
        }
        canvas.drawPath(path, paint(accent, 0f, Paint.Style.FILL))
        // Tail: small white dot at the back end.
        canvas.drawCircle(tailX, tailY, thin * 1.8f, paint(Color.WHITE, 0f, Paint.Style.FILL))
        canvas.drawCircle(tailX, tailY, thin * 1.8f, paint(accent, thin * 0.9f, Paint.Style.STROKE))
        // Big centre dot.
        canvas.drawCircle(cx, cy, thin * 2.6f, paint(Color.BLACK, 0f, Paint.Style.FILL))
        canvas.drawCircle(cx, cy, thin * 1.2f, paint(Color.WHITE, 0f, Paint.Style.FILL))
        return bitmap
    }

    /**
     * Whole Wind Compass widget on ONE bitmap: bold face on top, speed and
     * direction text below it - so the layout is a single full-size
     * ImageView and nothing can collapse to 0 size (the v1.1 bug). The
     * preview generator draws the same thing (tools/gen_previews.py).
     */
    fun drawWindCompassFull(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        windFromDeg: Float,
        accent: Int,
        speedText: String,
        dirText: String,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Face occupies the top ~72%, text lines below.
        val faceSize = minOf(minOf(widthPx, heightPx), (heightPx * 0.72f).toInt())
        val face = drawCompass(context, faceSize, windFromDeg, accent)
        val faceX = (widthPx - faceSize) / 2f
        canvas.drawBitmap(face, faceX, 0f, null)
        val speedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = heightPx * 0.085f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val dirPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = heightPx * 0.058f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(speedText, widthPx / 2f, heightPx * 0.82f, speedPaint)
        canvas.drawText(dirText, widthPx / 2f, heightPx * 0.93f, dirPaint)
        return bitmap
    }

    /**
     * Pixel Signature stacked digital (v1.2): huge bold HH over MM, drawn on
     * a transparent bitmap so the wallpaper shows through — no box, no
     * block. [fillColor] is the digit fill; [outlineColor] (optional) draws
     * a stroke around each digit first (Crystal Blue = light-blue fill +
     * white outline). Same constants as tools/gen_previews.py.
     */
    /**
     * Retro 8-bit pixel clock — stacked HH over MM drawn as chunky SQUARE
     * pixels from the same 5x7 DOT_FONT grid (Pixel Widgets retro pack
     * style, research 2026-12-05). Amber phosphor on transparent, with a
     * soft offset shadow so the blocks look raised. No box, no colon.
     */
    fun drawRetroPixelClock(
        sizePx: Int,
        pixelColor: Int,
        style: String = WidgetHubPrefs.STYLE_3D,
        is24: Boolean = true,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val pitch = sizePx * 0.062f
        val dot = pitch * 0.82f
        val half = dot / 2f
        val lineW = 11f * pitch
        val startX = (sizePx - lineW) / 2f
        val topHour = sizePx * 0.06f
        val topMinute = topHour + 7f * pitch + sizePx * 0.05f
        fun drawLine(text: String, topY: Float, color: Int, dx: Float, dy: Float) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                this.style = Paint.Style.FILL
            }
            var x = startX + dx
            for (ch in text) {
                val glyph = DOT_FONT[ch] ?: DOT_FONT[' ']!!
                for (row in 0 until 7) {
                    for (col in 0 until 5) {
                        if (glyph[row][col] == '1') {
                            val cx = x + col * pitch
                            val cy = topY + row * pitch + dy
                            canvas.drawRect(cx - half, cy - half, cx + half, cy + half, paint)
                        }
                    }
                }
                x += 6f * pitch
            }
        }
        val shadow = Color.argb(70, 0, 0, 0)
        val dx = sizePx * 0.012f
        val dy = sizePx * 0.014f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        if (is3d) {
            // REAL 3D pixels: soft shadow, then 3 darker-amber extrusion
            // layers stacked down-right, then the bright amber face.
            drawLine(hour, topHour, shadow, dx * 2f, dy * 2f)
            drawLine(minute, topMinute, shadow, dx * 2f, dy * 2f)
            val ex = sizePx * 0.006f
            val ey = sizePx * 0.007f
            for (i in 3 downTo 1) {
                val layerColor = shadeColor(pixelColor, 1f - 0.16f * i)
                drawLine(hour, topHour, layerColor, ex * i, ey * i)
                drawLine(minute, topMinute, layerColor, ex * i, ey * i)
            }
        } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
            drawLine(hour, topHour, shadow, dx, dy)
            drawLine(minute, topMinute, shadow, dx, dy)
        }
        drawLine(hour, topHour, pixelColor, 0f, 0f)
        drawLine(minute, topMinute, pixelColor, 0f, 0f)
        return bitmap
    }

    /**
     * Pixel Signature stacked HH over MM digits. Style "3d" (default):
     * REAL extrusion — soft shadow, stacked darker side layers, gradient
     * top face, top highlight — so the digits read as raised blocks;
     * "simple": flat, one soft shadow, slightly smaller with more
     * whitespace; "minimal": flat, regular weight, smaller still, lots of
     * whitespace. Transparent background in every style — the wallpaper
     * always shows through.
     */
    fun drawPixelSignature(
        context: Context,
        sizePx: Int,
        fillColor: Int,
        outlineColor: Int? = null,
        style: String = com.widgethub.app.WidgetHubPrefs.STYLE_3D,
        is24: Boolean = true,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val cx = sizePx / 2f
        val textSize = when (style) {
            com.widgethub.app.WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            com.widgethub.app.WidgetHubPrefs.STYLE_MINIMAL -> sizePx * 0.34f
            else -> sizePx * 0.40f
        }
        val weight = if (style == com.widgethub.app.WidgetHubPrefs.STYLE_MINIMAL) {
            Typeface.NORMAL
        } else {
            Typeface.BOLD
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, weight)
            textAlign = Paint.Align.CENTER
        }
        val is3d = style == com.widgethub.app.WidgetHubPrefs.STYLE_3D
        if (is3d) {
            // REAL 3D (v1.3): extruded digits — soft shadow, stacked darker
            // side layers, gradient top face, top highlight. Reads from the
            // front, not just a flat shadow.
            drawExtrudedText(canvas, hour, cx, hourY, textPaint, sizePx)
            drawExtrudedText(canvas, minute, cx, minuteY, textPaint, sizePx)
        } else {
            if (style == com.widgethub.app.WidgetHubPrefs.STYLE_SIMPLE) {
                // Simple: flat digits, one soft shadow, no extrusion.
                val shadowPaint = Paint(textPaint).apply {
                    color = android.graphics.Color.argb(90, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.008f, BlurMaskFilter.Blur.NORMAL)
                }
                val dy = sizePx * 0.012f
                val dx = sizePx * 0.006f
                canvas.drawText(hour, cx + dx, hourY + dy, shadowPaint)
                canvas.drawText(minute, cx + dx, minuteY + dy, shadowPaint)
            }
            canvas.drawText(hour, cx, hourY, textPaint)
            canvas.drawText(minute, cx, minuteY, textPaint)
        }
        if (outlineColor != null && style != com.widgethub.app.WidgetHubPrefs.STYLE_MINIMAL) {
            val strokePaint = Paint(textPaint).apply {
                color = outlineColor
                this.style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.022f
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawText(hour, cx, hourY, strokePaint)
            canvas.drawText(minute, cx, minuteY, strokePaint)
        }
        return bitmap
    }

    /**
     * Lighten (factor > 1) or darken (factor < 1) a colour, keeping alpha.
     * Used for the extrusion side layers (each step a touch darker).
     */
    fun shadeColor(color: Int, factor: Float): Int {
        val a = Color.alpha(color)
        val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(a, r, g, b)
    }

    /**
     * REAL 3D text (v1.3 — the core fix for "flat from the front"): draws
     * [text] with depth that reads face-on — a soft blurred drop shadow,
     * [layers] stacked extrusion steps down-right (each step darker, like
     * the side of a raised block), a top face with a light-to-base
     * vertical gradient, and a crisp white highlight along the top edge.
     * [textPaint] is used as-is (fill or stroke), centred at ([cx],
     * [baselineY]). [depthPx] is the total extrusion depth.
     */
    fun drawExtrudedText(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        textPaint: Paint,
        sizePx: Int,
        layers: Int = 4,
        depthPx: Float = sizePx * 0.03f,
        withShadow: Boolean = true,
        withHighlight: Boolean = true,
    ) {
        val baseColor = textPaint.color
        val textSize = textPaint.textSize
        if (withShadow) {
            val shadowPaint = Paint(textPaint).apply {
                color = Color.argb(110, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.012f, BlurMaskFilter.Blur.NORMAL)
                shader = null
            }
            canvas.drawText(text, cx + depthPx * 1.6f, baselineY + depthPx * 1.6f, shadowPaint)
        }
        if (layers > 0) {
            val dx = depthPx / layers
            val dy = depthPx / layers
            for (i in layers downTo 1) {
                val layerPaint = Paint(textPaint).apply {
                    color = shadeColor(baseColor, 1f - 0.10f * i)
                    shader = null
                    maskFilter = null
                }
                canvas.drawText(text, cx + dx * i, baselineY + dy * i, layerPaint)
            }
        }
        val facePaint = Paint(textPaint).apply {
            shader = LinearGradient(
                0f, baselineY - textSize, 0f, baselineY,
                shadeColor(baseColor, 1.25f), baseColor,
                Shader.TileMode.CLAMP,
            )
            maskFilter = null
        }
        canvas.drawText(text, cx, baselineY, facePaint)
        if (withHighlight) {
            val hiPaint = Paint(textPaint).apply {
                color = Color.argb(40, 255, 255, 255)
                shader = null
                maskFilter = null
            }
            canvas.drawText(text, cx, baselineY - sizePx * 0.008f, hiPaint)
        }
    }

    /**
     * 3D Block Digital — chunky white digits extruded off dark slate blocks,
     * one block per row (HH over MM). The blocks themselves are bevelled:
     * light top edge, dark bottom edge, soft shadow underneath.
     */
    fun drawDigital3DBlock(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.26f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.28f
            else -> sizePx * 0.30f
        }
        val blockW = sizePx * 0.86f
        val blockH = sizePx * 0.36f
        val rows = listOf(
            hour to sizePx * 0.08f,
            minute to sizePx * 0.52f,
        )
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, top) in rows) {
            val block = RectF(cx - blockW / 2f, top, cx + blockW / 2f, top + blockH)
            if (!isMinimal) {
                // Block shadow + bevelled dark slate block.
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(90, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(
                    RectF(block.left, block.top + sizePx * 0.02f, block.right, block.bottom + sizePx * 0.02f),
                    sizePx * 0.05f, sizePx * 0.05f, shadowPaint,
                )
                val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#222831")
                }
                canvas.drawRoundRect(block, sizePx * 0.05f, sizePx * 0.05f, blockPaint)
                val bevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(110, 255, 255, 255)
                    this.style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.008f
                }
                canvas.drawRoundRect(
                    RectF(block.left + sizePx * 0.008f, block.top + sizePx * 0.008f,
                        block.right - sizePx * 0.008f, block.bottom - sizePx * 0.008f),
                    sizePx * 0.045f, sizePx * 0.045f, bevelPaint,
                )
                // Accent base strip under the block.
                val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = WidgetHubPrefs.DEFAULT_ACCENT
                }
                canvas.drawRoundRect(
                    RectF(block.left + sizePx * 0.06f, block.bottom - sizePx * 0.02f,
                        block.right - sizePx * 0.06f, block.bottom + sizePx * 0.01f),
                    sizePx * 0.01f, sizePx * 0.01f, stripPaint,
                )
            }
            val baseline = top + blockH * 0.72f
            if (is3d) {
                drawExtrudedText(canvas, text, cx, baseline, digitPaint, sizePx, layers = 5)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                val shadowPaint = Paint(digitPaint).apply {
                    color = Color.argb(80, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.008f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, cx + sizePx * 0.006f, baseline + sizePx * 0.01f, shadowPaint)
                canvas.drawText(text, cx, baseline, digitPaint)
            } else {
                val thinPaint = Paint(digitPaint).apply {
                    color = Color.parseColor("#222831")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, baseline, thinPaint)
            }
        }
        return bitmap
    }

    /**
     * Neon 3D Digital — hot-pink neon digits: a blurred glow halo, darker
     * magenta extrusion layers, and a bright almost-white core.
     */
    fun drawNeon3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val neon = Color.parseColor("#FF2E93")
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neon
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (!isMinimal) {
                // Glow halo: same glyphs, blurred, in neon, two passes.
                for ((radius, alpha) in listOf(sizePx * 0.03f to 70, sizePx * 0.014f to 130)) {
                    val glowPaint = Paint(corePaint).apply {
                        color = Color.argb(alpha, Color.red(neon), Color.green(neon), Color.blue(neon))
                        maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawText(text, cx, y, glowPaint)
                }
            }
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, corePaint, sizePx, layers = 4, withShadow = false)
            } else {
                canvas.drawText(text, cx, y, corePaint)
            }
            // Bright core: thin white-pink pass on top so the digits burn.
            val brightPaint = Paint(corePaint).apply {
                color = Color.argb(if (isMinimal) 0 else 150, 255, 255, 255)
            }
            if (!isMinimal) {
                canvas.drawText(text, cx, y - sizePx * 0.004f, brightPaint)
            }
        }
        return bitmap
    }

    /**
     * Glass 3D Digital — 4x2 frosted glass panel (translucent white, top
     * gloss, bright rim, soft shadow) with raised glossy dark digits
     * "10:09" on one line and the date underneath.
     */
    fun drawGlass3DDigital(widthPx: Int, heightPx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = timeText(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), is24)
        val date = java.text.SimpleDateFormat("EEEE, d MMMM", java.util.Locale.getDefault()).format(now.time)
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val pad = widthPx * 0.03f
        val panel = RectF(pad, heightPx * 0.08f, widthPx - pad, heightPx * 0.92f)
        val radius = heightPx * 0.12f
        if (!isMinimal) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 0, 0, 0)
                maskFilter = BlurMaskFilter(heightPx * 0.04f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRoundRect(
                RectF(panel.left, panel.top + heightPx * 0.05f, panel.right, panel.bottom + heightPx * 0.05f),
                radius, radius, shadowPaint,
            )
        }
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(if (isMinimal) 30 else 110, 255, 255, 255)
        }
        canvas.drawRoundRect(panel, radius, radius, glassPaint)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, 255, 255, 255)
            this.style = Paint.Style.STROKE
            strokeWidth = heightPx * 0.012f
        }
        canvas.drawRoundRect(panel, radius, radius, rimPaint)
        // Top gloss: soft white band across the top of the panel.
        canvas.save()
        canvas.clipRect(panel.left, panel.top, panel.right, panel.top + panel.height() * 0.45f)
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 255, 255, 255)
        }
        canvas.drawRoundRect(panel, radius, radius, glossPaint)
        canvas.restore()
        val digitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2430")
            textSize = heightPx * 0.52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val timeY = heightPx * 0.58f
        if (is3d) {
            drawExtrudedText(canvas, time, widthPx / 2f, timeY, digitPaint, heightPx, layers = 4)
        } else {
            canvas.drawText(time, widthPx / 2f, timeY, digitPaint)
        }
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#555555")
            textSize = heightPx * 0.13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(date, widthPx / 2f, heightPx * 0.80f, datePaint)
        return bitmap
    }

    /**
     * Metal 3D Digital — brushed-metal digits: silver vertical gradient,
     * white top bevel, dark bottom edge, dark-grey extrusion behind.
     */
    fun drawMetal3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val metal = Color.parseColor("#B9BEC6")
        val metalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = metal
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                // Extrusion in dark steel, no black shadow (metal sits on light).
                val depth = sizePx * 0.028f
                for (i in 4 downTo 1) {
                    val layerPaint = Paint(metalPaint).apply {
                        color = shadeColor(Color.parseColor("#5A5F66"), 1f - 0.08f * i)
                        shader = null
                    }
                    canvas.drawText(text, cx + depth / 4 * i, y + depth / 4 * i, layerPaint)
                }
                // Brushed face: silver gradient, then bevel edges.
                val facePaint = Paint(metalPaint).apply {
                    shader = LinearGradient(
                        0f, y - textSize, 0f, y,
                        Color.parseColor("#F2F3F5"), Color.parseColor("#8F959D"),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawText(text, cx, y, facePaint)
                val topBevel = Paint(metalPaint).apply {
                    color = Color.argb(160, 255, 255, 255)
                    shader = null
                }
                canvas.drawText(text, cx, y - sizePx * 0.006f, topBevel)
                val bottomEdge = Paint(metalPaint).apply {
                    color = Color.argb(120, 40, 42, 48)
                    shader = null
                }
                canvas.drawText(text, cx, y + sizePx * 0.006f, bottomEdge)
                // Re-draw the face so the bevels read as edges, not ghosts.
                canvas.drawText(text, cx, y, facePaint)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                val facePaint = Paint(metalPaint).apply {
                    shader = LinearGradient(
                        0f, y - textSize, 0f, y,
                        Color.parseColor("#EDEEF0"), Color.parseColor("#9AA0A8"),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawText(text, cx, y, facePaint)
            } else {
                val thinPaint = Paint(metalPaint).apply {
                    color = Color.parseColor("#6E737B")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
            }
        }
        return bitmap
    }

    /**
     * Clay 3D Digital — soft pastel clay digits: puffy thick outline in a
     * lighter pastel, peach fill, darker-peach extrusion, big soft shadow.
     */
    fun drawClay3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val clay = Color.parseColor("#FFB59E")
        val clayLight = Color.parseColor("#FFD9CC")
        val clayDark = Color.parseColor("#E88A6D")
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = clay
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                // Big soft shadow under the puffy digits.
                val shadowPaint = Paint(fillPaint).apply {
                    color = Color.argb(70, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.02f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, cx + sizePx * 0.02f, y + sizePx * 0.03f, shadowPaint)
                // Puffy outline: thick lighter stroke behind the fill.
                val puffPaint = Paint(fillPaint).apply {
                    color = clayLight
                    this.style = Paint.Style.STROKE
                    strokeWidth = sizePx * 0.075f
                    strokeJoin = Paint.Join.ROUND
                }
                // Extrusion in darker clay, then the puffy face on top.
                val depth = sizePx * 0.026f
                for (i in 3 downTo 1) {
                    val layerPaint = Paint(puffPaint).apply {
                        color = clayDark
                        shader = null
                    }
                    canvas.drawText(text, cx + depth / 3 * i, y + depth / 3 * i, layerPaint)
                }
                canvas.drawText(text, cx, y, puffPaint)
                canvas.drawText(text, cx, y, fillPaint)
                // Soft top light on the clay.
                val hiPaint = Paint(fillPaint).apply {
                    color = Color.argb(60, 255, 255, 255)
                }
                canvas.drawText(text, cx, y - sizePx * 0.008f, hiPaint)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                val shadowPaint = Paint(fillPaint).apply {
                    color = Color.argb(60, 0, 0, 0)
                    maskFilter = BlurMaskFilter(sizePx * 0.01f, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawText(text, cx + sizePx * 0.008f, y + sizePx * 0.014f, shadowPaint)
                canvas.drawText(text, cx, y, fillPaint)
            } else {
                val thinPaint = Paint(fillPaint).apply {
                    color = clayDark
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
            }
        }
        return bitmap
    }

    /**
     * Minimal 3D Digital — thin digits with one LONG soft shadow stretching
     * down-right (the whole look is the shadow). Even Minimal keeps a faint
     * long shadow — that is the design of this clock.
     */
    fun drawMinimal3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val shadowLen = when {
            isMinimal -> sizePx * 0.045f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.06f
            else -> sizePx * 0.085f
        }
        val shadowAlpha = if (isMinimal) 45 else 70
        val textSize = when {
            isMinimal -> sizePx * 0.36f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val thinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F2430")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            val shadowPaint = Paint(thinPaint).apply {
                color = Color.argb(shadowAlpha, 0, 0, 0)
                maskFilter = BlurMaskFilter(sizePx * 0.014f, BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawText(text, cx + shadowLen, y + shadowLen, shadowPaint)
            if (style == WidgetHubPrefs.STYLE_3D) {
                // One subtle extrusion step so the digits lift off the shadow.
                val layerPaint = Paint(thinPaint).apply {
                    color = Color.parseColor("#6E737B")
                }
                canvas.drawText(text, cx + sizePx * 0.006f, y + sizePx * 0.006f, layerPaint)
            }
            canvas.drawText(text, cx, y, thinPaint)
        }
        return bitmap
    }

    /**
     * Aurora 3D Digital — digits with a horizontal aurora gradient
     * (cyan over violet over pink) on the face, deep-violet extrusion
     * and a soft shadow. Simple keeps the gradient flat; Minimal is a
     * thin single-colour violet.
     */
    fun drawAurora3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7C5CFF")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, basePaint, sizePx, layers = 4)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, basePaint)
            } else {
                val thinPaint = Paint(basePaint).apply {
                    color = Color.parseColor("#8B7CF6")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
                continue
            }
            // Aurora face: horizontal cyan-violet-pink gradient over the
            // extruded (or flat) digits, so the top face shimmers.
            val halfW = basePaint.measureText(text) / 2f
            val auroraPaint = Paint(basePaint).apply {
                shader = LinearGradient(
                    cx - halfW, 0f, cx + halfW, 0f,
                    intArrayOf(
                        Color.parseColor("#22D3EE"),
                        Color.parseColor("#8B5CF6"),
                        Color.parseColor("#F472B6"),
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawText(text, cx, y, auroraPaint)
        }
        return bitmap
    }

    /**
     * Gold 3D Digital — gold digits: a light-to-deep gold gradient face,
     * dark-gold extrusion behind, soft shadow. Distinct from Metal (which
     * is silver). Simple keeps the gradient flat; Minimal is thin dark gold.
     */
    fun drawGold3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9970D")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, basePaint, sizePx, layers = 4)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, basePaint)
            } else {
                val thinPaint = Paint(basePaint).apply {
                    color = Color.parseColor("#8A6D1B")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
                continue
            }
            // Gold face: pale-gold top fading to deep gold at the bottom.
            val goldPaint = Paint(basePaint).apply {
                shader = LinearGradient(
                    0f, y - textSize, 0f, y,
                    Color.parseColor("#F9E08A"), Color.parseColor("#B8860B"),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawText(text, cx, y, goldPaint)
        }
        return bitmap
    }

    /**
     * Outline Neon 3D Digital — cyan neon OUTLINE digits (stroke, no
     * fill): a blurred glow halo, darker-cyan extrusion layers, and a
     * pale-cyan inner edge. Distinct from Neon (solid pink fill) and
     * from Pixel Outline (accent outline, no glow, no extrusion).
     */
    fun drawOutlineNeon3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val neon = Color.parseColor("#00E5FF")
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = neon
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            this.style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.022f
            strokeJoin = Paint.Join.ROUND
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (!isMinimal) {
                // Glow halo: same outline glyphs, blurred, two passes.
                for ((radius, alpha) in listOf(sizePx * 0.03f to 70, sizePx * 0.014f to 130)) {
                    val glowPaint = Paint(outlinePaint).apply {
                        color = Color.argb(alpha, Color.red(neon), Color.green(neon), Color.blue(neon))
                        maskFilter = BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
                    }
                    canvas.drawText(text, cx, y, glowPaint)
                }
            }
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, outlinePaint, sizePx, layers = 4, withShadow = false)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, outlinePaint)
            } else {
                val thinPaint = Paint(outlinePaint).apply {
                    color = Color.parseColor("#0891B2")
                    strokeWidth = sizePx * 0.012f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
            }
            // Bright inner edge: thin pale-cyan stroke on top.
            if (!isMinimal) {
                val brightPaint = Paint(outlinePaint).apply {
                    color = Color.argb(150, 165, 243, 252)
                    strokeWidth = sizePx * 0.008f
                }
                canvas.drawText(text, cx, y - sizePx * 0.004f, brightPaint)
            }
        }
        return bitmap
    }

    /**
     * Wood 3D Digital — warm wood-tone digits: a light-to-deep wood
     * gradient face, a darker wood edge, brown extrusion and a soft
     * shadow. Distinct from Clay (peach, puffy) and Metal (silver).
     * Simple keeps the gradient flat; Minimal is thin dark wood.
     */
    fun drawWood3DDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val cx = sizePx / 2f
        val hourY = sizePx * 0.44f
        val minuteY = sizePx * 0.86f
        val is3d = style == WidgetHubPrefs.STYLE_3D
        val isMinimal = style == WidgetHubPrefs.STYLE_MINIMAL
        val textSize = when {
            isMinimal -> sizePx * 0.34f
            style == WidgetHubPrefs.STYLE_SIMPLE -> sizePx * 0.38f
            else -> sizePx * 0.40f
        }
        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8B5A2B")
            this.textSize = textSize
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        for ((text, y) in listOf(hour to hourY, minute to minuteY)) {
            if (is3d) {
                drawExtrudedText(canvas, text, cx, y, basePaint, sizePx, layers = 4)
            } else if (style == WidgetHubPrefs.STYLE_SIMPLE) {
                canvas.drawText(text, cx, y, basePaint)
            } else {
                val thinPaint = Paint(basePaint).apply {
                    color = Color.parseColor("#6B4423")
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                }
                canvas.drawText(text, cx, y, thinPaint)
                continue
            }
            // Dark wood edge behind the gradient face.
            val edgePaint = Paint(basePaint).apply {
                color = Color.parseColor("#5D3A17")
                this.style = Paint.Style.STROKE
                strokeWidth = sizePx * 0.02f
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawText(text, cx, y, edgePaint)
            val woodPaint = Paint(basePaint).apply {
                shader = LinearGradient(
                    0f, y - textSize, 0f, y,
                    Color.parseColor("#D9A066"), Color.parseColor("#7A4A21"),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawText(text, cx, y, woodPaint)
        }
        return bitmap
    }

    /**
     * Bitmap size for a Nothing widget from the launcher's real widget
     * options (minWidth/minHeight in dp) — so the black face fills the
     * widget exactly instead of letterboxing (the v1.1 Nothing Music bug:
     * a square bitmap in a wider-than-tall widget left transparent bands
     * and the buttons landed outside the black block). Falls back to the
     * given defaults when no options exist yet.
     */
    fun nothingWidgetSizePx(
        context: Context,
        appWidgetId: Int,
        defaultWdp: Int,
        defaultHdp: Int,
    ): Pair<Int, Int> {
        val manager = AppWidgetManager.getInstance(context)
        val options = manager.getAppWidgetOptions(appWidgetId)
        val density = context.resources.displayMetrics.density
        val wDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, defaultWdp)
        val hDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, defaultHdp)
        val wPx = (wDp * density).toInt().coerceAtLeast(200)
        val hPx = (hDp * density).toInt().coerceAtLeast(200)
        return wPx to hPx
    }

    /**
     * Thin progress ring on a transparent bitmap.
     * @param fraction 0..1 filled portion (accent arc), the rest is a faint track.
     */
    /**
     * 3D donut ring: soft drop shadow behind the ring, a glossy highlight
     * on the top-left of the progress arc, and a big centre value with a
     * small sub-label — so ring widgets (Storage, Steps, Battery) look
     * raised and premium instead of flat. Transparent background.
     * Used colour = [usedColor] arc, rest = light track.
     */
    fun drawDonut3D(
        sizePx: Int,
        fraction: Float,
        usedColor: Int,
        trackColor: Int = Color.parseColor("#22000000"),
        centerText: String,
        centerSubtext: String = "",
        accent: Int = usedColor,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = sizePx * 0.075f
        val inset = stroke * 0.9f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val shadowRect = RectF(inset, inset + sizePx * 0.012f, sizePx - inset, sizePx - inset + sizePx * 0.012f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 0, 0, 0)
            style = Paint.Style.STROKE
            this.strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        // Soft drop shadow (whole ring, offset down a hair).
        canvas.drawArc(shadowRect, 0f, 360f, false, shadowPaint)
        // Track.
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackColor
            style = Paint.Style.STROKE
            this.strokeWidth = stroke
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)
        // Used arc from 12 o'clock.
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = usedColor
                style = Paint.Style.STROKE
                this.strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, -90f, 360f * clamped, false, arcPaint)
            // Glossy highlight: thin white arc over the top of the used arc.
            val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(90, 255, 255, 255)
                style = Paint.Style.STROKE
                this.strokeWidth = stroke * 0.32f
                strokeCap = Paint.Cap.ROUND
            }
            val glossRect = RectF(
                rect.left, rect.top - stroke * 0.28f,
                rect.right, rect.bottom - stroke * 0.28f,
            )
            canvas.drawArc(glossRect, -90f, (360f * clamped).coerceAtMost(120f), false, glossPaint)
        }
        // Centre value.
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = sizePx * 0.20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#666666")
            textSize = sizePx * 0.075f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        val cy = sizePx * (if (centerSubtext.isEmpty()) 0.57f else 0.52f)
        canvas.drawText(centerText, sizePx / 2f, cy, valuePaint)
        if (centerSubtext.isNotEmpty()) {
            canvas.drawText(centerSubtext, sizePx / 2f, sizePx * 0.66f, subPaint)
        }
        return bitmap
    }

    /**
     * Raised glossy circular button (e.g. music play/pause, torch):
     * solid accent disc, soft shadow underneath, white gloss arc across
     * the top — reads as a physical button, not a flat circle.
     */
    fun drawGlossyButton(sizePx: Int, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val r = sizePx * 0.44f
        // Shadow.
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(80, 0, 0, 0)
        }
        canvas.drawCircle(cx, cy + sizePx * 0.03f, r, shadowPaint)
        // Disc.
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        canvas.drawCircle(cx, cy, r, discPaint)
        // Top gloss: soft white ellipse clipped to the top of the disc.
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 255, 255, 255)
        }
        canvas.save()
        canvas.clipRect(0f, 0f, sizePx.toFloat(), cy)
        canvas.drawOval(
            RectF(cx - r * 0.85f, cy - r * 1.15f, cx + r * 0.85f, cy + r * 0.25f),
            glossPaint,
        )
        canvas.restore()
        return bitmap
    }

    fun drawRing(context: Context, sizePx: Int, fraction: Float, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = sizePx * 0.045f
        val rect = RectF(stroke, stroke, sizePx - stroke, sizePx - stroke)
        // Track.
        canvas.drawArc(rect, 0f, 360f, false, paint(Color.parseColor("#33000000"), stroke, Paint.Style.STROKE))
        // Progress arc, starting at 12 o'clock.
        val clamped = fraction.coerceIn(0f, 1f)
        if (clamped > 0f) {
            canvas.drawArc(rect, -90f, 360f * clamped, false, paint(accent, stroke, Paint.Style.STROKE))
        }
        return bitmap
    }

    // ------------------------------------------------------- Nothing style
    // Nothing-style widgets: black faces, white dot-matrix text, red accent.
    // The dot font is drawn by hand on a 5×7 dot grid (NOT a copied font) —
    // every Nothing widget writes through drawDotText so the whole section
    // shares one look. Faces are black, but the widget root stays
    // transparent: there is no background block behind the face itself.

    /**
     * 5×7 dot-matrix glyphs. Each row is a 5-bit string ('1' = dot on).
     * Only the characters the Nothing widgets actually use are defined;
     * unknown characters render as a blank (same as a space).
     */
    private val DOT_FONT: Map<Char, Array<String>> = mapOf(
        '0' to arrayOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to arrayOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to arrayOf("01110", "10001", "00001", "00110", "01000", "10000", "11111"),
        '3' to arrayOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
        '4' to arrayOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to arrayOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to arrayOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to arrayOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to arrayOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to arrayOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        ':' to arrayOf("00000", "00100", "00000", "00000", "00000", "00100", "00000"),
        '%' to arrayOf("11001", "11010", "00010", "00100", "01000", "01011", "10011"),
        '.' to arrayOf("00000", "00000", "00000", "00000", "00000", "01100", "01100"),
        '-' to arrayOf("00000", "00000", "00000", "01110", "00000", "00000", "00000"),
        '/' to arrayOf("00001", "00010", "00010", "00100", "01000", "01000", "10000"),
        '+' to arrayOf("00000", "00100", "00100", "01110", "00100", "00100", "00000"),
        '°' to arrayOf("01100", "10010", "10010", "01100", "00000", "00000", "00000"),
        'A' to arrayOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
        'B' to arrayOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
        'C' to arrayOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
        'D' to arrayOf("11100", "10010", "10001", "10001", "10001", "10010", "11100"),
        'E' to arrayOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
        'F' to arrayOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
        'G' to arrayOf("01110", "10001", "10000", "10111", "10001", "10001", "01111"),
        'H' to arrayOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
        'I' to arrayOf("01110", "00100", "00100", "00100", "00100", "00100", "01110"),
        'J' to arrayOf("00001", "00001", "00001", "00001", "10001", "10001", "01110"),
        'K' to arrayOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to arrayOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'M' to arrayOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        'N' to arrayOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
        'O' to arrayOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to arrayOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'Q' to arrayOf("01110", "10001", "10001", "10001", "10101", "10010", "01101"),
        'R' to arrayOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to arrayOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to arrayOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to arrayOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'V' to arrayOf("10001", "10001", "10001", "10001", "01010", "01010", "00100"),
        'W' to arrayOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
        'X' to arrayOf("10001", "10001", "01010", "00100", "01010", "10001", "10001"),
        'Y' to arrayOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
        'Z' to arrayOf("11111", "00001", "00010", "00100", "01000", "10000", "11111"),
        '\'' to arrayOf("00100", "00100", "01000", "00000", "00000", "00000", "00000"),
        ',' to arrayOf("00000", "00000", "00000", "00000", "01100", "00100", "01000"),
        ' ' to arrayOf("00000", "00000", "00000", "00000", "00000", "00000", "00000"),
    )

    /** Width in px of [text] drawn with a dot pitch of [pitch]. */
    fun dotTextWidth(text: String, pitch: Float): Float =
        if (text.isEmpty()) 0f else text.length * 6f * pitch - pitch

    /**
     * Dot pitch that fits [text] into [maxWidth] px, capped at [preferred].
     * Dot text has no wrapping — without this, long labels (SUNRISE AT,
     * CLIPBOARD, DD:HH:MM:SS) overflow the face they are drawn on.
     */
    fun fitPitch(text: String, maxWidth: Float, preferred: Float): Float {
        if (text.isEmpty()) return preferred
        val atOne = dotTextWidth(text, 1f)
        return minOf(preferred, maxWidth / atOne)
    }

    /**
     * Draw [text] in the dot font, centred on [centerX], top edge at [topY].
     * [pitch] is the distance between dot centres; each dot is a filled
     * circle of radius pitch * 0.32. Text is upper-cased first (the font
     * only has capitals).
     */
    fun drawDotText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        topY: Float,
        pitch: Float,
        color: Int,
    ) {
        val upper = text.uppercase()
        val width = dotTextWidth(upper, pitch)
        var x = centerX - width / 2f
        val dotPaint = paint(color, 0f, Paint.Style.FILL)
        for (ch in upper) {
            val glyph = DOT_FONT[ch] ?: DOT_FONT[' ']!!
            for (row in 0 until 7) {
                for (col in 0 until 5) {
                    if (glyph[row][col] == '1') {
                        val cx = x + col * pitch
                        val cy = topY + row * pitch
                        canvas.drawCircle(cx, cy, pitch * 0.32f, dotPaint)
                    }
                }
            }
            x += 6f * pitch
        }
    }

    /** Left-aligned dot text: [leftX] is the left edge of the first dot. */
    fun drawDotTextLeft(
        canvas: Canvas,
        text: String,
        leftX: Float,
        topY: Float,
        pitch: Float,
        color: Int,
    ) {
        val width = dotTextWidth(text.uppercase(), pitch)
        drawDotText(canvas, text, leftX + width / 2f, topY, pitch, color)
    }

    /** Nothing black: the face colour for every Nothing widget. */
    fun nothingBlack(): Int = Color.parseColor("#111111")

    /** Nothing red: the single accent used in the Nothing section. */
    fun nothingRed(): Int = Color.parseColor("#D90007")

    /** Black rounded-rect face on a transparent bitmap. */
    private fun nothingFace(width: Int, height: Int, corner: Float): Pair<Bitmap, Canvas> {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(1f, 1f, width - 1f, height - 1f)
        canvas.drawRoundRect(rect, corner, corner, paint(nothingBlack(), 0f, Paint.Style.FILL))
        canvas.drawRoundRect(
            rect, corner, corner,
            paint(Color.argb(48, 255, 255, 255), maxOf(2f, min(width, height) * 0.004f), Paint.Style.STROKE),
        )
        return bitmap to canvas
    }

    /** 1. Nothing Dot Clock — black circle, dot-matrix HH:MM. */
    fun drawNothingDotClock(context: Context, sizePx: Int, is24: Boolean = true): Bitmap {
        // v1.2: rounded-square face like the approved preview image (was a
        // circle). The root layout also carries the same black background,
        // so the face always fills the widget.
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val now = Calendar.getInstance()
        val time = timeText(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), is24)
        val pitch = sizePx * 0.030f
        val textHeight = 7f * pitch
        drawDotText(canvas, time, cx, cy - textHeight / 2f, pitch, Color.WHITE)
        return bitmap
    }

    /**
     * 2. Nothing CPU — black rounded square: CPU % + SoC model + battery
     * temperature, with a dot bar graph of the last 12 CPU samples.
     * CPU % comes from /proc/stat (a real snapshot, not a made-up number);
     * temperature is the real battery temperature; SoC is the real chip
     * model (Build.SOC_MODEL / HARDWARE).
     */
    fun drawNothingCpu(
        context: Context,
        sizePx: Int,
        cpuPercent: Int,
        tempC: Float,
        socModel: String,
        samples: List<Int>,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val white = Color.WHITE
        val pad = sizePx * 0.09f
        // "CPU" top-left, "41%" top-right.
        drawDotTextLeft(canvas, "CPU", pad, pad, sizePx * 0.022f, white)
        val pct = "$cpuPercent%"
        drawDotText(canvas, pct, sizePx - pad - dotTextWidth(pct, sizePx * 0.022f) / 2f,
            pad, sizePx * 0.022f, white)
        // SoC model + temperature, one line below (pitch fitted to the face).
        val sub = (socModel.take(10) + "  " + "%d°C".format(tempC.toInt())).uppercase()
        val subPitch = fitPitch(sub, sizePx * 0.82f, sizePx * 0.016f)
        drawDotTextLeft(canvas, sub, pad, pad + sizePx * 0.20f, subPitch, white)
        // Dot bar graph: 12 bars across the bottom half.
        val graphTop = sizePx * 0.44f
        val graphBottom = sizePx * 0.88f
        val graphLeft = pad
        val graphRight = sizePx - pad
        val barPitch = (graphRight - graphLeft) / 12f
        val dotPitch = sizePx * 0.016f
        for (i in samples.indices) {
            val value = samples[i].coerceIn(0, 100)
            val barHeight = (graphBottom - graphTop) * value / 100f
            val barCx = graphLeft + barPitch * i + barPitch / 2f
            var y = graphBottom - dotPitch / 2f
            while (y > graphBottom - barHeight) {
                canvas.drawCircle(barCx, y, dotPitch * 0.32f, paint(white, 0f, Paint.Style.FILL))
                y -= dotPitch
            }
        }
        return bitmap
    }

    /** 3. Nothing World Clock — 3 cities in one black bar, each with a
     *  day/night icon, dot-matrix time + city code + offset from this
     *  phone's timezone, and a day timeline with a dot at "now". */
    fun drawNothingWorldClock(context: Context, widthPx: Int, heightPx: Int, is24: Boolean = true): Bitmap {
        val (bitmap, canvas) = nothingFace(widthPx, heightPx, heightPx * 0.12f)
        val white = Color.WHITE
        val red = nothingRed()
        val nowMs = System.currentTimeMillis()
        val localZone = java.util.TimeZone.getDefault()
        val localCode = if (localZone.id == "Asia/Kolkata") "DEL" else "LOC"
        val cities = listOf(
            Triple(localCode, localZone.id, "Local"),
            Triple("NYC", "America/New_York", "New York"),
            Triple("LON", "Europe/London", "London"),
        )
        val deviceOffset = localZone.getOffset(nowMs)
        val colW = widthPx / 3f
        val pitch = widthPx * 0.011f
        val divPaint = paint(Color.argb(32, 255, 255, 255), maxOf(1.5f, widthPx * 0.002f), Paint.Style.STROKE)
        canvas.drawLine(colW, heightPx * 0.14f, colW, heightPx * 0.78f, divPaint)
        canvas.drawLine(colW * 2f, heightPx * 0.14f, colW * 2f, heightPx * 0.78f, divPaint)
        for ((index, city) in cities.withIndex()) {
            val (code, zoneId, _) = city
            val zone = java.util.TimeZone.getTimeZone(zoneId)
            val cal = Calendar.getInstance(zone)
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val minute = cal.get(Calendar.MINUTE)
            val cx = colW * index + colW / 2f
            // Day (sun) or night (moon) icon.
            val iconCy = heightPx * 0.20f
            if (hour in 6..17) {
                canvas.drawCircle(cx, iconCy, heightPx * 0.045f, paint(red, 0f, Paint.Style.FILL))
                for (k in 0 until 8) {
                    val a = Math.toRadians((k * 45).toDouble())
                    val r1 = heightPx * 0.075f
                    val r2 = heightPx * 0.105f
                    canvas.drawLine(
                        (cx + r1 * sin(a)).toFloat(), (iconCy - r1 * cos(a)).toFloat(),
                        (cx + r2 * sin(a)).toFloat(), (iconCy - r2 * cos(a)).toFloat(),
                        paint(white, heightPx * 0.012f, Paint.Style.STROKE),
                    )
                }
            } else {
                canvas.drawCircle(cx, iconCy, heightPx * 0.05f, paint(white, 0f, Paint.Style.FILL))
                canvas.drawCircle(
                    cx + heightPx * 0.025f, iconCy - heightPx * 0.015f,
                    heightPx * 0.045f, paint(nothingBlack(), 0f, Paint.Style.FILL),
                )
            }
            val time = timeText(hour, minute, is24)
            val colMax = colW * 0.88f
            drawDotText(canvas, time, cx, heightPx * 0.34f,
                fitPitch(time, colMax, pitch), white)
            drawDotText(canvas, code, cx, heightPx * 0.52f,
                fitPitch(code, colMax, pitch), if (index == 0) red else white)
            val offsetHours = (zone.getOffset(nowMs) - deviceOffset) / 3600000.0
            val offsetText = when {
                offsetHours == 0.0 -> "LOCAL"
                offsetHours > 0 -> "+${trimOffset(offsetHours)} HRS"
                else -> "${trimOffset(offsetHours)} HRS"
            }
            drawDotText(canvas, offsetText, cx, heightPx * 0.68f,
                fitPitch(offsetText, colW * 0.88f, widthPx * 0.008f), Color.argb(180, 255, 255, 255))
        }
        // Day timeline: 0:00 on the left, now-dot, device time on the right.
        val lineY = heightPx * 0.86f
        val lineLeft = widthPx * 0.06f
        val lineRight = widthPx * 0.94f
        canvas.drawLine(lineLeft, lineY, lineRight, lineY,
            paint(Color.parseColor("#555555"), heightPx * 0.008f, Paint.Style.STROKE))
        val now = Calendar.getInstance()
        val frac = (now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)) / 1440f
        val dotX = lineLeft + (lineRight - lineLeft) * frac
        canvas.drawCircle(dotX, lineY, heightPx * 0.02f, paint(white, 0f, Paint.Style.FILL))
        val timeLabel = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
            .format(now.time)
        val timelinePitch = fitPitch("0:00 HRS", (lineRight - lineLeft) * 0.42f,
            widthPx * 0.007f)
        drawDotTextLeft(canvas, "0:00 HRS", lineLeft, lineY + heightPx * 0.04f,
            timelinePitch, white)
        val rightLabel = timeLabel.uppercase()
        val rightPitch = fitPitch(rightLabel, (lineRight - lineLeft) * 0.42f,
            widthPx * 0.007f)
        drawDotText(canvas, rightLabel,
            lineRight - dotTextWidth(rightLabel, rightPitch) / 2f,
            lineY + heightPx * 0.04f, rightPitch, white)
        return bitmap
    }

    private fun trimOffset(hours: Double): String {
        val whole = hours.toInt()
        val frac = kotlin.math.abs(hours - whole)
        return if (frac < 0.01) whole.toString()
        else String.format(java.util.Locale.US, "%.1f", hours)
    }

    /** 4. Nothing Sunrise — black circle, sun icon, dot-matrix sunrise time.
     *  The time is computed, not fixed: see SunriseCalculator (solar
     *  algorithm from the stored weather latitude/longitude, ±~10 min). */
    fun drawNothingSunrise(context: Context, sizePx: Int, sunriseText: String): Bitmap {
        // v1.2: rounded-square face like the approved preview image.
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val white = Color.WHITE
        // Sun icon: filled circle + 8 rays.
        val sunCy = cy - radius * 0.32f
        canvas.drawCircle(cx, sunCy, radius * 0.10f, paint(white, 0f, Paint.Style.FILL))
        for (k in 0 until 8) {
            val a = Math.toRadians((k * 45).toDouble())
            val r1 = radius * 0.17f
            val r2 = radius * 0.24f
            canvas.drawLine(
                (cx + r1 * sin(a)).toFloat(), (sunCy - r1 * cos(a)).toFloat(),
                (cx + r2 * sin(a)).toFloat(), (sunCy - r2 * cos(a)).toFloat(),
                paint(white, sizePx * 0.012f, Paint.Style.STROKE),
            )
        }
        val maxText = radius * 2f * 0.82f
        drawDotText(canvas, "SUNRISE AT", cx, cy - radius * 0.02f,
            fitPitch("SUNRISE AT", maxText, sizePx * 0.018f), white)
        drawDotText(canvas, sunriseText, cx, cy + radius * 0.28f,
            fitPitch(sunriseText, maxText, sizePx * 0.026f), white)
        return bitmap
    }

    /** 5. Nothing Pomodoro — tall black pill with PO / MO / DO / RO stacked
     *  in dot letters; while a session runs it shows the time left instead.
     *  Tap toggles a 25-minute session (see NothingPomodoroWidget). */
    fun drawNothingPomodoro(
        context: Context,
        sizePx: Int,
        running: Boolean,
        remainingMs: Long,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.16f)
        val white = Color.WHITE
        if (!running) {
            // 4 rows x 8 pitch per row must fit in ~78% of the face height.
            val pitch = minOf(sizePx * 0.045f, sizePx * 0.78f / 31f)
            val rows = listOf("PO", "MO", "DO", "RO")
            val rowHeight = 8f * pitch
            val total = rows.size * rowHeight
            var y = (sizePx - total) / 2f
            for (row in rows) {
                drawDotText(canvas, row, sizePx / 2f, y, pitch, white)
                y += rowHeight
            }
        } else {
            val mins = (remainingMs / 60000L).coerceAtLeast(0L)
            val secs = ((remainingMs % 60000L) / 1000L).coerceAtLeast(0L)
            val time = "%02d:%02d".format(mins, secs)
            val maxText = sizePx * 0.82f
            drawDotText(canvas, "POMODORO", sizePx / 2f, sizePx * 0.28f,
                fitPitch("POMODORO", maxText, sizePx * 0.02f), white)
            drawDotText(canvas, time, sizePx / 2f, sizePx * 0.44f,
                fitPitch(time, maxText, sizePx * 0.042f), nothingRed())
            drawDotText(canvas, "TAP TO STOP", sizePx / 2f, sizePx * 0.68f,
                fitPitch("TAP TO STOP", maxText, sizePx * 0.016f), white)
        }
        return bitmap
    }

    /** 6. Nothing Music — black face with a dark screen strip showing the
     *  current song in dot text, and a dot grid. The big red round button
     *  is a separate ImageView (circle_red drawable) so it can be tapped
     *  for play / pause. */
    fun drawNothingMusic(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        title: String,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(widthPx, heightPx, heightPx * 0.10f)
        val white = Color.WHITE
        val pad = widthPx * 0.06f
        // Screen strip.
        val screen = RectF(pad, pad, widthPx - pad, heightPx * 0.34f)
        canvas.drawRoundRect(screen, heightPx * 0.04f, heightPx * 0.04f,
            paint(Color.parseColor("#222222"), 0f, Paint.Style.FILL))
        val label = title.uppercase().take(16).ifBlank { "NO SONGS" }
        val labelPitch = fitPitch(label, widthPx * 0.78f, widthPx * 0.014f)
        drawDotTextLeft(canvas, label, pad * 1.6f, heightPx * 0.14f,
            labelPitch, white)
        // Dot grid decoration, bottom-left (the red button sits bottom-right).
        val dotPitch = widthPx * 0.022f
        var y = heightPx * 0.48f
        for (row in 0 until 5) {
            var x = pad * 1.6f
            for (col in 0 until 8) {
                canvas.drawCircle(x, y, dotPitch * 0.30f, paint(white, 0f, Paint.Style.FILL))
                x += dotPitch
            }
            y += dotPitch
        }
        return bitmap
    }

    /** 7. Nothing Clipboard — black square, white lock outline, dot text.
     *  Tap opens the quick-note editor (clipboard notes live there). */
    fun drawNothingClipboard(context: Context, sizePx: Int): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.08f)
        val white = Color.WHITE
        val cx = sizePx / 2f
        val lockW = sizePx * 0.20f
        val lockTop = sizePx * 0.24f
        val lockBottom = sizePx * 0.52f
        val stroke = sizePx * 0.014f
        // Shackle: half-circle arc above the body.
        val shackle = RectF(cx - lockW / 2f, lockTop - lockW * 0.45f,
            cx + lockW / 2f, lockTop + lockW * 0.45f)
        canvas.drawArc(shackle, 180f, 180f, false, paint(white, stroke, Paint.Style.STROKE))
        // Body: rounded rect outline + keyhole dot.
        val body = RectF(cx - lockW / 2f, lockTop, cx + lockW / 2f, lockBottom)
        canvas.drawRoundRect(body, sizePx * 0.02f, sizePx * 0.02f,
            paint(white, stroke, Paint.Style.STROKE))
        canvas.drawCircle(cx, (lockTop + lockBottom) / 2f, stroke * 0.9f,
            paint(white, 0f, Paint.Style.FILL))
        drawDotText(canvas, "CLIPBOARD", cx, sizePx * 0.62f,
            fitPitch("CLIPBOARD", sizePx * 0.82f, sizePx * 0.02f), white)
        return bitmap
    }

    /** 8. Nothing Countdown — black wide pill, dot-matrix DD:HH:MM:SS.
     *  Shares the countdown target with the normal Countdown widget
     *  (same per-widget prefs key); tap opens the same config screen. */
    fun drawNothingCountdown(
        context: Context,
        widthPx: Int,
        heightPx: Int,
        label: String,
        days: Long,
        hours: Long,
        minutes: Long,
        seconds: Long,
    ): Bitmap {
        val (bitmap, canvas) = nothingFace(widthPx, heightPx, heightPx * 0.45f)
        val white = Color.WHITE
        val digits = "%02d:%02d:%02d:%02d".format(days, hours, minutes, seconds)
        val shownLabel = label.uppercase().take(14)
        // Label at 0.08H and digits at 0.44H: at 0.14H/0.38H the label's
        // bottom dot row and the digits' top dot row shared the same y and
        // collided on the home screen (found on the preview sheet).
        drawDotText(canvas, shownLabel, widthPx / 2f,
            heightPx * 0.08f,
            fitPitch(shownLabel, widthPx * 0.90f, widthPx * 0.010f), white)
        drawDotText(canvas, digits, widthPx / 2f, heightPx * 0.44f,
            fitPitch(digits, widthPx * 0.92f, widthPx * 0.016f), white)
        return bitmap
    }

    /** 9. Nothing Fidget Spinner — black circle, 3 grey lobes with bearings,
     *  rotated by [angleDeg]. Tap spins it +120° (see NothingFidgetWidget). */
    fun drawFidget(context: Context, sizePx: Int, angleDeg: Float, spins: Int = 0): Bitmap {
        val (bitmap, canvas) = nothingFace(sizePx, sizePx, sizePx * 0.12f)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val body = Color.parseColor("#2A2A2E")
        val lobe = Color.parseColor("#A1A1AA")
        val bearing = Color.parseColor("#18181B")
        val lobeR = sizePx * 0.145f
        val orbit = radius * 0.56f
        val armPaint = paint(body, sizePx * 0.15f, Paint.Style.STROKE).apply {
            strokeCap = Paint.Cap.ROUND
        }
        for (k in 0 until 3) {
            val a = Math.toRadians((angleDeg + k * 120.0).toDouble())
            val lx = (cx + orbit * sin(a)).toFloat()
            val ly = (cy - orbit * cos(a)).toFloat()
            canvas.drawLine(cx, cy, lx, ly, armPaint)
        }
        for (k in 0 until 3) {
            val a = Math.toRadians((angleDeg + k * 120.0).toDouble())
            val lx = (cx + orbit * sin(a)).toFloat()
            val ly = (cy - orbit * cos(a)).toFloat()
            canvas.drawCircle(lx, ly, lobeR, paint(lobe, 0f, Paint.Style.FILL))
            canvas.drawCircle(lx, ly, lobeR * 0.48f, paint(bearing, 0f, Paint.Style.FILL))
            canvas.drawCircle(lx, ly, lobeR * 0.18f, paint(lobe, 0f, Paint.Style.FILL))
        }
        canvas.drawCircle(cx, cy, sizePx * 0.115f, paint(lobe, 0f, Paint.Style.FILL))
        canvas.drawCircle(cx, cy, sizePx * 0.055f, paint(nothingRed(), 0f, Paint.Style.FILL))
        if (spins > 0) {
            val spinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(140, 255, 255, 255)
                textSize = sizePx * 0.068f
                textAlign = Paint.Align.RIGHT
                isFakeBoldText = true
            }
            canvas.drawText("×$spins", sizePx * 0.90f, sizePx * 0.91f, spinPaint)
        }
        return bitmap
    }

    // ------------------------------------------------------- music players
    // v1.2: WidgetHub NO LONGER plays music itself. The in-app local player
    // (MusicPlaybackService + MusicRepository) is deleted. Music widgets
    // only control what is ALREADY playing in another app (Spotify,
    // YT Music, ...) via MediaControlService (notification access).
    // When NOTHING is playing anywhere, tapping a music widget opens the
    // phone's default/local music app (CATEGORY_APP_MUSIC) so the song
    // plays from there — never a dead "NO SONGS" widget, never a fake
    // player. Honest limit (unchanged): widgets can only control what is
    // already playing; they cannot browse Spotify's library or start an
    // arbitrary song — that needs the Spotify Web API + Premium.

    /** True when an external app has an active media session right now. */
    fun useExternal(context: Context): Boolean =
        com.widgethub.app.MediaControlService.hasActiveSession()

    /**
     * Intent that opens the phone's default/local music app. Falls back to
     * a generic audio view intent when no app handles CATEGORY_APP_MUSIC.
     * Used as the tap action whenever nothing is playing anywhere.
     */
    fun openMusicAppIntent(context: Context): Intent {
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC)
        main.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        val pm = context.packageManager
        if (main.resolveActivity(pm) != null) return main
        val view = Intent(Intent.ACTION_VIEW).apply {
            type = "audio/*"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        if (view.resolveActivity(pm) != null) return view
        return Intent(context, com.widgethub.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(com.widgethub.app.MainActivity.EXTRA_TAB, "music")
        }
    }

    /** Activity PendingIntent that opens the local music app. */
    fun openMusicAppPendingIntent(context: Context, requestCode: Int): PendingIntent =
        PendingIntent.getActivity(
            context, requestCode, openMusicAppIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** One PendingIntent for a music button: session active -> a broadcast
     *  back to the widget provider, which forwards it to the active media
     *  session (see MusicWidgetActions); nothing playing -> open the
     *  phone's music app so the song plays from there. */
    fun musicButtonIntent(
        context: Context,
        extAction: String,
        requestCode: Int,
        providerClass: Class<*>,
    ): PendingIntent {
        return if (useExternal(context)) {
            broadcastPendingIntent(context, extAction, requestCode, providerClass)
        } else {
            openMusicAppPendingIntent(context, requestCode)
        }
    }

    /** Everything a music widget needs to draw, from the active session. */
    data class MusicUiState(
        val title: String,
        val artist: String,
        val isPlaying: Boolean,
        val progress: Int,          // 0..100 (external sessions report no position yet)
        val positionText: String,   // app name of the playing app
        val art: Bitmap?,
        val external: Boolean,
        val hasSongs: Boolean,      // false = nothing playing anywhere
    )

    fun musicUiState(context: Context): MusicUiState {
        val ext = com.widgethub.app.MediaControlService.state()
        if (ext != null) {
            return MusicUiState(
                title = ext.title,
                artist = ext.artist,
                isPlaying = ext.isPlaying,
                progress = 0,
                positionText = ext.appName,
                art = ext.art,
                external = true,
                hasSongs = true,
            )
        }
        // Two different empty states: without notification access the
        // widgets can never see a session, so say so (the tap opens the
        // notification-access page); with access, nothing is playing.
        return if (!com.widgethub.app.MediaControlService.isListenerEnabled(context)) {
            MusicUiState(
                title = "Music needs notification access",
                artist = "Tap to allow, then play a song",
                isPlaying = false, progress = 0, positionText = "",
                art = null, external = false, hasSongs = false,
            )
        } else {
            MusicUiState(
                title = "Tap to open your music app",
                artist = "Nothing playing right now",
                isPlaying = false, progress = 0, positionText = "",
                art = null, external = false, hasSongs = false,
            )
        }
    }

    /** Re-draw every music widget (used by MediaControlService on every
     *  session change, and after Stop so all of them show "stopped"). */
    fun refreshMusicWidgets(context: Context) {
        safeRefreshPlaced(context, MusicWidget::class.java, "MusicWidget") { MusicWidget.refresh(context) }
        safeRefreshPlaced(context, SpotifyMusicWidget::class.java, "SpotifyMusicWidget") { SpotifyMusicWidget.refresh(context) }
        safeRefreshPlaced(context, YtMusicWidget::class.java, "YtMusicWidget") { YtMusicWidget.refresh(context) }
        safeRefreshPlaced(context, MinimalMusicWidget::class.java, "MinimalMusicWidget") { MinimalMusicWidget.refresh(context) }
        safeRefreshPlaced(context, BannerMusicWidget::class.java, "BannerMusicWidget") { BannerMusicWidget.refresh(context) }
        safeRefreshPlaced(context, VinylMusicWidget::class.java, "VinylMusicWidget") { VinylMusicWidget.refresh(context) }
        safeRefreshPlaced(context, NothingMusicWidget::class.java, "NothingMusicWidget") { NothingMusicWidget.refresh(context) }
        safeRefreshPlaced(context, AodMusicWidget::class.java, "AodMusicWidget") { AodMusicWidget.refresh(context) }
    }

    /** Accent placeholder banner shown when a song has no embedded art:
     *  solid accent with a white music note. Never a blank/empty banner. */
    fun drawAlbumPlaceholder(context: Context, widthPx: Int, heightPx: Int, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawRect(0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
            paint(accent, 0f, Paint.Style.FILL))
        val white = Color.WHITE
        val cx = widthPx / 2f
        val cy = heightPx / 2f
        val r = minOf(widthPx, heightPx) * 0.16f
        // Quaver: two note heads + stem + flag.
        canvas.drawOval(RectF(cx - r * 1.5f, cy + r * 0.2f, cx - r * 0.5f, cy + r * 0.9f),
            paint(white, 0f, Paint.Style.FILL))
        canvas.drawOval(RectF(cx + r * 0.5f, cy - r * 0.1f, cx + r * 1.5f, cy + r * 0.6f),
            paint(white, 0f, Paint.Style.FILL))
        canvas.drawLine(cx - r * 0.55f, cy + r * 0.5f, cx - r * 0.55f, cy - r * 1.1f,
            paint(white, r * 0.28f, Paint.Style.STROKE))
        canvas.drawLine(cx + r * 1.45f, cy + r * 0.2f, cx + r * 1.45f, cy - r * 1.4f,
            paint(white, r * 0.28f, Paint.Style.STROKE))
        canvas.drawLine(cx + r * 1.45f, cy - r * 1.4f, cx + r * 0.5f, cy - r * 0.9f,
            paint(white, r * 0.28f, Paint.Style.STROKE))
        return bitmap
    }

    /** Centre-crop a bitmap to exactly [widthPx] × [heightPx]. */
    fun centerCrop(bitmap: Bitmap, widthPx: Int, heightPx: Int): Bitmap {
        val srcW = bitmap.width
        val srcH = bitmap.height
        val scale = maxOf(widthPx.toFloat() / srcW, heightPx.toFloat() / srcH)
        val scaled = Bitmap.createScaledBitmap(
            bitmap, (srcW * scale).toInt(), (srcH * scale).toInt(), true,
        )
        val x = (scaled.width - widthPx) / 2
        val y = (scaled.height - heightPx) / 2
        return Bitmap.createBitmap(scaled, x, y, widthPx, heightPx)
    }

    /**
     * Vinyl disc: black disc with grooves, centre label from the album art
     * (or the accent colour), and a centre hole. Rotation is fixed — a
     * home-screen widget cannot animate; the disc is a still image.
     */
    fun drawVinyl(context: Context, sizePx: Int, art: Bitmap?, accent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.46f
        // Soft drop shadow so the record looks raised off the widget.
        canvas.drawCircle(
            cx + sizePx * 0.008f, cy + sizePx * 0.016f, radius,
            paint(Color.argb(70, 0, 0, 0), 0f, Paint.Style.FILL),
        )
        canvas.drawCircle(cx, cy, radius, paint(Color.parseColor("#111111"), 0f, Paint.Style.FILL))
        // Grooves: faint concentric rings.
        val groove = paint(Color.parseColor("#33FFFFFF"), sizePx * 0.004f, Paint.Style.STROKE)
        var r = radius * 0.92f
        while (r > radius * 0.38f) {
            canvas.drawCircle(cx, cy, r, groove)
            r -= sizePx * 0.045f
        }
        // Centre label: album art clipped to a circle, or accent.
        val labelR = radius * 0.34f
        canvas.save()
        val clip = android.graphics.Path().apply {
            addCircle(cx, cy, labelR, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clip)
        if (art != null) {
            val cropped = centerCrop(art, (labelR * 2).toInt(), (labelR * 2).toInt())
            canvas.drawBitmap(cropped, cx - labelR, cy - labelR, null)
        } else {
            canvas.drawCircle(cx, cy, labelR, paint(accent, 0f, Paint.Style.FILL))
        }
        canvas.restore()
        // Top gloss: light catching the vinyl (no animation — a spinning
        // record redrawn every second would cost battery; the research
        // flags per-second animation as a top complaint).
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(50, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.02f
            strokeCap = Paint.Cap.ROUND
        }
        val glossRect = RectF(cx - radius * 0.96f, cy - radius * 0.96f, cx + radius * 0.96f, cy + radius * 0.96f)
        canvas.drawArc(glossRect, 195f, 110f, false, glossPaint)
        canvas.drawCircle(cx, cy, sizePx * 0.02f, paint(Color.WHITE, 0f, Paint.Style.FILL))
        return bitmap
    }


    // ------------------------------------------------------------------ moon phase
    // Moon phase from the date alone (synodic month 29.530588853 days from
    // the known new moon of 2000-01-06 18:14 UTC). No network, no location.
    // Returns (phase name, illumination %, age in days).
    fun moonPhaseInfo(nowMs: Long = System.currentTimeMillis()): Triple<String, Int, Double> {
        val synodic = 29.530588853
        val knownNewMoonMs = 947182440000L // 2000-01-06 18:14 UTC
        val rawAge = ((nowMs - knownNewMoonMs) / 86400000.0) % synodic
        val age = if (rawAge < 0) rawAge + synodic else rawAge
        val illumination = ((1 - cos(2 * Math.PI * age / synodic)) / 2 * 100).toInt()
        val name = when {
            age < 1.84 || age > 27.69 -> "New Moon"
            age < 5.53 -> "Waxing Crescent"
            age < 9.22 -> "First Quarter"
            age < 12.91 -> "Waxing Gibbous"
            age < 16.61 -> "Full Moon"
            age < 20.30 -> "Waning Gibbous"
            age < 23.99 -> "Last Quarter"
            else -> "Waning Crescent"
        }
        return Triple(name, illumination, age)
    }

    /** Moon disc with a terminator shadow carved out (CLEAR xfermode). */
    fun drawMoon(context: Context, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val (_, illumination, age) = moonPhaseInfo()
        val fraction = illumination / 100.0
        val synodic = 29.530588853
        canvas.drawCircle(
            cx, cy, radius,
            paint(Color.parseColor("#EDE8D6"), 0f, Paint.Style.FILL),
        )
        // Dark side: waxing = shadow on the left, waning = shadow on the right.
        val t = (radius * (2 * fraction - 1)).toFloat()
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        if (age < synodic / 2) {
            canvas.drawOval(RectF(cx - radius, cy - radius, cx - t, cy + radius), clearPaint)
        } else {
            canvas.drawOval(RectF(cx + t, cy - radius, cx + radius, cy + radius), clearPaint)
        }
        canvas.drawCircle(
            cx, cy, radius,
            paint(Color.parseColor("#CFC8B4"), sizePx * 0.008f, Paint.Style.STROKE),
        )
        return bitmap
    }

    // ------------------------------------------------------------------ AOD (v1.4, v1.5)
    // Always On Display style (Jeetu's reference image 1000193981_3_4rlu.jpg):
    // thin white lines and text, red only as a small accent (second hand,
    // progress fill). v1.4 filled these bitmaps BLACK first; v1.5 makes
    // them FULLY TRANSPARENT (Jeetu: black background bilkul nahi aana
    // chahiye) — only the lines/text show, the wallpaper shows through.
    // A soft dark shadow under every line/text keeps thin white readable
    // on a light wallpaper; no filled background is ever drawn. AOD
    // widgets have one fixed minimal style; the 3D/Simple/Minimal style
    // setting does not apply to them.
    fun aodWhite(): Int = Color.WHITE
    fun aodGrey(): Int = Color.parseColor("#AAAAAA")
    fun aodRed(): Int = Color.parseColor("#E53935")

    /** Blank AOD canvas: a fully TRANSPARENT bitmap (v1.5 — no black
     *  fill; a fresh ARGB_8888 bitmap is already all-transparent). */
    private fun aodCanvas(widthPx: Int, heightPx: Int): Bitmap {
        return Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    }

    /** Thin (light-weight) white text paint — the AOD look is thin, not
     *  bold. v1.5: a soft dark shadow under the text, so thin white stays
     *  readable on a light wallpaper (no filled background). */
    private fun aodTextPaint(color: Int, textSize: Float): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            this.textSize = textSize
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            setShadowLayer(
                textSize * 0.06f, textSize * 0.02f, textSize * 0.03f,
                Color.argb(170, 0, 0, 0),
            )
        }

    /** AOD line/shape paint with the same soft dark shadow as the text,
     *  so thin white rings, ticks and hands stay readable on a light
     *  wallpaper. [ref] is the face size in px (sizePx / heightPx of the
     *  bitmap being drawn). */
    private fun aodPaint(color: Int, strokeWidth: Float, style: Paint.Style, ref: Float): Paint =
        paint(color, strokeWidth, style).apply {
            setShadowLayer(ref * 0.008f, ref * 0.004f, ref * 0.005f, Color.argb(170, 0, 0, 0))
        }

    /** AOD 1. Digital Clock — 4x2. Big thin white digits "10:09" on one
     *  line, small grey-white date line underneath. Live time + date. */
    fun drawAodDigital(widthPx: Int, heightPx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = timeText(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), is24)
        val date = java.text.SimpleDateFormat(
            "EEEE, d MMMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val timePaint = aodTextPaint(Color.WHITE, heightPx * 0.52f)
        canvas.drawText(time, widthPx / 2f, heightPx * 0.56f, timePaint)
        val datePaint = aodTextPaint(aodGrey(), heightPx * 0.11f)
        canvas.drawText(date, widthPx / 2f, heightPx * 0.70f, datePaint)
        return bitmap
    }

    /** AOD 2. Analog Clock — 2x2. Transparent face, thin white ring,
     *  thin white 12/3/6/9 + tick marks, white hour/minute hands, RED
     *  second hand. Soft dark shadow under every line (v1.5). */
    fun drawAodAnalog(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.44f
        val thin = sizePx * 0.012f
        canvas.drawCircle(cx, cy, radius, aodPaint(Color.WHITE, thin * 1.2f, Paint.Style.STROKE, sizePx.toFloat()))
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.055f else sizePx * 0.035f
            val r2 = radius - sizePx * 0.008f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                aodPaint(Color.WHITE, if (long) thin * 1.4f else thin, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        // Thin (light-weight) 12 / 3 / 6 / 9 — not bold like the other analogs.
        val numPaint = aodTextPaint(Color.WHITE, sizePx * 0.14f)
        val positions = listOf("12" to 0.0, "3" to 90.0, "6" to 180.0, "9" to 270.0)
        for ((label, deg) in positions) {
            val a = Math.toRadians(deg)
            canvas.drawText(
                label,
                (cx + radius * 0.70f * sin(a)).toFloat(),
                (cy - radius * 0.70f * cos(a)).toFloat() + sizePx * 0.14f * 0.35f,
                numPaint,
            )
        }
        analogHands(
            canvas, cx, cy, radius, Color.WHITE, Color.WHITE, aodRed(),
            thin * 2.0f, thin * 1.5f, thin * 0.9f,
            shadow = true,
        )
        canvas.drawCircle(cx, cy, thin * 1.6f, aodPaint(Color.WHITE, 0f, Paint.Style.FILL, sizePx.toFloat()))
        return bitmap
    }

    /** AOD 3. Date Clock — 4x2. Big thin white OUTLINE digits "05:00"
     *  (stroke only, like the reference), date line underneath. */
    fun drawAodDate(widthPx: Int, heightPx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = timeText(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), is24)
        val date = java.text.SimpleDateFormat(
            "EEEE, d MMMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val outlinePaint = aodTextPaint(Color.WHITE, heightPx * 0.52f).apply {
            style = Paint.Style.STROKE
            strokeWidth = heightPx * 0.028f
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawText(time, widthPx / 2f, heightPx * 0.56f, outlinePaint)
        val datePaint = aodTextPaint(aodGrey(), heightPx * 0.11f)
        canvas.drawText(date, widthPx / 2f, heightPx * 0.70f, datePaint)
        return bitmap
    }

    /** AOD 4. Music progress strip — 4x1 widget's thin bar: translucent
     *  dark track, RED fill for [progress] (0..100). External sessions report
     *  no position yet, so progress stays 0 until the service reports one. */
    fun drawAodMusicProgress(widthPx: Int, heightPx: Int, progress: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val cy = heightPx / 2f
        val trackH = heightPx * 0.28f
        canvas.drawRect(
            0f, cy - trackH / 2f, widthPx.toFloat(), cy + trackH / 2f,
            // Translucent dark (v1.5): the wallpaper shows faintly
            // through — a solid dark bar would read as a black block.
            aodPaint(Color.parseColor("#80000000"), 0f, Paint.Style.FILL, heightPx.toFloat()),
        )
        val fillW = widthPx * (progress.coerceIn(0, 100) / 100f)
        if (fillW > 0f) {
            canvas.drawRect(
                0f, cy - trackH / 2f, fillW, cy + trackH / 2f,
                aodPaint(aodRed(), 0f, Paint.Style.FILL, heightPx.toFloat()),
            )
        }
        return bitmap
    }

    /** AOD 5. Battery — 2x2. Thin white ring track, RED progress arc,
     *  white % in the centre, "battery" / "charging" underneath. */
    fun drawAodBattery(sizePx: Int, percent: Int, charging: Boolean): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx * 0.46f
        val radius = sizePx * 0.34f
        val thin = sizePx * 0.012f
        canvas.drawCircle(cx, cy, radius, aodPaint(Color.parseColor("#333333"), thin * 1.6f, Paint.Style.STROKE, sizePx.toFloat()))
        if (percent > 0) {
            val arc = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(
                arc, -90f, 360f * (percent.coerceIn(0, 100) / 100f), false,
                aodPaint(aodRed(), thin * 1.6f, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        val pctPaint = aodTextPaint(Color.WHITE, sizePx * 0.17f)
        canvas.drawText(
            if (percent >= 0) "$percent%" else "—",
            cx, cy + sizePx * 0.17f * 0.35f, pctPaint,
        )
        val labelPaint = aodTextPaint(aodGrey(), sizePx * 0.07f)
        canvas.drawText(
            if (charging) "charging" else "battery",
            cx, sizePx * 0.88f, labelPaint,
        )
        return bitmap
    }

    /** AOD 6. Notes — 2x2. Thin white hairline rounded frame, small
     *  "NOTES" header, the first three saved notes in thin white text
     *  (wrapped, bullet "• " prefix). Same notes + empty state as the
     *  normal Notes widget; tap opens the same editor. */
    fun drawAodNotes(widthPx: Int, heightPx: Int, notes: List<String>): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val pad = widthPx * 0.07f
        val thin = widthPx * 0.006f
        val frame = RectF(pad, pad, widthPx - pad, heightPx - pad)
        canvas.drawRoundRect(
            frame, widthPx * 0.04f, widthPx * 0.04f,
            aodPaint(Color.WHITE, thin * 1.6f, Paint.Style.STROKE, widthPx.toFloat()),
        )
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = aodGrey()
            textSize = heightPx * 0.055f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        var y = pad + heightPx * 0.085f
        canvas.drawText("NOTES", pad * 1.5f, y, headerPaint)
        val notePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = heightPx * 0.062f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        val allEmpty = notes.all { it.isBlank() }
        val maxW = widthPx - pad * 3f
        y += heightPx * 0.10f
        for (i in 0 until 3) {
            val raw = notes.getOrNull(i) ?: ""
            val text = when {
                raw.isNotBlank() -> "• $raw"
                allEmpty && i == 0 -> "Tap to add notes"
                else -> "—"
            }
            // Manual wrap: breakText keeps long notes inside the frame.
            var rest = text
            var lines = 0
            while (rest.isNotEmpty() && lines < 2) {
                val count = notePaint.breakText(rest, true, maxW, null).coerceAtLeast(1)
                val line = rest.substring(0, count)
                canvas.drawText(line, pad * 1.5f, y, notePaint)
                y += heightPx * 0.085f
                rest = rest.substring(count).trimStart()
                lines++
            }
            y += heightPx * 0.02f
            if (y > heightPx - pad * 1.5f) break
        }
        return bitmap
    }

    /** AOD 7. Moon Ring — 2x2. Thin white outer ring with 12 tick marks
     *  (a date dial), the real moon in the centre (same lunar-cycle math
     *  as drawMoon, the unlit part punched out transparent so the moon
     *  reads as a crescent), phase name + illumination below. */
    fun drawAodMoonRing(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx * 0.44f
        val radius = sizePx * 0.36f
        val thin = sizePx * 0.012f
        canvas.drawCircle(cx, cy, radius, aodPaint(Color.WHITE, thin * 1.2f, Paint.Style.STROKE, sizePx.toFloat()))
        for (i in 0 until 12) {
            val angle = Math.toRadians((i * 30).toDouble())
            val long = i % 3 == 0
            val r1 = radius - if (long) sizePx * 0.045f else sizePx * 0.03f
            val r2 = radius - sizePx * 0.006f
            canvas.drawLine(
                (cx + r1 * sin(angle)).toFloat(), (cy - r1 * cos(angle)).toFloat(),
                (cx + r2 * sin(angle)).toFloat(), (cy - r2 * cos(angle)).toFloat(),
                aodPaint(Color.WHITE, if (long) thin * 1.4f else thin, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        val (name, illumination, age) = moonPhaseInfo()
        val fraction = illumination / 100.0
        val synodic = 29.530588853
        val moonR = radius * 0.52f
        canvas.drawCircle(cx, cy, moonR, aodPaint(Color.parseColor("#EDE8D6"), 0f, Paint.Style.FILL, sizePx.toFloat()))
        // Dark side punched out with CLEAR (v1.5): the wallpaper shows
        // through the unlit part, so the moon reads as a crescent — no
        // black blob on the home screen.
        val t = (moonR * (2 * fraction - 1)).toFloat()
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        if (age < synodic / 2) {
            canvas.drawOval(RectF(cx - moonR, cy - moonR, cx - t, cy + moonR), shadowPaint)
        } else {
            canvas.drawOval(RectF(cx + t, cy - moonR, cx + moonR, cy + moonR), shadowPaint)
        }
        canvas.drawCircle(cx, cy, moonR, aodPaint(Color.parseColor("#CFC8B4"), thin * 0.8f, Paint.Style.STROKE, sizePx.toFloat()))
        val namePaint = aodTextPaint(Color.WHITE, sizePx * 0.075f)
        canvas.drawText(name, cx, sizePx * 0.86f, namePaint)
        val illumPaint = aodTextPaint(aodGrey(), sizePx * 0.055f)
        canvas.drawText("$illumination% lit tonight", cx, sizePx * 0.94f, illumPaint)
        return bitmap
    }

    /** AOD 8. Blob Analog — 2x2. Scalloped blob OUTLINE (wavy circle,
     *  like the reference — v1.5: no fill, the old solid navy face read
     *  as a black block), "Sat 05" white text on top, thick white hour
     *  hand + light-grey minute hand, one small grey dot at 9 o'clock. */
    fun drawAodBlobAnalog(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = sizePx * 0.42f
        val thin = sizePx * 0.012f
        val blob = scallopedPath(cx, cy, radius, 7, sizePx * 0.045f)
        // Outline only (v1.5): the old solid navy fill read as a black
        // block on the home screen.
        canvas.drawPath(blob, aodPaint(Color.WHITE, thin * 1.6f, Paint.Style.STROKE, sizePx.toFloat()))
        val now = Calendar.getInstance()
        val day = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.getDefault(),
        ).format(now.time).replaceFirstChar { it.uppercaseChar() }
        val date = "%02d".format(now.get(Calendar.DAY_OF_MONTH))
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.085f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.save()
        canvas.rotate(-9f, cx, cy - radius * 0.52f)
        canvas.drawText("$day $date", cx, cy - radius * 0.52f, labelPaint)
        canvas.restore()
        // Small grey dot at 9 o'clock.
        canvas.drawCircle(
            cx - radius * 0.72f, cy, sizePx * 0.028f,
            aodPaint(Color.parseColor("#9AA3B2"), 0f, Paint.Style.FILL, sizePx.toFloat()),
        )
        analogHands(
            canvas, cx, cy, radius, Color.WHITE, Color.parseColor("#C7CDD6"), null,
            thin * 3.4f, thin * 3.4f, thin,
            shadow = true,
        )
        return bitmap
    }

    /** AOD 9. Bold Condensed Date — 2x2. Very large condensed bold digits
     *  "10 08" (hour white, minute grey-blue), "SATURDAY" below, "12/5"
     *  below that — all left-aligned, stacked. Condensed look via the
     *  system sans-serif-condensed family + a horizontal squeeze. */
    fun drawAodBoldCondensedDate(sizePx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.getDefault(),
        ).format(now.time).uppercase(java.util.Locale.getDefault())
        val monthDay = "%d/%d".format(
            now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH),
        )
        val x = sizePx * 0.08f
        fun condensed(color: Int, textSize: Float): Paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                this.textSize = textSize
                typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
                textAlign = Paint.Align.LEFT
                textScaleX = 0.72f
                setShadowLayer(textSize * 0.06f, textSize * 0.02f, textSize * 0.03f, Color.argb(170, 0, 0, 0))
            }
        val timeSize = sizePx * 0.31f
        val hourPaint = condensed(Color.WHITE, timeSize)
        val minutePaint = condensed(Color.parseColor("#9FB3C0"), timeSize)
        val hourW = hourPaint.measureText(hour)
        val gap = sizePx * 0.03f
        canvas.drawText(hour, x, sizePx * 0.34f, hourPaint)
        canvas.drawText(minute, x + hourW + gap, sizePx * 0.34f, minutePaint)
        val dayPaint = condensed(Color.WHITE, sizePx * 0.17f)
        canvas.drawText(dayName, x, sizePx * 0.52f, dayPaint)
        val datePaint = condensed(Color.WHITE, sizePx * 0.17f)
        canvas.drawText(monthDay, x, sizePx * 0.70f, datePaint)
        return bitmap
    }

    /** AOD 10. Playful Hand-Drawn — 4x2. Big cream digits "10:08" tilted
     *  -6 degrees, "DECEMBER" top right, the date "5" inside a light
     *  circle with a little hand-drawn swoosh, "TODAY IS SATURDAY" in a
     *  tilted light pill bottom left. Sketchy feel via the tilt, the
     *  double-stroke digits and the wobbly pill (same hand-drawn language
     *  as the app's 3D Sketch style). */
    /** AOD 10. Playful Hand-Drawn — 4x2. v1.8: the digits and words are
     *  no longer drawText — they are the Gochi Hand glyph PNGs from
     *  assets/glyphs (playful-cream digits, playful-grey words,
     *  playful-ink for the circled date and the pill text), composited
     *  exactly like digit-assets/previews/1_playful_clock.png, recomposed
     *  for the wide 4x2 face (bigger digits, same elements and stagger).
     *  The face stays fully transparent; the black in the preview is the
     *  wallpaper behind it.
     *
     *  The live face is 4x2 wide, so the layout is recomposed for the
     *  wide canvas (bigger digits than the square design preview) — the
     *  same elements, the same playful stagger, filling the wide face. */
    fun drawAodPlayfulHanddrawn(context: Context, widthPx: Int, heightPx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hourStr = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minuteStr = "%02d".format(now.get(Calendar.MINUTE))
        val month = java.text.SimpleDateFormat(
            "MMMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val cream = Color.parseColor("#FEF8EC")
        val pillGrey = Color.parseColor("#CFD8DD")
        val ink = Color.parseColor("#232323")
        val w = widthPx.toFloat()
        val h = heightPx.toFloat()
        // Big cream digits: "10" upper left, "09" a touch lower right.
        val digitH = h * 0.58f
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, hourStr, digitH, w * 0.03f, h * 0.10f, w * 0.006f, cream)
        val dotR = h * 0.028f
        val dotCx = w * 0.475f
        canvas.drawCircle(dotCx, h * 0.30f, dotR, paint(cream, 0f, Paint.Style.FILL))
        canvas.drawCircle(dotCx, h * 0.46f, dotR, paint(cream, 0f, Paint.Style.FILL))
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, minuteStr, digitH, w * 0.51f, h * 0.20f, w * 0.006f, cream)
        // "DECEMBER" top right.
        val monthH = h * 0.10f
        val monthW = GlyphSheet.wordWidth(context, GlyphSheet.PLAYFUL_GREY, month, monthH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.PLAYFUL_GREY, month, monthH, w * 0.97f - monthW, h * 0.07f, pillGrey)
        // Date circle top right with the day number in ink.
        val circleCx = w * 0.885f
        val circleCy = h * 0.38f
        val circleR = h * 0.115f
        canvas.drawCircle(circleCx, circleCy, circleR, paint(pillGrey, 0f, Paint.Style.FILL))
        val dayH = h * 0.17f
        val dayW = GlyphSheet.digitsWidth(context, GlyphSheet.PLAYFUL_INK, dayNum, dayH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_INK, dayNum, dayH, circleCx - dayW / 2f, circleCy - dayH / 2f, 0f, ink)
        // "TODAY IS" small above the pill, pill bottom left.
        val todayH = h * 0.075f
        var tx = w * 0.03f
        tx = GlyphSheet.drawWord(canvas, context, GlyphSheet.PLAYFUL_GREY, "TODAY", todayH, tx, h * 0.60f, pillGrey)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.PLAYFUL_GREY, "IS", todayH, tx + w * 0.017f, h * 0.60f, pillGrey)
        val pill = RectF(w * 0.01f, h * 0.70f, w * 0.46f, h * 0.93f)
        canvas.drawRoundRect(pill, h * 0.08f, h * 0.08f, paint(pillGrey, 0f, Paint.Style.FILL))
        val pillH = h * 0.11f
        val pillW = GlyphSheet.wordWidth(context, GlyphSheet.PLAYFUL_INK, dayName, pillH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.PLAYFUL_INK, dayName, pillH, (pill.width() - pillW) / 2f, pill.top + (pill.height() - pillH) / 2f, ink)
        return bitmap
    }

    /** AOD 11. Serif Stacked — 2x2. Small "Sat, 5 Dec" top left, large
     *  elegant serif digits stacked and centre-aligned — "10" light
     *  blue-grey, "08" light beige/pink. System serif, no custom font. */
    fun drawAodSerifStacked(sizePx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hour = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minute = "%02d".format(now.get(Calendar.MINUTE))
        val date = java.text.SimpleDateFormat(
            "EEE, d MMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val datePaint = aodTextPaint(Color.WHITE, sizePx * 0.06f).apply {
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(date, sizePx * 0.08f, sizePx * 0.11f, datePaint)
        val cx = sizePx / 2f
        val serifSize = sizePx * 0.38f
        val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C9D6E0")
            textSize = serifSize
            typeface = Typeface.SERIF
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        val minutePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E8D8D0")
            textSize = serifSize
            typeface = Typeface.SERIF
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(hour, cx, sizePx * 0.54f, hourPaint)
        canvas.drawText(minute, cx, sizePx * 0.92f, minutePaint)
        return bitmap
    }

    /** AOD 12. Chunky Numerals Analog — 2x2. Big chunky rounded digits
     *  "12, 3, 6, 9" in light grey with a soft darker-grey offset shadow,
     *  thick white hour/minute hands, thin cream second hand, "Sat, 5 Dec"
     *  top left. */
    /** AOD 12. Chunky Numerals Analog — 2x2. v1.8: the numerals and the
     *  "Sat, 5 Dec" label are the Baloo 2 ExtraBold glyph PNGs from
     *  assets/glyphs (chunky-grey), composited exactly like
     *  digit-assets/previews/2_chunky_analog.png. Hands stay drawn
     *  lines: thick grey hour, thick cream minute, thin grey second. */
    fun drawAodChunkyNumerals(context: Context, sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val dayShort = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val monthShort = java.text.SimpleDateFormat(
            "MMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val grey = Color.parseColor("#CFD8DD")
        val cream = Color.parseColor("#FEF8EC")
        val s = sizePx.toFloat()
        // "Sat, 5 Dec" top left, from glyphs.
        val labelH = s * 0.054f
        var lx = s * 0.056f
        lx = GlyphSheet.drawWord(canvas, context, GlyphSheet.CHUNKY_GREY, dayShort, labelH, lx, s * 0.056f, grey)
        val commaCx = lx + s * 0.008f
        canvas.drawCircle(commaCx, s * 0.094f, s * 0.006f, paint(grey, 0f, Paint.Style.FILL))
        lx = commaCx + s * 0.006f + s * 0.017f
        lx = GlyphSheet.drawDigits(canvas, context, GlyphSheet.CHUNKY_GREY, dayNum, s * 0.057f, lx, s * 0.054f, 0f, grey)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.CHUNKY_GREY, monthShort, labelH, lx + s * 0.017f, s * 0.056f, grey)
        val cx = s / 2f
        val cy = s * 0.556f
        // Chunky rounded numerals, no offset shadow — the glyphs are the art.
        val numH = s * 0.25f
        val w12 = GlyphSheet.digitsWidth(context, GlyphSheet.CHUNKY_GREY, "12", numH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.CHUNKY_GREY, "12", numH, cx - w12 / 2f, s * 0.25f, 0f, grey)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.CHUNKY_GREY, "3", numH, s * 0.769f, s * 0.431f, 0f, grey)
        val w6 = GlyphSheet.digitsWidth(context, GlyphSheet.CHUNKY_GREY, "6", numH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.CHUNKY_GREY, "6", numH, cx - w6 / 2f, s * 0.722f, 0f, grey)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.CHUNKY_GREY, "9", numH, s * 0.083f, s * 0.431f, 0f, grey)
        // Hands: thick grey hour, thick cream minute, thin grey second.
        val hour = now.get(Calendar.HOUR) % 12
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)
        val thin = s * 0.012f
        fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
            val a = Math.toRadians(angleDeg)
            canvas.drawLine(
                cx, cy,
                (cx + length * sin(a)).toFloat(), (cy - length * cos(a)).toFloat(),
                aodPaint(color, width, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        hand((hour + minute / 60.0) * 30.0, s * 0.199f, thin * 2.6f, grey)
        hand((minute + second / 60.0) * 6.0, s * 0.278f, thin * 1.25f, cream)
        hand(second * 6.0, s * 0.306f, thin * 0.5f, grey)
        canvas.drawCircle(cx, cy, thin * 1.4f, aodPaint(Color.parseColor("#9AA3B2"), 0f, Paint.Style.FILL, sizePx.toFloat()))
        return bitmap
    }

    /** AOD 16. Iconic Green (Sage Stacked) — 2x2. v1.8: heavy Montserrat
     *  Black sage-green digits stacked — "10" over "05" — from the
     *  glyph sheets, like digit-assets/previews/3_sage_stacked.png.
     *  Digits only: the dark green in the preview is the wallpaper
     *  behind the widget, never a widget background. */
    fun drawSageStackedClock(context: Context, sizePx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hourStr = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minuteStr = "%02d".format(now.get(Calendar.MINUTE))
        val sage = Color.parseColor("#7FA08D")
        val s = sizePx.toFloat()
        val digitH = s * 0.435f
        val gap = s * 0.004f
        val wHour = GlyphSheet.digitsWidth(context, GlyphSheet.SAGE, hourStr, digitH, gap)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, hourStr, digitH, (s - wHour) / 2f, s * 0.102f, gap, sage)
        val wMin = GlyphSheet.digitsWidth(context, GlyphSheet.SAGE, minuteStr, digitH, gap)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, minuteStr, digitH, (s - wMin) / 2f, s * 0.463f, gap, sage)
        return bitmap
    }

    /** AOD 17. Playful Date — 2x2. v1.8: Gochi Hand glyphs — "DECEMBER"
     *  in grey, the big cream date "05", weekday in an ink-on-grey
     *  pill — like digit-assets/previews/4_playful_date.png. */
    fun drawPlayfulDate(context: Context, sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val month = java.text.SimpleDateFormat(
            "MMMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = "%02d".format(now.get(Calendar.DAY_OF_MONTH))
        val pillGrey = Color.parseColor("#CFD8DD")
        val cream = Color.parseColor("#FEF8EC")
        val ink = Color.parseColor("#232323")
        val s = sizePx.toFloat()
        val wordH = s * 0.076f
        val monthW = GlyphSheet.wordWidth(context, GlyphSheet.PLAYFUL_GREY, month, wordH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.PLAYFUL_GREY, month, wordH, (s - monthW) / 2f, s * 0.157f, pillGrey)
        val digitH = s * 0.435f
        val gap = s * 0.006f
        val dayW = GlyphSheet.digitsWidth(context, GlyphSheet.PLAYFUL_CREAM, dayNum, digitH, gap)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, dayNum, digitH, (s - dayW) / 2f, s * 0.269f, gap, cream)
        val pill = RectF(s * 0.222f, s * 0.75f, s * 0.778f, s * 0.861f)
        canvas.drawRoundRect(pill, s * 0.056f, s * 0.056f, paint(pillGrey, 0f, Paint.Style.FILL))
        val pillW = GlyphSheet.wordWidth(context, GlyphSheet.PLAYFUL_INK, dayName, wordH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.PLAYFUL_INK, dayName, wordH, (s - pillW) / 2f, pill.top + (pill.height() - wordH) / 2f, ink)
        return bitmap
    }

    /** AOD 18. Chunky Date — 2x2. v1.8: Baloo 2 ExtraBold glyphs —
     *  "SATURDAY", the big date "05", "DECEMBER" — all chunky-grey,
     *  like digit-assets/previews/5_chunky_date.png. */
    fun drawChunkyDate(context: Context, sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val month = java.text.SimpleDateFormat(
            "MMMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = "%02d".format(now.get(Calendar.DAY_OF_MONTH))
        val grey = Color.parseColor("#CFD8DD")
        val s = sizePx.toFloat()
        val wordH = s * 0.072f
        val nameW = GlyphSheet.wordWidth(context, GlyphSheet.CHUNKY_GREY, dayName, wordH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.CHUNKY_GREY, dayName, wordH, (s - nameW) / 2f, s * 0.167f, grey)
        val digitH = s * 0.444f
        val gap = s * 0.006f
        val dayW = GlyphSheet.digitsWidth(context, GlyphSheet.CHUNKY_GREY, dayNum, digitH, gap)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.CHUNKY_GREY, dayNum, digitH, (s - dayW) / 2f, s * 0.259f, gap, grey)
        val monthW = GlyphSheet.wordWidth(context, GlyphSheet.CHUNKY_GREY, month, wordH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.CHUNKY_GREY, month, wordH, (s - monthW) / 2f, s * 0.741f, grey)
        return bitmap
    }

    /** "Sat, 5 Dec" top-left label from glyphs, shared by the glyph
     *  analog faces. Words come from [wordSheet], the day number from
     *  [digitSheet] (playful uses grey words + a cream day number);
     *  the comma dot uses [color], the day number [digitColor]. Same
     *  fractions as WidgetUtils.drawAodChunkyNumerals. */
    private fun drawDateLabelTopLeft(
        canvas: Canvas,
        context: Context,
        wordSheet: String,
        digitSheet: String,
        dayShort: String,
        dayNum: String,
        monthShort: String,
        s: Float,
        color: Int,
        digitColor: Int,
    ) {
        val labelH = s * 0.054f
        var lx = s * 0.056f
        lx = GlyphSheet.drawWord(canvas, context, wordSheet, dayShort, labelH, lx, s * 0.056f, color)
        val commaCx = lx + s * 0.008f
        canvas.drawCircle(commaCx, s * 0.094f, s * 0.006f, paint(color, 0f, Paint.Style.FILL))
        lx = commaCx + s * 0.006f + s * 0.017f
        lx = GlyphSheet.drawDigits(canvas, context, digitSheet, dayNum, s * 0.057f, lx, s * 0.054f, 0f, digitColor)
        GlyphSheet.drawWord(canvas, context, wordSheet, monthShort, labelH, lx + s * 0.017f, s * 0.056f, color)
    }

    /** Centred "SAT - 5 DEC" date line from glyphs, for the glyph
     *  digital faces. Same fractions as digit-assets/previews
     *  7_chunky_digital.png and 10_outline_digital.png. */
    private fun drawDateLineCentered(
        canvas: Canvas,
        context: Context,
        sheet: String,
        dayShort: String,
        dayNum: String,
        monthShort: String,
        s: Float,
        color: Int,
    ) {
        val wordH = s * 0.0574f
        val digitH = s * 0.0611f
        val gap = s * 0.0130f
        val dotR = s * 0.0056f
        val totalW = GlyphSheet.wordWidth(context, sheet, dayShort, wordH) + gap +
            dotR * 2f + gap +
            GlyphSheet.digitsWidth(context, sheet, dayNum, digitH) + gap +
            GlyphSheet.wordWidth(context, sheet, monthShort, wordH)
        var x = (s - totalW) / 2f
        x = GlyphSheet.drawWord(canvas, context, sheet, dayShort, wordH, x, s * 0.7685f, color)
        x += gap
        canvas.drawCircle(x + dotR, s * 0.8037f, dotR, paint(color, 0f, Paint.Style.FILL))
        x += dotR * 2f + gap
        x = GlyphSheet.drawDigits(canvas, context, sheet, dayNum, digitH, x, s * 0.7667f, 0f, color)
        x += gap
        GlyphSheet.drawWord(canvas, context, sheet, monthShort, wordH, x, s * 0.7685f, color)
    }

    /** Centred "HH:MM" row from glyphs, with the colon drawn as two
     *  solid dots in [colonColor]. GlyphSheet.drawDigits skips
     *  non-digits, so the colon slot is measured and drawn here. Same
     *  slot math as the design previews (render_previews.py). */
    private fun drawDigitalTime(
        canvas: Canvas,
        context: Context,
        sheet: String,
        hourStr: String,
        minuteStr: String,
        digitH: Float,
        topY: Float,
        s: Float,
        gap: Float,
        color: Int,
        colonColor: Int,
    ) {
        val dotR = digitH / 16f
        val colonW = digitH / 8f + digitH / 10f
        val totalW = GlyphSheet.digitsWidth(context, sheet, hourStr, digitH, gap) + gap +
            colonW + gap +
            GlyphSheet.digitsWidth(context, sheet, minuteStr, digitH, gap)
        var x = (s - totalW) / 2f
        x = GlyphSheet.drawDigits(canvas, context, sheet, hourStr, digitH, x, topY, gap, color)
        x += gap
        canvas.drawCircle(x + dotR, topY + digitH * 0.25f, dotR, paint(colonColor, 0f, Paint.Style.FILL))
        canvas.drawCircle(x + dotR, topY + digitH * 0.75f, dotR, paint(colonColor, 0f, Paint.Style.FILL))
        x += colonW + gap
        GlyphSheet.drawDigits(canvas, context, sheet, minuteStr, digitH, x, topY, gap, color)
    }

    /** Live-time analog hands for the glyph analog faces. Angles are
     *  degrees clockwise from 12. Same pattern as
     *  drawAodChunkyNumerals. */
    private fun drawAnalogHands(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        now: Calendar,
        s: Float,
        sizePx: Int,
        hourColor: Int,
        minuteColor: Int,
        secondColor: Int,
        dotColor: Int,
    ) {
        val hour = now.get(Calendar.HOUR) % 12
        val minute = now.get(Calendar.MINUTE)
        val second = now.get(Calendar.SECOND)
        val thin = s * 0.012f
        fun hand(angleDeg: Double, length: Float, width: Float, color: Int) {
            val a = Math.toRadians(angleDeg)
            canvas.drawLine(
                cx, cy,
                (cx + length * sin(a)).toFloat(), (cy - length * cos(a)).toFloat(),
                aodPaint(color, width, Paint.Style.STROKE, sizePx.toFloat()),
            )
        }
        hand((hour + minute / 60.0) * 30.0, s * 0.199f, thin * 2.6f, hourColor)
        hand((minute + second / 60.0) * 6.0, s * 0.278f, thin * 1.25f, minuteColor)
        hand(second * 6.0, s * 0.306f, thin * 0.5f, secondColor)
        canvas.drawCircle(cx, cy, thin * 1.4f, aodPaint(dotColor, 0f, Paint.Style.FILL, sizePx.toFloat()))
    }

    /** AOD 19. Playful Analog — 2x2. v1.8b: Gochi Hand glyphs —
     *  playful-cream 12/3/6/9, playful-grey "SAT, 5 DEC" label with a
     *  cream day number, thick grey hour hand, cream minute hand, thin
     *  grey second hand. Live time. Like
     *  digit-assets/previews/6_playful_analog.png. */
    fun drawPlayfulAnalog(context: Context, sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val dayShort = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val monthShort = java.text.SimpleDateFormat(
            "MMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val grey = Color.parseColor("#CFD8DD")
        val cream = Color.parseColor("#FEF8EC")
        val s = sizePx.toFloat()
        drawDateLabelTopLeft(canvas, context, GlyphSheet.PLAYFUL_GREY, GlyphSheet.PLAYFUL_CREAM, dayShort, dayNum, monthShort, s, grey, cream)
        val cx = s / 2f
        val cy = s * 0.556f
        val numH = s * 0.2315f
        val w12 = GlyphSheet.digitsWidth(context, GlyphSheet.PLAYFUL_CREAM, "12", numH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, "12", numH, cx - w12 / 2f, s * 0.2685f, 0f, cream)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, "3", numH, s * 0.7593f, s * 0.4444f, 0f, cream)
        val w6 = GlyphSheet.digitsWidth(context, GlyphSheet.PLAYFUL_CREAM, "6", numH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, "6", numH, cx - w6 / 2f, s * 0.7222f, 0f, cream)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.PLAYFUL_CREAM, "9", numH, s * 0.0926f, s * 0.4444f, 0f, cream)
        drawAnalogHands(canvas, cx, cy, now, s, sizePx, grey, cream, grey, Color.parseColor("#9AA3B2"))
        return bitmap
    }

    /** AOD 20. Chunky Digital — 2x2. v1.8b: Baloo 2 ExtraBold glyphs
     *  — huge chunky-grey "10:08" with solid-dot colon, centred
     *  "SAT - 5 DEC" line below. Live time. Like
     *  digit-assets/previews/7_chunky_digital.png. */
    fun drawChunkyDigital(context: Context, sizePx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hourStr = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minuteStr = "%02d".format(now.get(Calendar.MINUTE))
        val dayShort = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val monthShort = java.text.SimpleDateFormat(
            "MMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val grey = Color.parseColor("#CFD8DD")
        val s = sizePx.toFloat()
        val digitH = s * 0.3519f
        drawDigitalTime(canvas, context, GlyphSheet.CHUNKY_GREY, hourStr, minuteStr, digitH, s * 0.3519f, s, s * 0.0037f, grey, grey)
        drawDateLineCentered(canvas, context, GlyphSheet.CHUNKY_GREY, dayShort, dayNum, monthShort, s, grey)
        return bitmap
    }

    /** v2.0 clock customization (#8): per-widget face colour + shadow.
     *  Applied at draw time to the finished face bitmap — no new glyph
     *  sheets needed. Tint recolours the whole face one colour (SRC_IN
     *  keeps the alpha, so the shape stays, the colour changes); shadow
     *  draws the face's own silhouette offset down-right in translucent
     *  black underneath it. Default (tint 0, shadow off) returns the
     *  bitmap untouched — zero cost, zero visual change unless the user
     *  picks a colour or turns the shadow on. */
    fun styleClockBitmap(context: Context, widgetId: String, src: Bitmap): Bitmap {
        val tint = WidgetHubPrefs.widgetTint(context, widgetId)
        val shadow = WidgetHubPrefs.widgetShadow(context, widgetId)
        val outline = WidgetHubPrefs.widgetOutline(context, widgetId)
        if (tint == 0 && !shadow && !outline) return src
        val pad = if (shadow || outline) (src.width * 0.06f).toInt().coerceAtLeast(4) else 0
        val out = Bitmap.createBitmap(
            src.width + pad * 2, src.height + pad * 2, Bitmap.Config.ARGB_8888,
        )
        val canvas = Canvas(out)
        if (shadow) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN)
                alpha = 90
            }
            canvas.drawBitmap(
                src, pad + pad * 0.7f, pad + pad * 0.9f, shadowPaint,
            )
        }
        if (outline) {
            val outlineColor = if (tint == Color.WHITE) Color.BLACK else Color.WHITE
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(outlineColor, PorterDuff.Mode.SRC_IN)
            }
            val r = (src.width * 0.012f).coerceIn(2f, 6f)
            val offsets = listOf(
                -r to 0f, r to 0f, 0f to -r, 0f to r,
                -r * 0.7f to -r * 0.7f, r * 0.7f to -r * 0.7f,
                -r * 0.7f to r * 0.7f, r * 0.7f to r * 0.7f,
            )
            offsets.forEach { (ox, oy) ->
                canvas.drawBitmap(src, pad + ox, pad + oy, outlinePaint)
            }
        }
        if (tint != 0) {
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
            }
            canvas.drawBitmap(src, pad.toFloat(), pad.toFloat(), tintPaint)
        } else {
            canvas.drawBitmap(
                src, pad.toFloat(), pad.toFloat(),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
            )
        }
        return out
    }

    /** Battery level (0-100) + charging, for the battery faces. Never
     *  throws — a failure reads as 50% not charging. */
    fun batteryState(context: Context): Pair<Int, Boolean> {
        return try {
            val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val batteryIntent = context.registerReceiver(
                null, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            )
            val charging = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ==
                BatteryManager.BATTERY_STATUS_CHARGING
            (if (level in 0..100) level else 50) to charging
        } catch (_: Exception) {
            50 to false
        }
    }

    /**
     * v2.1: draw one clock face's bitmap with the SAME calls its widget
     * uses (same functions, same sizes, same style / 12-24h choice) —
     * the one live-draw entry point for every bitmap clock face (the 47
     * tintable CLOCK + AOD faces). The AOD Mode screen and the detail
     * screen's live preview both use it, so the preview, the AOD
     * screen and the home-screen widget can never drift apart. Returns
     * the UNSTYLED bitmap — callers apply styleClockBitmap for the
     * user's face colour + shadow. Null for faces with no bitmap
     * (aod_music, date_day, everything non-clock): callers fall back
     * to the static preview PNG. Never throws — a failing draw returns
     * null instead of crashing the caller.
     */
    fun drawClockFaceBitmap(context: Context, widgetId: String): Bitmap? {
        return try {
            val is24 = WidgetHubPrefs.is24Hour(context, widgetId)
            val style = WidgetHubPrefs.widgetStyle(context, widgetId)
            val accent = WidgetHubPrefs.accent(context)
            val (percent, charging) = batteryState(context)
            when (widgetId) {
                // CLOCK faces — same calls as each widget's refresh().
                "line_clock" -> drawLineClock(context, 512, accent, style)
                "analog_date" -> drawLineClock(context, 512, accent, style)
                "pixel_signature" ->
                    drawPixelSignature(context, 512, accent, null, style, is24)
                "pixel_sig_blue" ->
                    drawPixelSignature(context, 512, 0xFF8AB8F5.toInt(), 0xFFFFFFFF.toInt(), style, is24)
                "pixel_sig_pink" ->
                    drawPixelSignature(context, 512, 0xFFF2A9B8.toInt(), null, style, is24)
                "pixel_sig_white" ->
                    drawPixelSignature(context, 512, 0xFFFFFFFF.toInt(), null, style, is24)
                "pixel_sig_mint" ->
                    drawPixelSignature(context, 512, 0xFF7FE0AE.toInt(), null, style, is24)
                "pixel_outline" ->
                    drawPixelOutlineDigital(context, 512, accent, style, is24)
                "retro_pixel" ->
                    drawRetroPixelClock(512, 0xFFFFB000.toInt(), style, is24)
                "analog_white" -> drawAnalogWhite(context, 512, accent, style)
                "analog_dark" -> drawAnalogDark(context, 512, style)
                "analog_scalloped_dark" -> drawAnalogScallopedDark(context, 512, style)
                "analog_scalloped_mint" -> drawAnalogScallopedMint(context, 512, style)
                "analog_roman_3d" -> drawAnalogRoman3D(context, 512, style)
                "analog_sunset_3d" -> drawAnalogSunset3D(context, 512, style)
                "digital_3d_block" -> drawDigital3DBlock(512, style, is24)
                "digital_neon_3d" -> drawNeon3DDigital(512, style, is24)
                "digital_glass_3d" -> drawGlass3DDigital(1024, 512, style, is24)
                "digital_metal_3d" -> drawMetal3DDigital(512, style, is24)
                "digital_clay_3d" -> drawClay3DDigital(512, style, is24)
                "digital_minimal_3d" -> drawMinimal3DDigital(512, style, is24)
                "digital_aurora_3d" -> drawAurora3DDigital(512, style, is24)
                "digital_gold_3d" -> drawGold3DDigital(512, style, is24)
                "digital_outline_neon_3d" -> drawOutlineNeon3DDigital(512, style, is24)
                "digital_wood_3d" -> drawWood3DDigital(512, style, is24)
                "digital_condensed_outline" -> drawCondensedOutlineDigital(512, style, is24)
                "digital_dot_accent" -> drawDotAccentDigital(512, style, is24)
                "digital_stencil_bold" -> drawStencilBoldDigital(512, style, is24)
                "digital_striped_retro" -> drawStripedRetroDigital(512, style, is24)
                "digital_dot_matrix" -> drawDotMatrixDigital(1024, 512, style, is24)
                // AOD faces — same calls as AodModeActivity used to make.
                "aod_digital_clock" -> drawAodDigital(1024, 512, is24)
                "aod_analog_clock" -> drawAodAnalog(512)
                "aod_date_clock" -> drawAodDate(1024, 512, is24)
                "aod_battery" -> drawAodBattery(512, percent, charging)
                "aod_notes" -> drawAodNotes(1024, 1024, WidgetHubPrefs.notes(context))
                "aod_moon_ring" -> drawAodMoonRing(512)
                "aod_blob_analog" -> drawAodBlobAnalog(512)
                "aod_bold_condensed_date" -> drawAodBoldCondensedDate(512, is24)
                "aod_playful_handdrawn" -> drawAodPlayfulHanddrawn(context, 1024, 512, is24)
                "aod_serif_stacked" -> drawAodSerifStacked(512, is24)
                "aod_chunky_numerals" -> drawAodChunkyNumerals(context, 512)
                "aod_sage_stacked" -> drawSageStackedClock(context, 512, is24)
                "aod_playful_date" -> drawPlayfulDate(context, 512)
                "aod_chunky_date" -> drawChunkyDate(context, 512)
                "aod_playful_analog" -> drawPlayfulAnalog(context, 512)
                "aod_chunky_digital" -> drawChunkyDigital(context, 512, is24)
                "aod_sage_analog" -> drawSageAnalog(context, 512)
                "aod_sage_date" -> drawSageDate(context, 512)
                "aod_outline_digital" -> drawOutlineDigital(context, 512, is24)
                "aod_binary_clock" -> drawAodBinaryClock(512)
                "aod_word_clock" -> drawAodWordClock(1024, 512)
                "aod_edge_clock" -> drawAodEdgeClock(1024, 512, percent, charging, is24)
                else -> null
            }
        } catch (e: Throwable) {
            Log.w("WidgetUtils", "drawClockFaceBitmap failed: $widgetId", e)
            null
        }
    }

    /** Screen Time value in the AOD num-clock glyph styles (v2.0): the
     *  same PNG digit sheets as the AOD chunky / playful / sage faces,
     *  so the value looks like those clocks. Digits come from
     *  GlyphSheet; the small "h" / "m" units are drawn as bold text in
     *  the sheet's own colour (the sheets have no h/m glyphs). The
     *  value itself is unchanged: hours and minutes since midnight
     *  from UsageStatsManager. Returns a 1024x512 transparent bitmap. */
    fun drawScreenTimeGlyphs(
        context: Context,
        style: String,
        hours: Long,
        minutes: Long,
    ): Bitmap {
        val sheet = when (style) {
            com.widgethub.app.WidgetHubPrefs.SCREEN_TIME_PLAYFUL -> GlyphSheet.PLAYFUL_INK
            com.widgethub.app.WidgetHubPrefs.SCREEN_TIME_SAGE -> GlyphSheet.SAGE
            else -> GlyphSheet.CHUNKY_GREY
        }
        val unitColor = when (style) {
            com.widgethub.app.WidgetHubPrefs.SCREEN_TIME_PLAYFUL ->
                Color.parseColor("#222222")
            com.widgethub.app.WidgetHubPrefs.SCREEN_TIME_SAGE ->
                Color.parseColor("#7FA08D")
            else -> Color.parseColor("#CFD8DD")
        }
        val w = 1024
        val h = 512
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val digitH = h * 0.42f
        val topY = (h - digitH) / 2f
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = unitColor
            textSize = digitH * 0.52f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val gap = digitH * 0.05f
        val hourStr = if (hours > 0) hours.toString() else ""
        val minStr = if (hours > 0) "%02d".format(minutes) else minutes.toString()
        var totalW = 0f
        if (hourStr.isNotEmpty()) {
            totalW += GlyphSheet.digitsWidth(context, sheet, hourStr, digitH, 0f)
            totalW += unitPaint.measureText("h") + gap
        }
        totalW += GlyphSheet.digitsWidth(context, sheet, minStr, digitH, 0f)
        totalW += unitPaint.measureText("m")
        var x = (w - totalW) / 2f
        val baseline = topY + digitH * 0.74f
        if (hourStr.isNotEmpty()) {
            x = GlyphSheet.drawDigits(
                canvas, context, sheet, hourStr, digitH, x, topY, 0f, unitColor,
            )
            canvas.drawText("h", x, baseline, unitPaint)
            x += unitPaint.measureText("h") + gap
        }
        x = GlyphSheet.drawDigits(
            canvas, context, sheet, minStr, digitH, x, topY, 0f, unitColor,
        )
        canvas.drawText("m", x, baseline, unitPaint)
        return bitmap
    }

    /** AOD 21. Sage Analog — 2x2. v1.8b: Montserrat Black sage glyphs —
     *  sage 12/3/6/9, sage "SAT, 5 DEC" label, sage hour and minute
     *  hands, thin grey second hand. Live time. Like
     *  digit-assets/previews/8_sage_analog.png. */
    fun drawSageAnalog(context: Context, sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val dayShort = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val monthShort = java.text.SimpleDateFormat(
            "MMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val grey = Color.parseColor("#CFD8DD")
        val sage = Color.parseColor("#7FA08D")
        val s = sizePx.toFloat()
        drawDateLabelTopLeft(canvas, context, GlyphSheet.SAGE, GlyphSheet.SAGE, dayShort, dayNum, monthShort, s, sage, sage)
        val cx = s / 2f
        val cy = s * 0.556f
        val numH = s * 0.2315f
        val w12 = GlyphSheet.digitsWidth(context, GlyphSheet.SAGE, "12", numH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, "12", numH, cx - w12 / 2f, s * 0.2685f, 0f, sage)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, "3", numH, s * 0.7593f, s * 0.4444f, 0f, sage)
        val w6 = GlyphSheet.digitsWidth(context, GlyphSheet.SAGE, "6", numH)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, "6", numH, cx - w6 / 2f, s * 0.7222f, 0f, sage)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, "9", numH, s * 0.0926f, s * 0.4444f, 0f, sage)
        drawAnalogHands(canvas, cx, cy, now, s, sizePx, sage, sage, grey, sage)
        return bitmap
    }

    /** AOD 22. Sage Date — 2x2. v1.8b: Montserrat Black sage glyphs —
     *  "DECEMBER", the big date "05", "SATURDAY" — all sage. Live
     *  date. Like digit-assets/previews/9_sage_date.png. */
    fun drawSageDate(context: Context, sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val month = java.text.SimpleDateFormat(
            "MMMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayName = java.text.SimpleDateFormat(
            "EEEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = "%02d".format(now.get(Calendar.DAY_OF_MONTH))
        val sage = Color.parseColor("#7FA08D")
        val s = sizePx.toFloat()
        val wordH = s * 0.0722f
        val monthW = GlyphSheet.wordWidth(context, GlyphSheet.SAGE, month, wordH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.SAGE, month, wordH, (s - monthW) / 2f, s * 0.1667f, sage)
        val digitH = s * 0.4352f
        val gap = s * 0.0056f
        val dayW = GlyphSheet.digitsWidth(context, GlyphSheet.SAGE, dayNum, digitH, gap)
        GlyphSheet.drawDigits(canvas, context, GlyphSheet.SAGE, dayNum, digitH, (s - dayW) / 2f, s * 0.2685f, gap, sage)
        val nameW = GlyphSheet.wordWidth(context, GlyphSheet.SAGE, dayName, wordH)
        GlyphSheet.drawWord(canvas, context, GlyphSheet.SAGE, dayName, wordH, (s - nameW) / 2f, s * 0.7407f, sage)
        return bitmap
    }

    /** AOD 23. Outline Digital — 2x2. v1.8b: Baloo 2 ExtraBold
     *  stroke-only outline glyphs — huge "10:08" with solid-dot colon
     *  in grey, centred solid "SAT - 5 DEC" line below. Live time.
     *  Like digit-assets/previews/10_outline_digital.png. */
    fun drawOutlineDigital(context: Context, sizePx: Int, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val hourStr = hourText(now.get(Calendar.HOUR_OF_DAY), is24)
        val minuteStr = "%02d".format(now.get(Calendar.MINUTE))
        val dayShort = java.text.SimpleDateFormat(
            "EEE", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val monthShort = java.text.SimpleDateFormat(
            "MMM", java.util.Locale.ENGLISH,
        ).format(now.time).uppercase(java.util.Locale.ENGLISH)
        val dayNum = now.get(Calendar.DAY_OF_MONTH).toString()
        val grey = Color.parseColor("#CFD8DD")
        val s = sizePx.toFloat()
        val digitH = s * 0.3519f
        drawDigitalTime(canvas, context, GlyphSheet.CHUNKY_OUTLINE, hourStr, minuteStr, digitH, s * 0.3519f, s, s * 0.0037f, grey, grey)
        drawDateLineCentered(canvas, context, GlyphSheet.CHUNKY_GREY, dayShort, dayNum, monthShort, s, grey)
        return bitmap
    }

    /** AOD 13. Binary Clock — 2x2. HH:MM as dots: 4 columns (hour tens,
     *  hour ones, minute tens, minute ones) x 4 rows (8/4/2/1). Lit dots
     *  are solid white, unlit dots are dim grey outlines. Small HRS/MIN
     *  labels underneath. Transparent, like every AOD face (v1.5). */
    fun drawAodBinaryClock(sizePx: Int): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val digits = intArrayOf(
            now.get(Calendar.HOUR_OF_DAY) / 10,
            now.get(Calendar.HOUR_OF_DAY) % 10,
            now.get(Calendar.MINUTE) / 10,
            now.get(Calendar.MINUTE) % 10,
        )
        val dotR = sizePx * 0.052f
        val colXs = floatArrayOf(0.20f, 0.40f, 0.60f, 0.80f)
        val rowYs = floatArrayOf(0.20f, 0.38f, 0.56f, 0.74f)
        val bits = intArrayOf(8, 4, 2, 1)
        for (col in 0 until 4) {
            for (row in 0 until 4) {
                val lit = (digits[col] and bits[row]) != 0
                val x = sizePx * colXs[col]
                val y = sizePx * rowYs[row]
                if (lit) {
                    canvas.drawCircle(x, y, dotR, aodPaint(Color.WHITE, 0f, Paint.Style.FILL, sizePx.toFloat()))
                } else {
                    canvas.drawCircle(
                        x, y, dotR,
                        aodPaint(Color.parseColor("#444444"), sizePx * 0.006f, Paint.Style.STROKE, sizePx.toFloat()),
                    )
                }
            }
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = aodGrey()
            textSize = sizePx * 0.05f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText("HRS", sizePx * 0.30f, sizePx * 0.92f, labelPaint)
        canvas.drawText("MIN", sizePx * 0.70f, sizePx * 0.92f, labelPaint)
        return bitmap
    }

    // Word-clock grid: rows of words; the phrase for the current time is
    // drawn white, every other word dim grey. Minutes are rounded to the
    // nearest 5 ("IT IS TEN PAST TEN", "IT IS HALF PAST TEN",
    // "IT IS QUARTER TO ELEVEN", "IT IS TEN O'CLOCK").
    private val WORD_CLOCK_GRID = listOf(
        listOf("IT", "IS"),
        listOf("FIVE", "TEN"),
        listOf("QUARTER", "TWENTY"),
        listOf("HALF", "PAST", "TO"),
        listOf("ONE", "TWO", "THREE", "FOUR"),
        listOf("FIVE", "SIX", "SEVEN", "EIGHT"),
        listOf("NINE", "TEN", "ELEVEN", "TWELVE"),
        listOf("O'CLOCK"),
    )

    /** Active (row, col) cells of the word-clock grid for the given time. */
    private fun wordClockActive(hour24: Int, minute: Int): Set<Pair<Int, Int>> {
        val active = mutableSetOf(0 to 0, 0 to 1) // IT IS
        val roundedRaw = (minute + 2) / 5 * 5 // 0..60 (60 = next hour)
        val rounded = roundedRaw % 60
        var hour12 = hour24 % 12
        if (hour12 == 0) hour12 = 12
        // "TO" times and a round-up to the next hour (e.g. 10:58 -> 11:00)
        // both use the next hour.
        if (roundedRaw >= 60 || (rounded != 0 && rounded > 30)) {
            hour12 = hour12 % 12 + 1
        }
        val hourCell = when (hour12) {
            1 -> 4 to 0
            2 -> 4 to 1
            3 -> 4 to 2
            4 -> 4 to 3
            5 -> 5 to 0
            6 -> 5 to 1
            7 -> 5 to 2
            8 -> 5 to 3
            9 -> 6 to 0
            10 -> 6 to 1
            11 -> 6 to 2
            else -> 6 to 3 // 12
        }
        when (rounded) {
            0 -> active.addAll(listOf(hourCell, 7 to 0)) // O'CLOCK
            5 -> active.addAll(listOf(1 to 0, 3 to 1, hourCell)) // FIVE PAST
            10 -> active.addAll(listOf(1 to 1, 3 to 1, hourCell)) // TEN PAST
            15 -> active.addAll(listOf(2 to 0, 3 to 1, hourCell)) // QUARTER PAST
            20 -> active.addAll(listOf(2 to 1, 3 to 1, hourCell)) // TWENTY PAST
            25 -> active.addAll(listOf(2 to 1, 1 to 0, 3 to 1, hourCell)) // TWENTY FIVE PAST
            30 -> active.addAll(listOf(3 to 0, 3 to 1, hourCell)) // HALF PAST
            35 -> active.addAll(listOf(2 to 1, 1 to 0, 3 to 2, hourCell)) // TWENTY FIVE TO
            40 -> active.addAll(listOf(2 to 1, 3 to 2, hourCell)) // TWENTY TO
            45 -> active.addAll(listOf(2 to 0, 3 to 2, hourCell)) // QUARTER TO
            50 -> active.addAll(listOf(1 to 1, 3 to 2, hourCell)) // TEN TO
            55 -> active.addAll(listOf(1 to 0, 3 to 2, hourCell)) // FIVE TO
        }
        return active
    }

    /** AOD 14. Word Clock — 4x2. "IT IS TEN PAST TEN" in a word grid on
     *  a transparent face: the words of the current time are bright white,
     *  the rest dim grey. Soft dark shadow under every word (v1.5). */
    fun drawAodWordClock(widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val active = wordClockActive(
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
        )
        val textSize = heightPx * 0.085f
        val rowH = heightPx / WORD_CLOCK_GRID.size.toFloat()
        val padX = widthPx * 0.06f
        // Fixed 4-column grid (each word left-aligned in its column), so
        // short rows like "IT IS" do not stretch to opposite edges.
        val colW = (widthPx - padX * 2f) / 4f
        for ((row, words) in WORD_CLOCK_GRID.withIndex()) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.textSize = textSize
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
                setShadowLayer(textSize * 0.06f, textSize * 0.02f, textSize * 0.03f, Color.argb(170, 0, 0, 0))
            }
            val baseline = row * rowH + rowH * 0.72f
            for ((col, word) in words.withIndex()) {
                paint.color = if (active.contains(row to col)) Color.WHITE
                    else Color.parseColor("#2E2E2E")
                canvas.drawText(word, padX + col * colW, baseline, paint)
            }
        }
        return bitmap
    }

    /** AOD 15. Edge Clock — 4x2. Big thin-line digital time, left-aligned
     *  edge to edge, small date line + battery line underneath.
     *  Transparent (v1.5). Unlike AOD Digital (centred, date only), this
     *  one is left-aligned and adds the battery state. */
    fun drawAodEdgeClock(widthPx: Int, heightPx: Int, percent: Int, charging: Boolean, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = timeText(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), is24)
        val date = java.text.SimpleDateFormat(
            "EEEE, d MMMM", java.util.Locale.getDefault(),
        ).format(now.time)
        val x = widthPx * 0.07f
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = heightPx * 0.52f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(time, x, heightPx * 0.54f, timePaint)
        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = aodGrey()
            textSize = heightPx * 0.10f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
            setShadowLayer(this.textSize * 0.06f, this.textSize * 0.02f, this.textSize * 0.03f, Color.argb(170, 0, 0, 0))
        }
        canvas.drawText(date, x, heightPx * 0.74f, datePaint)
        val batteryText = if (percent >= 0) {
            "$percent% · ${if (charging) "charging" else "battery"}"
        } else {
            "battery —"
        }
        canvas.drawText(batteryText, x, heightPx * 0.90f, datePaint)
        return bitmap
    }

    // ------------------------------------------------- sunrise / moon pro (v1.4)
    // Transparent widgets (dark ink on the wallpaper, like the other
    // non-AOD widgets) — NOT black. Sunrise/sunset are computed on-device
    // by SunriseCalculator (NOAA solar-position math, no network, no
    // location permission — stored weather lat/lon, default New Delhi).

    /** Sunrise/Sunset — 4x2, transparent. A sun arc over a horizon line,
     *  the sun dot placed along the arc by the current time, sunrise time
     *  left, sunset time right, daylight length underneath. */
    fun drawSunriseSunset(
        widthPx: Int,
        heightPx: Int,
        sunriseMs: Long,
        sunsetMs: Long,
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val nowMs = System.currentTimeMillis()
        val fmt = java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault())
        val cx = widthPx / 2f
        val horizonY = heightPx * 0.62f
        val arcR = widthPx * 0.28f
        val thin = heightPx * 0.014f
        if (sunriseMs <= 0L || sunsetMs <= 0L || sunsetMs <= sunriseMs) {
            val msgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = inkColor()
                textSize = heightPx * 0.09f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Sun does not rise / set today", cx, heightPx * 0.5f, msgPaint,
            )
            return bitmap
        }
        // Arc: semicircle over the horizon.
        val arcRect = RectF(cx - arcR, horizonY - arcR, cx + arcR, horizonY + arcR)
        canvas.drawArc(
            arcRect, 180f, 180f, false,
            paint(inkColor(), thin, Paint.Style.STROKE),
        )
        // Horizon line.
        canvas.drawLine(
            widthPx * 0.08f, horizonY, widthPx * 0.92f, horizonY,
            paint(Color.parseColor("#888888"), thin * 0.8f, Paint.Style.STROKE),
        )
        // Sun dot along the arc by the time of day (dim grey when the sun
        // is below the horizon — before sunrise or after sunset).
        val fraction = ((nowMs - sunriseMs).toDouble() /
            (sunsetMs - sunriseMs).toDouble()).coerceIn(0.0, 1.0)
        val sunUp = nowMs in sunriseMs..sunsetMs
        val angle = Math.toRadians(180.0 + 180.0 * fraction)
        val sunX = (cx + arcR * cos(angle)).toFloat()
        val sunY = (horizonY + arcR * sin(angle)).toFloat()
        canvas.drawCircle(
            sunX, sunY, heightPx * 0.055f,
            paint(
                if (sunUp) WidgetHubPrefs.DEFAULT_ACCENT else Color.parseColor("#AAAAAA"),
                0f, Paint.Style.FILL,
            ),
        )
        // Times + labels.
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary()
            textSize = heightPx * 0.062f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor()
            textSize = heightPx * 0.115f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SUNRISE", widthPx * 0.16f, heightPx * 0.78f, labelPaint)
        canvas.drawText(fmt.format(java.util.Date(sunriseMs)), widthPx * 0.16f, heightPx * 0.92f, timePaint)
        canvas.drawText("SUNSET", widthPx * 0.84f, heightPx * 0.78f, labelPaint)
        canvas.drawText(fmt.format(java.util.Date(sunsetMs)), widthPx * 0.84f, heightPx * 0.92f, timePaint)
        val daylightMs = sunsetMs - sunriseMs
        val hours = (daylightMs / 3600000).toInt()
        val mins = ((daylightMs % 3600000) / 60000).toInt()
        canvas.drawText(
            "Daylight ${hours}h ${mins}m", cx, heightPx * 0.92f, labelPaint,
        )
        return bitmap
    }

    /** Moon Phase Pro — 4x2, transparent. Bigger and fuller than the
     *  2x2 Moon Phase widget: a large moon disc on the left (same
     *  lunar-cycle math as drawMoon) and phase name + illumination +
     *  moon age in days on the right. */
    fun drawMoonPhasePro(context: Context, widthPx: Int, heightPx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val (name, illumination, age) = moonPhaseInfo()
        val moonSize = (heightPx * 0.92f).toInt()
        val moon = drawMoon(context, moonSize)
        canvas.drawBitmap(moon, widthPx * 0.04f, heightPx * 0.04f, null)
        val textX = widthPx * 0.48f
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor()
            textSize = heightPx * 0.10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary()
            textSize = heightPx * 0.095f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.LEFT
        }
        canvas.drawText(name, textX, heightPx * 0.34f, namePaint)
        canvas.drawText("$illumination% lit tonight", textX, heightPx * 0.56f, subPaint)
        canvas.drawText(
            "Age %.1f days".format(age), textX, heightPx * 0.76f, subPaint,
        )
        return bitmap
    }

    // ------------------------------------------------------------------ gallery
    /** The photo permission for this Android version (media on 13+, storage below). */
    fun photoPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }

    /** True when the app may read the gallery. */
    fun hasPhotoPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, photoPermission()) ==
            PackageManager.PERMISSION_GRANTED

    /** How many photos are in the phone's gallery (0 without permission).
     *  v2.0: any provider failure returns 0 instead of throwing — a
     *  throwing query used to kill the whole widget refresh (via
     *  safeRefresh the widget then froze on its stale empty state with a
     *  tap that looked dead), which is exactly the Photo Frame failure. */
    fun galleryPhotoCount(context: Context): Int {
        return try {
            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                android.Manifest.permission.READ_MEDIA_IMAGES
            } else {
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            }
            if (ContextCompat.checkSelfPermission(context, permission) !=
                PackageManager.PERMISSION_GRANTED
            ) return 0
            val cursor = context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.Images.Media._ID),
                null, null, null,
            ) ?: return 0
            cursor.use { it.count }
        } catch (_: Exception) {
            0
        }
    }

    /** The [index]-th newest gallery photo, centre-cropped to [sizePx].
     *  v2.0: any failure returns null instead of throwing (see above). */
    fun loadGalleryPhoto(context: Context, index: Int, sizePx: Int): Bitmap? {
        return try {
            loadGalleryPhotoUnsafe(context, index, sizePx)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadGalleryPhotoUnsafe(context: Context, index: Int, sizePx: Int): Bitmap? {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            android.Manifest.permission.READ_MEDIA_IMAGES
        } else {
            android.Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(context, permission) !=
            PackageManager.PERMISSION_GRANTED
        ) return null
        val uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val cursor = context.contentResolver.query(
            uri,
            arrayOf(MediaStore.Images.Media._ID),
            null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC",
        ) ?: return null
        val id: Long
        cursor.use {
            if (it.count == 0) return null
            val safeIndex = ((index % it.count) + it.count) % it.count
            it.moveToPosition(safeIndex)
            id = it.getLong(0)
        }
        val photoUri = ContentUris.withAppendedId(uri, id)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(photoUri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        } ?: return null
        val scale = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / sizePx)
        val opts = BitmapFactory.Options().apply { inSampleSize = scale }
        val decoded = context.contentResolver.openInputStream(photoUri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        return centerCrop(decoded, sizePx, sizePx)
    }

    /** v2.1: true when the user gave PARTIAL photo access (Android 14+,
     *  "Select photos"): READ_MEDIA_IMAGES is granted, but only for the
     *  photos the user picked — and READ_MEDIA_VISUAL_USER_SELECTED is
     *  granted too. Full access grants the first but NOT the second, so
     *  the two together are exactly the partial case. The Photo Frame
     *  uses this to tell "partial, nothing selected" (offer the picker
     *  again) apart from "no photos at all" (offer the camera). */
    fun isPartialPhotoAccess(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        return try {
            ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.READ_MEDIA_IMAGES,
            ) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
        } catch (_: Exception) {
            false
        }
    }

    /** Decode one content Uri (a photo the user picked) centre-cropped
     *  to [sizePx]. Any failure — deleted photo, lost Uri permission,
     *  unreadable file — returns null instead of throwing, so the
     *  caller can fall back to the newest gallery photo. */
    fun loadGalleryPhotoUri(context: Context, uri: Uri, sizePx: Int): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val scale = maxOf(1, minOf(bounds.outWidth, bounds.outHeight) / sizePx)
            val opts = BitmapFactory.Options().apply { inSampleSize = scale }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null
            centerCrop(decoded, sizePx, sizePx)
        } catch (_: Throwable) {
            null
        }
    }

    /** The photo the user CHOSE for one Photo Frame instance (v2.1):
     *  the Uri saved by the picker flow, or null when nothing was
     *  chosen yet, the photo was deleted, or the Uri permission was
     *  lost. Callers fall back to the newest gallery photo on null. */
    fun loadChosenPhoto(context: Context, appWidgetId: Int, sizePx: Int): Bitmap? {
        val localFile = java.io.File(context.filesDir, "photo_frame_$appWidgetId.jpg")
        if (localFile.isFile) {
            try {
                val decoded = BitmapFactory.decodeFile(localFile.absolutePath)
                if (decoded != null) return centerCrop(decoded, sizePx, sizePx)
            } catch (_: Throwable) {
                // Fall back to URI below.
            }
        }
        val uriString = WidgetHubPrefs.photoFrameUri(context, appWidgetId) ?: return null
        val uri = try {
            Uri.parse(uriString)
        } catch (_: Exception) {
            return null
        }
        return loadGalleryPhotoUri(context, uri, sizePx)
    }

    /** Typographic 1: Tall condensed outline digits (e.g. "0839"). */
    fun drawCondensedOutlineDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = hourText(now.get(Calendar.HOUR_OF_DAY), is24) + "%02d".format(now.get(Calendar.MINUTE))
        val scale = if (style == WidgetHubPrefs.STYLE_MINIMAL) 0.84f else 1f
        val textSize = sizePx * 0.62f * scale
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textScaleX = 0.52f
            this.style = Paint.Style.STROKE
            strokeWidth = sizePx * (if (style == WidgetHubPrefs.STYLE_MINIMAL) 0.014f else 0.022f)
            strokeJoin = Paint.Join.ROUND
            if (style == WidgetHubPrefs.STYLE_3D) {
                setShadowLayer(sizePx * 0.03f, sizePx * 0.015f, sizePx * 0.02f, Color.argb(170, 0, 0, 0))
            }
        }
        val fm = paint.fontMetrics
        val cy = sizePx * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(time, sizePx * 0.5f, cy, paint)
        return bitmap
    }

    /** Typographic 2: Chunky bold digits with orange accent dots. */
    fun drawDotAccentDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = hourText(now.get(Calendar.HOUR_OF_DAY), is24) + "%02d".format(now.get(Calendar.MINUTE))
        val scale = if (style == WidgetHubPrefs.STYLE_MINIMAL) 0.84f else 1f
        val textSize = sizePx * 0.42f * scale
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.02f
            if (style == WidgetHubPrefs.STYLE_3D) {
                setShadowLayer(sizePx * 0.03f, sizePx * 0.015f, sizePx * 0.02f, Color.argb(170, 0, 0, 0))
            }
        }
        val fm = textPaint.fontMetrics
        val cy = sizePx * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(time, sizePx * 0.5f, cy, textPaint)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F97316")
        }
        val totalW = textPaint.measureText(time)
        val startX = sizePx * 0.5f - totalW * 0.5f
        val r = sizePx * 0.042f * scale
        val dotOffsets = listOf(0.14f to 0.54f, 0.40f to 0.38f, 0.62f to 0.62f, 0.86f to 0.36f)
        dotOffsets.forEach { (fx, fy) ->
            canvas.drawCircle(startX + totalW * fx, sizePx * fy, r, dotPaint)
        }
        return bitmap
    }

    /** Typographic 3: Bold stencil-cut digits with crisp horizontal breaks. */
    fun drawStencilBoldDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = hourText(now.get(Calendar.HOUR_OF_DAY), is24) + "%02d".format(now.get(Calendar.MINUTE))
        val scale = if (style == WidgetHubPrefs.STYLE_MINIMAL) 0.85f else 1f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.44f * scale
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textScaleX = 0.85f
            if (style == WidgetHubPrefs.STYLE_3D) {
                setShadowLayer(sizePx * 0.025f, sizePx * 0.015f, sizePx * 0.02f, Color.argb(160, 0, 0, 0))
            }
        }
        val fm = paint.fontMetrics
        val cy = sizePx * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(time, sizePx * 0.5f, cy, paint)
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        val gapH = sizePx * 0.024f
        canvas.drawRect(0f, sizePx * 0.50f - gapH * 0.5f, sizePx.toFloat(), sizePx * 0.50f + gapH * 0.5f, clearPaint)
        canvas.drawRect(sizePx * 0.492f, 0f, sizePx * 0.508f, sizePx.toFloat(), clearPaint)
        return bitmap
    }

    /** Typographic 4: Striped retro italic digits with scanline cutouts. */
    fun drawStripedRetroDigital(sizePx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val time = hourText(now.get(Calendar.HOUR_OF_DAY), is24) + "%02d".format(now.get(Calendar.MINUTE))
        val scale = if (style == WidgetHubPrefs.STYLE_MINIMAL) 0.85f else 1f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = sizePx * 0.42f * scale
            typeface = Typeface.create("sans-serif-black", Typeface.BOLD_ITALIC)
            textAlign = Paint.Align.CENTER
            if (style == WidgetHubPrefs.STYLE_3D) {
                setShadowLayer(sizePx * 0.025f, sizePx * 0.015f, sizePx * 0.02f, Color.argb(160, 0, 0, 0))
            }
        }
        val fm = paint.fontMetrics
        val cy = sizePx * 0.5f - (fm.ascent + fm.descent) * 0.5f
        canvas.drawText(time, sizePx * 0.5f, cy, paint)
        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        val step = sizePx * 0.042f
        var y = sizePx * 0.30f
        while (y < sizePx * 0.72f) {
            canvas.drawRect(0f, y, sizePx.toFloat(), y + step * 0.36f, clearPaint)
            y += step
        }
        return bitmap
    }

    /** Typographic 5: 5x7 LED dot-matrix HH:MM grid (4x2 wide). */
    fun drawDotMatrixDigital(widthPx: Int, heightPx: Int, style: String = WidgetHubPrefs.STYLE_3D, is24: Boolean = true): Bitmap {
        val bitmap = aodCanvas(widthPx, heightPx)
        val canvas = Canvas(bitmap)
        val now = Calendar.getInstance()
        val str = hourText(now.get(Calendar.HOUR_OF_DAY), is24) + ":" + "%02d".format(now.get(Calendar.MINUTE))
        val glyphs = mapOf(
            '0' to intArrayOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110),
            '1' to intArrayOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
            '2' to intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111),
            '3' to intArrayOf(0b11110, 0b00001, 0b00001, 0b01110, 0b00001, 0b00001, 0b11110),
            '4' to intArrayOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010),
            '5' to intArrayOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110),
            '6' to intArrayOf(0b00110, 0b01000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110),
            '7' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000),
            '8' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110),
            '9' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00010, 0b01100),
            ':' to intArrayOf(0b00000, 0b00100, 0b00100, 0b00000, 0b00100, 0b00100, 0b00000),
        )
        var totalCols = -1
        for (ch in str) totalCols += if (ch == ':') 4 else 6
        val cell = minOf((widthPx * 0.84f) / totalCols, (heightPx * 0.68f) / 7f)
        val radius = cell * (if (style == WidgetHubPrefs.STYLE_MINIMAL) 0.30f else 0.38f)
        val startX = (widthPx - totalCols * cell) * 0.5f + cell * 0.5f
        val startY = (heightPx - 7 * cell) * 0.5f + cell * 0.5f
        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(42, 255, 255, 255) }
        var colCursor = 0
        str.forEach { ch ->
            val rows = glyphs[ch] ?: return@forEach
            val cols = if (ch == ':') 3 else 5
            for (r in 0 until 7) {
                val mask = rows[r]
                for (c in 0 until cols) {
                    val bitIdx = (if (ch == ':') 3 else 4) - c
                    val lit = ((mask shr bitIdx) and 1) == 1
                    val cx = startX + (colCursor + c) * cell
                    val cy = startY + r * cell
                    canvas.drawCircle(cx, cy, radius, if (lit) litPaint else dimPaint)
                }
            }
            colCursor += cols + 1
        }
        return bitmap
    }

    /** Scaled text size for widget TextViews (base sp × user scale). */
    fun scaledSp(context: Context, baseSp: Float): Float =
        baseSp * WidgetHubPrefs.textScale(context)

    /** Whether the launcher supports 1-tap pinning (API 26+). */
    fun canPin(context: Context): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

    /**
     * Try 1-tap pinning; returns true if the pin request was shown.
     * Callers show the manual fallback dialog when this returns false.
     */
    fun requestPin(context: Context, providerClass: Class<*>): Boolean {
        if (!canPin(context)) return false
        val manager = AppWidgetManager.getInstance(context)
        return manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
    }
}
