package com.widgethub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.widgethub.app.widgets.ActivityWidget
import com.widgethub.app.widgets.WidgetUtils
import com.widgethub.app.widgets.AnalogDarkWidget
import com.widgethub.app.widgets.AnalogDateWidget
import com.widgethub.app.widgets.AnalogRoman3DWidget
import com.widgethub.app.widgets.AnalogScallopedDarkWidget
import com.widgethub.app.widgets.AnalogScallopedMintWidget
import com.widgethub.app.widgets.AnalogSunset3DWidget
import com.widgethub.app.widgets.AnalogWhiteWidget
import com.widgethub.app.widgets.AodAnalogClockWidget
import com.widgethub.app.widgets.AodBinaryClockWidget
import com.widgethub.app.widgets.AodBlobAnalogWidget
import com.widgethub.app.widgets.AodBoldCondensedDateWidget
import com.widgethub.app.widgets.AodChunkyNumeralsWidget
import com.widgethub.app.widgets.AodDateClockWidget
import com.widgethub.app.widgets.AodDigitalClockWidget
import com.widgethub.app.widgets.AodEdgeClockWidget
import com.widgethub.app.widgets.AodMoonRingWidget
import com.widgethub.app.widgets.AodPlayfulHanddrawnWidget
import com.widgethub.app.widgets.AodSerifStackedWidget
import com.widgethub.app.widgets.AodWordClockWidget
import com.widgethub.app.widgets.CalendarWidget
import com.widgethub.app.widgets.ChunkyDateWidget
import com.widgethub.app.widgets.ChunkyDigitalWidget
import com.widgethub.app.widgets.CountdownWidget
import com.widgethub.app.widgets.DailyQuoteWidget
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
import com.widgethub.app.widgets.LineClockWidget
import com.widgethub.app.widgets.MoonPhaseProWidget
import com.widgethub.app.widgets.MoonPhaseWidget
import com.widgethub.app.widgets.NetworkSpeedWidget
import com.widgethub.app.widgets.NothingCountdownWidget
import com.widgethub.app.widgets.NothingDotClockWidget
import com.widgethub.app.widgets.NothingPomodoroWidget
import com.widgethub.app.widgets.NothingRedAnalogWidget
import com.widgethub.app.widgets.NothingRedDotClockWidget
import com.widgethub.app.widgets.NothingRedOutlineDateWidget
import com.widgethub.app.widgets.NothingSunriseWidget
import com.widgethub.app.widgets.NothingWorldClockWidget
import com.widgethub.app.widgets.OutlineDigitalWidget
import com.widgethub.app.widgets.PixelOutlineWidget
import com.widgethub.app.widgets.PixelSignatureBlueWidget
import com.widgethub.app.widgets.PixelSignatureMintWidget
import com.widgethub.app.widgets.PixelSignaturePinkWidget
import com.widgethub.app.widgets.PixelSignatureWhiteWidget
import com.widgethub.app.widgets.PixelSignatureWidget
import com.widgethub.app.widgets.PlayfulAnalogWidget
import com.widgethub.app.widgets.PlayfulDateWidget
import com.widgethub.app.widgets.RamMemoryWidget
import com.widgethub.app.widgets.RetroPixelClockWidget
import com.widgethub.app.widgets.SageAnalogWidget
import com.widgethub.app.widgets.SageDateWidget
import com.widgethub.app.widgets.SageStackedClockWidget
import com.widgethub.app.widgets.ScreenTimeWidget
import com.widgethub.app.widgets.SunriseSunsetWidget
import com.widgethub.app.widgets.TodayAlarmWidget
import com.widgethub.app.widgets.VolumeControlWidget

/**
 * Receives the per-minute AlarmManager tick plus system time/date changes,
 * and re-draws every time-based widget.
 *
 * Note: ACTION_TIME_TICK cannot be received from the manifest, which is why
 * the per-minute tick goes through AlarmManager (see WidgetUpdateScheduler).
 * BOOT_COMPLETED re-arms the tick after a reboot.
 *
 * v1.6: the refresh list used to live only in onReceive, so the per-minute
 * tick was the only thing that ever redrew the clocks. refreshAll() is now
 * the ONE shared list — the receiver and the 15-minute ClockRefreshWorker
 * both call it, so the two can never drift apart. Every widget refresh is
 * guarded on its own (log and continue): one failing widget can never stop
 * the others from updating. Countdown / Sunrise-Sunset / Nothing Sunrise
 * are time-based too, so they joined the list here (they were only redrawn
 * when added before).
 */
class ClockTickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                WidgetUpdateScheduler.startClockTicks(context)
                WidgetUpdateScheduler.startClockWork(context)
                // v2.0: restart the second-hand chain after a reboot too.
                SecondHandScheduler.startIfNeeded(context)
                // Restart step counting too: the service does not survive a
                // reboot, and nothing else restarts it until the app opens.
                // Guarded: a foreground-service start can be refused when
                // the phone is still in a restricted state after boot.
                try {
                    StepCounterService.startIfAvailable(context)
                } catch (_: Exception) {
                }
                // v2.1: restart the AOD service too, so the AOD keeps
                // showing after a reboot when the user turned it on.
                // startIfEnabled no-ops when AOD is off.
                AodService.startIfEnabled(context)
            }
            WidgetUpdateScheduler.ACTION_MINUTE_TICK -> {
                // Exact-alarm chain: schedule the next minute FIRST, before
                // any refresh work, so a slow or failing refresh can never
                // break the chain.
                WidgetUpdateScheduler.rescheduleAfterTick(context)
                // v2.0: the minute tick is the restarter for the second
                // hand — if the screen is on and a second-hand widget is
                // placed, the 1-second chain starts (again) here.
                SecondHandScheduler.startIfNeeded(context)
            }
            SecondHandScheduler.ACTION_SECOND_TICK -> {
                // v2.0: one second-hand step. The chain stops itself when
                // the screen goes off or no second-hand widget is placed,
                // and the minute tick / app open restarts it. No full
                // refreshAll here — only the placed second-hand widgets.
                if (!SecondHandScheduler.isScreenOn(context)) {
                    SecondHandScheduler.stop(context)
                    return
                }
                if (!SecondHandScheduler.hasPlacedSecondHandWidget(context)) {
                    SecondHandScheduler.stop(context)
                    return
                }
                WidgetUtils.refreshSecondHandWidgets(context)
                SecondHandScheduler.scheduleNextSecond(context)
                return
            }
        }
        refreshAll(context)
    }

    companion object {
        private const val TAG = "ClockTickReceiver"

        /** Re-draw every time-based widget. Shared by the per-minute tick
         *  and the 15-minute WorkManager safety net — keep this as the only
         *  list, so the two can never drift. */
        fun refreshAll(context: Context) {
            WidgetUtils.safeRefreshPlaced(context, LineClockWidget::class.java, "LineClockWidget") { LineClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DateDayWidget::class.java, "DateDayWidget") { DateDayWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PixelSignatureWidget::class.java, "PixelSignatureWidget") { PixelSignatureWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PixelOutlineWidget::class.java, "PixelOutlineWidget") { PixelOutlineWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PixelSignatureBlueWidget::class.java, "PixelSignatureBlueWidget") { PixelSignatureBlueWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PixelSignaturePinkWidget::class.java, "PixelSignaturePinkWidget") { PixelSignaturePinkWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PixelSignatureWhiteWidget::class.java, "PixelSignatureWhiteWidget") { PixelSignatureWhiteWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PixelSignatureMintWidget::class.java, "PixelSignatureMintWidget") { PixelSignatureMintWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, ActivityWidget::class.java, "ActivityWidget") { ActivityWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, RetroPixelClockWidget::class.java, "RetroPixelClockWidget") { RetroPixelClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogWhiteWidget::class.java, "AnalogWhiteWidget") { AnalogWhiteWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogDarkWidget::class.java, "AnalogDarkWidget") { AnalogDarkWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogScallopedDarkWidget::class.java, "AnalogScallopedDarkWidget") { AnalogScallopedDarkWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogScallopedMintWidget::class.java, "AnalogScallopedMintWidget") { AnalogScallopedMintWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogDateWidget::class.java, "AnalogDateWidget") { AnalogDateWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, Digital3DBlockWidget::class.java, "Digital3DBlockWidget") { Digital3DBlockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalNeon3DWidget::class.java, "DigitalNeon3DWidget") { DigitalNeon3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalGlass3DWidget::class.java, "DigitalGlass3DWidget") { DigitalGlass3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalMetal3DWidget::class.java, "DigitalMetal3DWidget") { DigitalMetal3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalClay3DWidget::class.java, "DigitalClay3DWidget") { DigitalClay3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalMinimal3DWidget::class.java, "DigitalMinimal3DWidget") { DigitalMinimal3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalAurora3DWidget::class.java, "DigitalAurora3DWidget") { DigitalAurora3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalGold3DWidget::class.java, "DigitalGold3DWidget") { DigitalGold3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalOutlineNeon3DWidget::class.java, "DigitalOutlineNeon3DWidget") { DigitalOutlineNeon3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalWood3DWidget::class.java, "DigitalWood3DWidget") { DigitalWood3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalCondensedOutlineWidget::class.java, "DigitalCondensedOutlineWidget") { DigitalCondensedOutlineWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalDotAccentWidget::class.java, "DigitalDotAccentWidget") { DigitalDotAccentWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalStencilBoldWidget::class.java, "DigitalStencilBoldWidget") { DigitalStencilBoldWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalStripedRetroWidget::class.java, "DigitalStripedRetroWidget") { DigitalStripedRetroWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DigitalDotMatrixWidget::class.java, "DigitalDotMatrixWidget") { DigitalDotMatrixWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogRoman3DWidget::class.java, "AnalogRoman3DWidget") { AnalogRoman3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AnalogSunset3DWidget::class.java, "AnalogSunset3DWidget") { AnalogSunset3DWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, RamMemoryWidget::class.java, "RamMemoryWidget") { RamMemoryWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NetworkSpeedWidget::class.java, "NetworkSpeedWidget") { NetworkSpeedWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DataUsageWidget::class.java, "DataUsageWidget") { DataUsageWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, VolumeControlWidget::class.java, "VolumeControlWidget") { VolumeControlWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingDotClockWidget::class.java, "NothingDotClockWidget") { NothingDotClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingRedDotClockWidget::class.java, "NothingRedDotClockWidget") { NothingRedDotClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingRedOutlineDateWidget::class.java, "NothingRedOutlineDateWidget") { NothingRedOutlineDateWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingRedAnalogWidget::class.java, "NothingRedAnalogWidget") { NothingRedAnalogWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingWorldClockWidget::class.java, "NothingWorldClockWidget") { NothingWorldClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingSunriseWidget::class.java, "NothingSunriseWidget") { NothingSunriseWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingCountdownWidget::class.java, "NothingCountdownWidget") { NothingCountdownWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, CountdownWidget::class.java, "CountdownWidget") { CountdownWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, NothingPomodoroWidget::class.java, "NothingPomodoroWidget") { NothingPomodoroWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, CalendarWidget::class.java, "CalendarWidget") { CalendarWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, TodayAlarmWidget::class.java, "TodayAlarmWidget") { TodayAlarmWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, MoonPhaseWidget::class.java, "MoonPhaseWidget") { MoonPhaseWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, MoonPhaseProWidget::class.java, "MoonPhaseProWidget") { MoonPhaseProWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, SunriseSunsetWidget::class.java, "SunriseSunsetWidget") { SunriseSunsetWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, DailyQuoteWidget::class.java, "DailyQuoteWidget") { DailyQuoteWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodDigitalClockWidget::class.java, "AodDigitalClockWidget") { AodDigitalClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodAnalogClockWidget::class.java, "AodAnalogClockWidget") { AodAnalogClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodDateClockWidget::class.java, "AodDateClockWidget") { AodDateClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodMoonRingWidget::class.java, "AodMoonRingWidget") { AodMoonRingWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodBlobAnalogWidget::class.java, "AodBlobAnalogWidget") { AodBlobAnalogWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodBoldCondensedDateWidget::class.java, "AodBoldCondensedDateWidget") { AodBoldCondensedDateWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodPlayfulHanddrawnWidget::class.java, "AodPlayfulHanddrawnWidget") { AodPlayfulHanddrawnWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodSerifStackedWidget::class.java, "AodSerifStackedWidget") { AodSerifStackedWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodChunkyNumeralsWidget::class.java, "AodChunkyNumeralsWidget") { AodChunkyNumeralsWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, SageStackedClockWidget::class.java, "SageStackedClockWidget") { SageStackedClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PlayfulDateWidget::class.java, "PlayfulDateWidget") { PlayfulDateWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, ChunkyDateWidget::class.java, "ChunkyDateWidget") { ChunkyDateWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, PlayfulAnalogWidget::class.java, "PlayfulAnalogWidget") { PlayfulAnalogWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, ChunkyDigitalWidget::class.java, "ChunkyDigitalWidget") { ChunkyDigitalWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, SageAnalogWidget::class.java, "SageAnalogWidget") { SageAnalogWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, SageDateWidget::class.java, "SageDateWidget") { SageDateWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, OutlineDigitalWidget::class.java, "OutlineDigitalWidget") { OutlineDigitalWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodBinaryClockWidget::class.java, "AodBinaryClockWidget") { AodBinaryClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodWordClockWidget::class.java, "AodWordClockWidget") { AodWordClockWidget.refresh(context) }
            WidgetUtils.safeRefreshPlaced(context, AodEdgeClockWidget::class.java, "AodEdgeClockWidget") { AodEdgeClockWidget.refresh(context) }
            // v1.9: Screen Time re-reads UsageStats every minute — the
            // query is one light single-day lookup, and refresh() always
            // reads the CURRENT day (startOfDay..now), never a cached value.
            WidgetUtils.safeRefreshPlaced(context, ScreenTimeWidget::class.java, "ScreenTimeWidget") { ScreenTimeWidget.refresh(context) }
        }

        /** One widget's refresh, guarded on its own: a failure is logged
         *  and the rest still update. Throwable, not Exception — a bitmap
         *  decode can throw OutOfMemoryError, and an uncaught Error
         *  would kill the process. */
        private fun safeRefresh(name: String, block: () -> Unit) {
            try {
                block()
            } catch (e: Throwable) {
                Log.w(TAG, "refresh failed: $name", e)
            }
        }
    }
}
