package com.widgethub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.widgethub.app.widgets.AnalogDarkWidget
import com.widgethub.app.widgets.AnalogDateWidget
import com.widgethub.app.widgets.AnalogScallopedDarkWidget
import com.widgethub.app.widgets.AnalogScallopedMintWidget
import com.widgethub.app.widgets.AnalogWhiteWidget
import com.widgethub.app.widgets.CalendarWidget
import com.widgethub.app.widgets.DateDayWidget
import com.widgethub.app.widgets.LineClockWidget
import com.widgethub.app.widgets.NothingCountdownWidget
import com.widgethub.app.widgets.NothingDotClockWidget
import com.widgethub.app.widgets.NothingPomodoroWidget
import com.widgethub.app.widgets.NothingRedAnalogWidget
import com.widgethub.app.widgets.NothingRedDotClockWidget
import com.widgethub.app.widgets.NothingRedOutlineDateWidget
import com.widgethub.app.widgets.NothingWorldClockWidget
import com.widgethub.app.widgets.DailyQuoteWidget
import com.widgethub.app.widgets.MoonPhaseWidget
import com.widgethub.app.widgets.PixelOutlineWidget
import com.widgethub.app.widgets.PixelSignatureBlueWidget
import com.widgethub.app.widgets.PixelSignaturePinkWidget
import com.widgethub.app.widgets.PixelSignatureWhiteWidget
import com.widgethub.app.widgets.PixelSignatureMintWidget
import com.widgethub.app.widgets.ActivityWidget
import com.widgethub.app.widgets.RetroPixelClockWidget
import com.widgethub.app.widgets.PixelSignatureWidget
import com.widgethub.app.widgets.TodayAlarmWidget
import com.widgethub.app.widgets.Digital3DBlockWidget
import com.widgethub.app.widgets.DigitalNeon3DWidget
import com.widgethub.app.widgets.DigitalGlass3DWidget
import com.widgethub.app.widgets.DigitalMetal3DWidget
import com.widgethub.app.widgets.DigitalClay3DWidget
import com.widgethub.app.widgets.DigitalMinimal3DWidget
import com.widgethub.app.widgets.DigitalAurora3DWidget
import com.widgethub.app.widgets.DigitalGold3DWidget
import com.widgethub.app.widgets.DigitalOutlineNeon3DWidget
import com.widgethub.app.widgets.DigitalWood3DWidget
import com.widgethub.app.widgets.AnalogRoman3DWidget
import com.widgethub.app.widgets.AnalogSunset3DWidget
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
import com.widgethub.app.widgets.MoonPhaseProWidget
import com.widgethub.app.widgets.RamMemoryWidget
import com.widgethub.app.widgets.NetworkSpeedWidget
import com.widgethub.app.widgets.DataUsageWidget
import com.widgethub.app.widgets.VolumeControlWidget

/**
 * Receives the per-minute AlarmManager tick plus system time/date changes,
 * and re-draws every time-based widget.
 *
 * Note: ACTION_TIME_TICK cannot be received from the manifest, which is why
 * the per-minute tick goes through AlarmManager (see WidgetUpdateScheduler).
 * BOOT_COMPLETED re-arms the tick after a reboot.
 */
class ClockTickReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                WidgetUpdateScheduler.startClockTicks(context)
            }
            WidgetUpdateScheduler.ACTION_MINUTE_TICK -> {
                // Exact-alarm chain: schedule the next minute now.
                WidgetUpdateScheduler.rescheduleAfterTick(context)
            }
        }
        LineClockWidget.refresh(context)
        DateDayWidget.refresh(context)
        PixelSignatureWidget.refresh(context)
        PixelOutlineWidget.refresh(context)
        PixelSignatureBlueWidget.refresh(context)
        PixelSignaturePinkWidget.refresh(context)
        PixelSignatureWhiteWidget.refresh(context)
        PixelSignatureMintWidget.refresh(context)
        ActivityWidget.refresh(context)
        RetroPixelClockWidget.refresh(context)
        AnalogWhiteWidget.refresh(context)
        AnalogDarkWidget.refresh(context)
        AnalogScallopedDarkWidget.refresh(context)
        AnalogScallopedMintWidget.refresh(context)
        AnalogDateWidget.refresh(context)
        Digital3DBlockWidget.refresh(context)
        DigitalNeon3DWidget.refresh(context)
        DigitalGlass3DWidget.refresh(context)
        DigitalMetal3DWidget.refresh(context)
        DigitalClay3DWidget.refresh(context)
        DigitalMinimal3DWidget.refresh(context)
        DigitalAurora3DWidget.refresh(context)
        DigitalGold3DWidget.refresh(context)
        DigitalOutlineNeon3DWidget.refresh(context)
        DigitalWood3DWidget.refresh(context)
        AnalogRoman3DWidget.refresh(context)
        AnalogSunset3DWidget.refresh(context)
        RamMemoryWidget.refresh(context)
        NetworkSpeedWidget.refresh(context)
        DataUsageWidget.refresh(context)
        VolumeControlWidget.refresh(context)
        NothingDotClockWidget.refresh(context)
        NothingRedDotClockWidget.refresh(context)
        NothingRedOutlineDateWidget.refresh(context)
        NothingRedAnalogWidget.refresh(context)
        NothingWorldClockWidget.refresh(context)
        NothingCountdownWidget.refresh(context)
        NothingPomodoroWidget.refresh(context)
        CalendarWidget.refresh(context)
        TodayAlarmWidget.refresh(context)
        MoonPhaseWidget.refresh(context)
        MoonPhaseProWidget.refresh(context)
        DailyQuoteWidget.refresh(context)
        AodDigitalClockWidget.refresh(context)
        AodAnalogClockWidget.refresh(context)
        AodDateClockWidget.refresh(context)
        AodMoonRingWidget.refresh(context)
        AodBlobAnalogWidget.refresh(context)
        AodBoldCondensedDateWidget.refresh(context)
        AodPlayfulHanddrawnWidget.refresh(context)
        AodSerifStackedWidget.refresh(context)
        AodChunkyNumeralsWidget.refresh(context)
        AodBinaryClockWidget.refresh(context)
        AodWordClockWidget.refresh(context)
        AodEdgeClockWidget.refresh(context)
    }
}
