package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.widgethub.app.PhotoPickerActivity
import com.widgethub.app.R

/**
 * WidgetHub's own 4. Photo Frame — 2×2. Your own photos on the home
 * screen.
 *
 * Flow (Jeetu, 2026-12-10 — "pahle photo select kro usko local store
 * kr lo fir show kro"): tap the frame -> the system photo picker
 * opens -> the picked photo is stored as a LOCAL file
 * (photo_frame_<widgetId>.jpg) -> the frame shows exactly that file.
 * The frame shows ONLY the photo the user picked. When nothing is
 * picked yet it says "Tap to choose a photo" — it never shows the
 * newest gallery photo or any other photo in its place, so it can
 * never show the wrong photo.
 *
 * The tap opens the picker directly: the system photo picker needs
 * no photo permission, so there is no permission gate in the way.
 * The local file survives reboots and permission changes.
 */
class PhotoFrameWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        WidgetUtils.safeRefresh("photo-frame") { refresh(context) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT) {
            // The cycle broadcast is gone — the tap opens the picker
            // now. An old PendingIntent from before the update still
            // fires ACTION_NEXT; refresh so it never silently does
            // nothing.
            WidgetUtils.safeRefresh("photo-frame-next") { refresh(context) }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_NEXT = "com.widgethub.app.tools.PHOTO_NEXT"

        /** Open the photo picker for one widget instance. */
        fun openPicker(context: Context, appWidgetId: Int) {
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
            try {
                context.startActivity(
                    Intent(context, PhotoPickerActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        putExtra(PhotoPickerActivity.EXTRA_APPWIDGET_ID, appWidgetId)
                    },
                )
            } catch (_: Exception) {
                // Picker could not open — the frame keeps its photo.
            }
        }

        /** Tap action for one frame: opens the picker directly. The
         *  request code carries the widget id so each frame gets its
         *  own PendingIntent. */
        private fun pickerPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, PhotoPickerActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                data = Uri.parse("widgethub://photo/$appWidgetId")
                putExtra(PhotoPickerActivity.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            return PendingIntent.getActivity(
                context, 482 + appWidgetId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        /** Refresh ONE instance — each frame keeps its own chosen photo. */
        fun refreshOne(context: Context, appWidgetId: Int) {
            WidgetUtils.safeRefresh("photo-frame-one") {
                WidgetUtils.updateOne(
                    context, PhotoFrameWidget::class.java, appWidgetId,
                    viewsFor(context, appWidgetId),
                )
            }
        }

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, PhotoFrameWidget::class.java),
            )
            ids.forEach { refreshOne(context, it) }
        }

        private fun viewsFor(context: Context, appWidgetId: Int): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_photo_frame)
            // 1. The user's chosen photo (local file) — the only photo
            // this frame ever shows.
            val chosen = WidgetUtils.loadChosenPhoto(context, appWidgetId, 512)
            if (chosen != null) {
                views.setImageViewBitmap(R.id.photo_image, chosen)
                views.setViewVisibility(R.id.photo_image, View.VISIBLE)
                views.setViewVisibility(R.id.photo_empty, View.GONE)
            } else {
                // 2. Nothing chosen yet (or the stored copy was lost):
                // invite a tap. The tap opens the picker directly — no
                // permission gate, and no other photo is ever shown.
                views.setViewVisibility(R.id.photo_image, View.GONE)
                views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.photo_empty,
                    context.getString(R.string.photo_empty_tap_to_choose),
                )
            }
            views.setOnClickPendingIntent(
                R.id.widget_root, pickerPendingIntent(context, appWidgetId),
            )
            return views
        }
    }
}
