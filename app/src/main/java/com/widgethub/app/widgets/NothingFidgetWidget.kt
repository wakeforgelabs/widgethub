package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Nothing 9. Fidget Spinner — 2×2. Black circle with 3 grey lobes and
 * bearings, like the spinner in Jeetu's reference photo. A real spinning
 * animation is not possible in a home-screen widget (RemoteViews cannot
 * animate), so each tap spins it +120° — the lobes visibly jump to a new
 * position. The angle is kept in prefs so it survives a reboot.
 */
class NothingFidgetWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_SPIN) {
            val prefs = WidgetHubPrefs.prefs(context)
            val angle = prefs.getFloat(WidgetHubPrefs.KEY_FIDGET_ANGLE, 0f)
            prefs.edit {
                putFloat(WidgetHubPrefs.KEY_FIDGET_ANGLE, (angle + 120f) % 360f)
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_SPIN = "com.widgethub.app.nothing.FIDGET_SPIN"

        fun refresh(context: Context) {
            val angle = WidgetHubPrefs.prefs(context)
                .getFloat(WidgetHubPrefs.KEY_FIDGET_ANGLE, 0f)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_fidget)
            val bitmap = WidgetUtils.drawFidget(context, 512, angle)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_SPIN, 303, NothingFidgetWidget::class.java,
                ),
            )
            WidgetUtils.updateAll(context, NothingFidgetWidget::class.java, views)
        }
    }
}
