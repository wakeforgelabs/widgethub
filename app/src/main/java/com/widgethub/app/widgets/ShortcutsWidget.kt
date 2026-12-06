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
 *  Clock app, one tap each. */
class ShortcutsWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetUtils.safeRefresh("ShortcutsWidget") { refresh(context) }
    }

    companion object {
        private fun activityIntent(context: Context, intent: Intent, code: Int): PendingIntent {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context, code, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun resolveFirst(context: Context, vararg candidates: Intent): Intent {
            val pm = context.packageManager
            for (candidate in candidates) {
                if (pm.resolveActivity(candidate, 0) != null) return candidate
            }
            return candidates.last()
        }

        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_shortcuts)

            val cameraIntent = resolveFirst(
                context,
                Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
                Intent(MediaStore.ACTION_IMAGE_CAPTURE),
            )
            views.setOnClickPendingIntent(
                R.id.shortcut_camera,
                activityIntent(context, cameraIntent, 461),
            )

            val galleryIntent = resolveFirst(
                context,
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY),
                Intent(Intent.ACTION_VIEW).setType("image/*"),
            )
            views.setOnClickPendingIntent(
                R.id.shortcut_gallery,
                activityIntent(context, galleryIntent, 462),
            )

            views.setOnClickPendingIntent(
                R.id.shortcut_settings,
                activityIntent(context, Intent(Settings.ACTION_SETTINGS), 463),
            )

            views.setOnClickPendingIntent(
                R.id.shortcut_clock,
                WidgetUtils.openAlarmAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, ShortcutsWidget::class.java, views)
        }
    }
}
