package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 3D Block Digital — 2x2. Chunky white digits extruded off dark slate
 * blocks, one block per row (HH over MM), with a bevelled edge and an
 * accent base strip. The live Style setting changes the depth: 3D is
 * fully extruded, Simple is flat on the blocks, Minimal is thin digits
 * with no blocks at all. Updates every minute via the tick.
 */
class Digital3DBlockWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_pixel_sig)
            val bitmap = WidgetUtils.styleClockBitmap(context, "digital_3d_block", WidgetUtils.drawDigital3DBlock(
                512, WidgetHubPrefs.widgetStyle(context, "digital_3d_block"),
                WidgetHubPrefs.is24Hour(context, "digital_3d_block"),
            ))
            views.setImageViewBitmap(R.id.pixel_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, Digital3DBlockWidget::class.java, views)
        }
    }
}
