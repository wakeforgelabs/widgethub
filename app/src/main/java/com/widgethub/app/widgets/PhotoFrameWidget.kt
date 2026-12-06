package com.widgethub.app.widgets

import android.app.PendingIntent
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
 * widget says so and tapping asks for it right there (transparent
 * permission trampoline); if the gallery is genuinely empty, tapping
 * opens the camera so a photo can be added. Never a stock photo, never
 * a blank frame.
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
            val granted = WidgetUtils.hasPhotoPermission(context)
            val count = if (granted) WidgetUtils.galleryPhotoCount(context) else 0
            val views = RemoteViews(context.packageName, R.layout.widget_photo_frame)
            if (!granted) {
                // Permission missing (e.g. added from the launcher picker,
                // so the app's permission-first Add flow never ran): say so
                // and let the tap ask for it right here, instead of opening
                // the app's Settings tab where the toggle was buried.
                views.setViewVisibility(R.id.photo_image, View.GONE)
                views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.photo_empty,
                    context.getString(R.string.photo_empty_need_permission),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.permissionRequestPendingIntent(
                        context, WidgetUtils.photoPermission(), 480,
                    ),
                )
            } else if (count == 0) {
                // Permission granted but the gallery is genuinely empty:
                // different message, and the tap opens the camera so a
                // photo can actually be added.
                views.setViewVisibility(R.id.photo_image, View.GONE)
                views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.photo_empty,
                    context.getString(R.string.photo_empty_no_photos),
                )
                val cameraIntent = Intent(
                    android.provider.MediaStore.ACTION_IMAGE_CAPTURE,
                ).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context, 481, cameraIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            } else {
                val index = p.getInt(WidgetHubPrefs.KEY_PHOTO_INDEX, 0) % count
                val photo = WidgetUtils.loadGalleryPhoto(context, index, 512)
                if (photo != null) {
                    views.setImageViewBitmap(R.id.photo_image, photo)
                    views.setViewVisibility(R.id.photo_image, View.VISIBLE)
                    views.setViewVisibility(R.id.photo_empty, View.GONE)
                } else {
                    // Photo could not be decoded (rare) — say so, and the
                    // tap still cycles to the next photo.
                    views.setViewVisibility(R.id.photo_image, View.GONE)
                    views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                    views.setTextViewText(
                        R.id.photo_empty,
                        context.getString(R.string.photo_load_failed),
                    )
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
