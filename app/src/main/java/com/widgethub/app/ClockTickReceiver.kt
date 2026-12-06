package com.widgethub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.widgethub.app.widgets.ActivityWidget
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
import com.widgethub.app.widgets.DigitalGlass3DWidget
import com.widgethub.app.widgets.DigitalGold3DWidget
import com.widgethub.app.widgets.DigitalMetal3DWidget
import com.widgethub.app.widgets.DigitalMinimal3DWidget
import com.widgethub.app.widgets.DigitalNeon3DWidget
import com.widgethub.app.widgets.DigitalOutlineNeon3DWidget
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
                // Restart step counting too: the service does not survive a
                // reboot, and nothing else restarts it until the app opens.
                // Guarded: a foreground-service start can be refused when
                // the phone is still in a restricted state after boot.
                try {
                    StepCounterService.startIfAvailable(context)
                } catch (_: Exception) {
                }
            }
            WidgetUpdateScheduler.ACTION_MINUTE_TICK -> {
                // Exact-alarm chain: schedule the next minute FIRST, before
                // any refresh work, so a slow or failing refresh can never
                // break the chain.
                WidgetUpdateScheduler.rescheduleAfterTick(context)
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
            safeRefresh("LineClockWidget") { LineClockWidget.refresh(context) }
            safeRefresh("DateDayWidget") { DateDayWidget.refresh(context) }
            safeRefresh("PixelSignatureWidget") { PixelSignatureWidget.refresh(context) }
            safeRefresh("PixelOutlineWidget") { PixelOutlineWidget.refresh(context) }
            safeRefresh("PixelSignatureBlueWidget") { PixelSignatureBlueWidget.refresh(context) }
            safeRefresh("PixelSignaturePinkWidget") { PixelSignaturePinkWidget.refresh(context) }
            safeRefresh("PixelSignatureWhiteWidget") { PixelSignatureWhiteWidget.refresh(context) }
            safeRefresh("PixelSignatureMintWidget") { PixelSignatureMintWidget.refresh(context) }
            safeRefresh("ActivityWidget") { ActivityWidget.refresh(context) }
            safeRefresh("RetroPixelClockWidget") { RetroPixelClockWidget.refresh(context) }
            safeRefresh("AnalogWhiteWidget") { AnalogWhiteWidget.refresh(context) }
            safeRefresh("AnalogDarkWidget") { AnalogDarkWidget.refresh(context) }
            safeRefresh("AnalogScallopedDarkWidget") { AnalogScallopedDarkWidget.refresh(context) }
            safeRefresh("AnalogScallopedMintWidget") { AnalogScallopedMintWidget.refresh(context) }
            safeRefresh("AnalogDateWidget") { AnalogDateWidget.refresh(context) }
            safeRefresh("Digital3DBlockWidget") { Digital3DBlockWidget.refresh(context) }
            safeRefresh("DigitalNeon3DWidget") { DigitalNeon3DWidget.refresh(context) }
            safeRefresh("DigitalGlass3DWidget") { DigitalGlass3DWidget.refresh(context) }
            safeRefresh("DigitalMetal3DWidget") { DigitalMetal3DWidget.refresh(context) }
            safeRefresh("DigitalClay3DWidget") { DigitalClay3DWidget.refresh(context) }
            safeRefresh("DigitalMinimal3DWidget") { DigitalMinimal3DWidget.refresh(context) }
            safeRefresh("DigitalAurora3DWidget") { DigitalAurora3DWidget.refresh(context) }
            safeRefresh("DigitalGold3DWidget") { DigitalGold3DWidget.refresh(context) }
            safeRefresh("DigitalOutlineNeon3DWidget") { DigitalOutlineNeon3DWidget.refresh(context) }
            safeRefresh("DigitalWood3DWidget") { DigitalWood3DWidget.refresh(context) }
            safeRefresh("AnalogRoman3DWidget") { AnalogRoman3DWidget.refresh(context) }
            safeRefresh("AnalogSunset3DWidget") { AnalogSunset3DWidget.refresh(context) }
            safeRefresh("RamMemoryWidget") { RamMemoryWidget.refresh(context) }
            safeRefresh("NetworkSpeedWidget") { NetworkSpeedWidget.refresh(context) }
            safeRefresh("DataUsageWidget") { DataUsageWidget.refresh(context) }
            safeRefresh("VolumeControlWidget") { VolumeControlWidget.refresh(context) }
            safeRefresh("NothingDotClockWidget") { NothingDotClockWidget.refresh(context) }
            safeRefresh("NothingRedDotClockWidget") { NothingRedDotClockWidget.refresh(context) }
            safeRefresh("NothingRedOutlineDateWidget") { NothingRedOutlineDateWidget.refresh(context) }
            safeRefresh("NothingRedAnalogWidget") { NothingRedAnalogWidget.refresh(context) }
            safeRefresh("NothingWorldClockWidget") { NothingWorldClockWidget.refresh(context) }
            safeRefresh("NothingSunriseWidget") { NothingSunriseWidget.refresh(context) }
            safeRefresh("NothingCountdownWidget") { NothingCountdownWidget.refresh(context) }
            safeRefresh("CountdownWidget") { CountdownWidget.refresh(context) }
            safeRefresh("NothingPomodoroWidget") { NothingPomodoroWidget.refresh(context) }
            safeRefresh("CalendarWidget") { CalendarWidget.refresh(context) }
            safeRefresh("TodayAlarmWidget") { TodayAlarmWidget.refresh(context) }
            safeRefresh("MoonPhaseWidget") { MoonPhaseWidget.refresh(context) }
            safeRefresh("MoonPhaseProWidget") { MoonPhaseProWidget.refresh(context) }
            safeRefresh("SunriseSunsetWidget") { SunriseSunsetWidget.refresh(context) }
            safeRefresh("DailyQuoteWidget") { DailyQuoteWidget.refresh(context) }
            safeRefresh("AodDigitalClockWidget") { AodDigitalClockWidget.refresh(context) }
            safeRefresh("AodAnalogClockWidget") { AodAnalogClockWidget.refresh(context) }
            safeRefresh("AodDateClockWidget") { AodDateClockWidget.refresh(context) }
            safeRefresh("AodMoonRingWidget") { AodMoonRingWidget.refresh(context) }
            safeRefresh("AodBlobAnalogWidget") { AodBlobAnalogWidget.refresh(context) }
            safeRefresh("AodBoldCondensedDateWidget") { AodBoldCondensedDateWidget.refresh(context) }
            safeRefresh("AodPlayfulHanddrawnWidget") { AodPlayfulHanddrawnWidget.refresh(context) }
            safeRefresh("AodSerifStackedWidget") { AodSerifStackedWidget.refresh(context) }
            safeRefresh("AodChunkyNumeralsWidget") { AodChunkyNumeralsWidget.refresh(context) }
            safeRefresh("SageStackedClockWidget") { SageStackedClockWidget.refresh(context) }
            safeRefresh("PlayfulDateWidget") { PlayfulDateWidget.refresh(context) }
            safeRefresh("ChunkyDateWidget") { ChunkyDateWidget.refresh(context) }
            safeRefresh("PlayfulAnalogWidget") { PlayfulAnalogWidget.refresh(context) }
            safeRefresh("ChunkyDigitalWidget") { ChunkyDigitalWidget.refresh(context) }
            safeRefresh("SageAnalogWidget") { SageAnalogWidget.refresh(context) }
            safeRefresh("SageDateWidget") { SageDateWidget.refresh(context) }
            safeRefresh("OutlineDigitalWidget") { OutlineDigitalWidget.refresh(context) }
            safeRefresh("AodBinaryClockWidget") { AodBinaryClockWidget.refresh(context) }
            safeRefresh("AodWordClockWidget") { AodWordClockWidget.refresh(context) }
            safeRefresh("AodEdgeClockWidget") { AodEdgeClockWidget.refresh(context) }
            // v1.9: Screen Time re-reads UsageStats every minute — the
            // query is one light single-day lookup, and refresh() always
            // reads the CURRENT day (startOfDay..now), never a cached value.
            safeRefresh("ScreenTimeWidget") { ScreenTimeWidget.refresh(context) }
        }

        /** One widget's refresh, guarded on its own: a failure is logged
         *  and the rest still update. */
        private fun safeRefresh(name: String, block: () -> Unit) {
            try {
                block()
            } catch (e: Exception) {
                Log.w(TAG, "refresh failed: $name", e)
            }
        }
    }
}
