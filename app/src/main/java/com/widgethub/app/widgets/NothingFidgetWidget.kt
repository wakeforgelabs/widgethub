package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Nothing 9. Fidget Spinner — 2×2. Black rounded-square face with 3 grey
 * lobes and bearings, like the spinner in Jeetu's reference photo. A real
 * spinning animation is not possible in a home-screen widget (RemoteViews
 * cannot animate), so each tap spins it +120° — the lobes visibly jump to
 * a new position. The angle is kept in prefs so it survives a reboot. The
 * face bitmap is drawn per instance at the widget's real size
 * (nothingWidgetSizePx) so it always fills the widget exactly.
 */
class NothingFidgetWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SPIN) {
            val prefs = WidgetHubPrefs.prefs(context)
            val angle = prefs.getFloat(WidgetHubPrefs.KEY_FIDGET_ANGLE, 0f)
            val spins = prefs.getInt("nothing_fidget_spins", 0) + 1
            prefs.edit {
                putFloat(WidgetHubPrefs.KEY_FIDGET_ANGLE, (angle + 45f) % 360f)
                putInt("nothing_fidget_spins", spins)
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_SPIN = "com.widgethub.app.nothing.FIDGET_SPIN"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingFidgetWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val angle = prefs.getFloat(WidgetHubPrefs.KEY_FIDGET_ANGLE, 0f)
            val spins = prefs.getInt("nothing_fidget_spins", 0)
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 250, 250)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_fidget)
            val bitmap = WidgetUtils.drawFidget(context, minOf(wPx, hPx), angle, spins)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_SPIN, 303, NothingFidgetWidget::class.java,
                ),
            )
            WidgetUtils.updateOne(context, NothingFidgetWidget::class.java, appWidgetId, views)
        }
    }
}
