package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Glass 3D Digital — 4x2. A frosted glass panel (translucent white, top
 * gloss, bright rim, soft shadow) with raised glossy dark digits
 * "10:09" on one line and the date underneath. The live Style setting
 * changes the depth: 3D is fully extruded, Simple is flat on the glass,
 * Minimal is a faint panel with thin digits. Updates every minute.
 */
class DigitalGlass3DWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_digital_wide)
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_glass_3d", WidgetUtils.drawGlass3DDigital(
                1024, 512, WidgetHubPrefs.widgetStyle(context, "digital_glass_3d"),
                WidgetHubPrefs.is24Hour(context, "digital_glass_3d"),
            ))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, DigitalGlass3DWidget::class.java, views)
        }
    }
}
