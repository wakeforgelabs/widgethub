package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * WidgetHub's own 4. Photo Frame — 2×2. Your own photos on the home
 * screen: the newest photo from the gallery, centre-cropped. Tap cycles
 * to the next photo. Needs photo access — if it is not granted, the
 * widget says so and tapping opens Settings, where the permission can be
 * allowed. Never a stock photo, never a blank frame.
 */
class PhotoFrameWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT) {
            val p = WidgetHubPrefs.prefs(context)
            val count = WidgetUtils.galleryPhotoCount(context)
            if (count > 0) {
                val next = (p.getInt(WidgetHubPrefs.KEY_PHOTO_INDEX, 0) + 1) % count
                p.edit { putInt(WidgetHubPrefs.KEY_PHOTO_INDEX, next) }
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_NEXT = "com.widgethub.app.tools.PHOTO_NEXT"

        fun refresh(context: Context) {
            val p = WidgetHubPrefs.prefs(context)
            val count = WidgetUtils.galleryPhotoCount(context)
            val views = RemoteViews(context.packageName, R.layout.widget_photo_frame)
            if (count == 0) {
                views.setViewVisibility(R.id.photo_image, View.GONE)
                views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.openAppTabPendingIntent(context, "settings"),
                )
            } else {
                val index = p.getInt(WidgetHubPrefs.KEY_PHOTO_INDEX, 0) % count
                val photo = WidgetUtils.loadGalleryPhoto(context, index, 512)
                if (photo != null) {
                    views.setImageViewBitmap(R.id.photo_image, photo)
                    views.setViewVisibility(R.id.photo_image, View.VISIBLE)
                    views.setViewVisibility(R.id.photo_empty, View.GONE)
                } else {
                    views.setViewVisibility(R.id.photo_image, View.GONE)
                    views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                }
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.broadcastPendingIntent(
                        context, ACTION_NEXT, 470, PhotoFrameWidget::class.java,
                    ),
                )
            }
            WidgetUtils.updateAll(context, PhotoFrameWidget::class.java, views)
        }
    }
}
