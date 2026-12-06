package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler

/** WidgetHub's own 3. Moon Phase — 2×2. Tonight's moon, drawn from the
 *  real phase (synodic month from the known new moon of 2000-01-06):
 *  phase name + illumination %. No network, no location. Tap opens the app. */
class MoonPhaseWidget : AppWidgetProvider() {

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
            val (name, illumination, _) = WidgetUtils.moonPhaseInfo()
            val views = RemoteViews(context.packageName, R.layout.widget_moon_phase)
            views.setImageViewBitmap(
                R.id.moon_face, WidgetUtils.drawMoon(context, 256),
            )
            views.setTextViewText(R.id.moon_name, name)
            views.setTextViewText(R.id.moon_illum, "$illumination% lit tonight")
            views.setTextColor(R.id.moon_name, WidgetUtils.inkColor())
            views.setTextColor(R.id.moon_illum, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.moon_name, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            views.setTextViewTextSize(
                R.id.moon_illum, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root, WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, MoonPhaseWidget::class.java, views)
        }
    }
}
