package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/**
 * 18. Analog Scalloped Mint — 2×2. Pale mint face with a mint scalloped
 * outline, white hands with a mint edge, small ring dot at 6 o'clock
 * (Jeetu's reference image 5).
 */
class AnalogScallopedMintWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_analog_scalloped_mint)
            val bitmap = WidgetUtils.styleClockBitmap(context, "analog_scalloped_mint", WidgetUtils.drawAnalogScallopedMint(context, 512, WidgetHubPrefs.widgetStyle(context, "analog_scalloped_mint")))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, AnalogScallopedMintWidget::class.java, views)
        }
    }
}
