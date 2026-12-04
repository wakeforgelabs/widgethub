package com.widgethub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.widgethub.app.widgets.CalendarWidget
import com.widgethub.app.widgets.DateDayWidget
import com.widgethub.app.widgets.DigitalClockWidget
import com.widgethub.app.widgets.LineClockWidget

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
        DigitalClockWidget.refresh(context)
        DateDayWidget.refresh(context)
        CalendarWidget.refresh(context)
    }
}
