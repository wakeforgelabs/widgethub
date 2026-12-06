package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import android.widget.RemoteViews
import com.widgethub.app.R

/** Tools 11. Quick Shortcuts — 4×1. Camera, Gallery, Settings and the
 *  Clock app, one tap each. Every button is a real system intent — if an
 *  app for it is missing, that button simply does nothing (no fake page). */
class ShortcutsWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        private fun activityIntent(context: Context, intent: Intent, code: Int): PendingIntent =
            PendingIntent.getActivity(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_shortcuts)
            views.setOnClickPendingIntent(
                R.id.shortcut_camera,
                activityIntent(
                    context,
                    Intent(MediaStore.ACTION_IMAGE_CAPTURE), 461,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.shortcut_gallery,
                activityIntent(
                    context,
                    Intent(Intent.ACTION_MAIN)
                        .addCategory(Intent.CATEGORY_APP_GALLERY), 462,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.shortcut_settings,
                activityIntent(context, Intent(Settings.ACTION_SETTINGS), 463),
            )
            // v2.0: via the shared helper — it checks the alarm app
            // resolves (now visible through the manifest queries block)
            // and falls back to WidgetHub only when the phone genuinely
            // has no alarm app, instead of a dead tap.
            views.setOnClickPendingIntent(
                R.id.shortcut_clock,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, ShortcutsWidget::class.java, views)
        }
    }
}
