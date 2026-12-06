package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.widgethub.app.PermissionRequestActivity
import com.widgethub.app.PhotoPickerActivity
import com.widgethub.app.R

/**
 * WidgetHub's own 4. Photo Frame — 2×2. Your own photos on the home
 * screen. v2.1: TAP CHOOSES the photo — tapping the frame opens the
 * app's photo picker, the user picks one image, and that image is
 * what the frame shows (saved per widget, survives reboot). Before
 * v2.1 the tap only cycled to the next gallery photo, so there was
 * no way to pick which photo the frame shows.
 *
 * States, each with its own tap:
 *  - No photo permission: says so; tap asks for it (transparent
 *    permission trampoline) and then opens the picker.
 *  - Partial photo access (Android 14+ "Select photos") with nothing
 *    selected: says only some photos are visible; tap re-opens the
 *    photo selection instead of the camera.
 *  - Gallery genuinely empty: tap opens the camera so a photo can be
 *    added.
 *  - Chosen photo deleted or unreadable: falls back to the newest
 *    gallery photo, never a blank frame.
 *  - No choice yet: the newest gallery photo.
 * Never a stock photo, never a blank frame, never a crash.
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
            // v2.1: the cycle broadcast is gone — the tap opens the
            // picker now. An old PendingIntent from before the update
            // still fires ACTION_NEXT; refresh so it never silently
            // does nothing.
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

        /** Tap action for one frame: opens the picker directly (the
         *  permission was already granted when this state shows). The
         *  request code carries the widget id so each frame gets its
         *  own PendingIntent. */
        private fun pickerPendingIntent(context: Context, appWidgetId: Int): PendingIntent {
            val intent = Intent(context, PhotoPickerActivity::class.java).apply {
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
            val granted = WidgetUtils.hasPhotoPermission(context)
            val views = RemoteViews(context.packageName, R.layout.widget_photo_frame)
            if (!granted) {
                // Permission missing (e.g. added from the launcher picker,
                // so the app's permission-first Add flow never ran): say
                // so, and the tap asks for it first, then opens the
                // picker (after-grant action on the trampoline).
                views.setViewVisibility(R.id.photo_image, View.GONE)
                views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.photo_empty,
                    context.getString(R.string.photo_empty_need_permission),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.permissionRequestPendingIntent(
                        context, WidgetUtils.photoPermission(), 480 + appWidgetId,
                        PermissionRequestActivity.AFTER_GRANT_PHOTO_PICKER, appWidgetId,
                    ),
                )
                return views
            }
            // The photo the user chose for this frame.
            val chosen = WidgetUtils.loadChosenPhoto(context, appWidgetId, 512)
            if (chosen != null) {
                views.setImageViewBitmap(R.id.photo_image, chosen)
                views.setViewVisibility(R.id.photo_image, View.VISIBLE)
                views.setViewVisibility(R.id.photo_empty, View.GONE)
                views.setOnClickPendingIntent(
                    R.id.widget_root, pickerPendingIntent(context, appWidgetId),
                )
                return views
            }
            val count = WidgetUtils.galleryPhotoCount(context)
            if (count == 0) {
                if (WidgetUtils.isPartialPhotoAccess(context)) {
                    // Partial access with nothing selected (v2.1): the
                    // gallery query sees zero photos, but that does NOT
                    // mean the gallery is empty — the user only picked
                    // some photos. Different message, and the tap
                    // re-opens the photo selection instead of the camera.
                    views.setViewVisibility(R.id.photo_image, View.GONE)
                    views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                    views.setTextViewText(
                        R.id.photo_empty,
                        context.getString(R.string.photo_empty_partial),
                    )
                    views.setOnClickPendingIntent(
                        R.id.widget_root,
                        WidgetUtils.permissionRequestPendingIntent(
                            context, WidgetUtils.photoPermission(), 480 + appWidgetId,
                            PermissionRequestActivity.AFTER_GRANT_PHOTO_PICKER, appWidgetId,
                        ),
                    )
                    return views
                }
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
                return views
            }
            // No choice yet (or the chosen photo was deleted / became
            // unreadable): the newest gallery photo, never blank.
            val newest = WidgetUtils.loadGalleryPhoto(context, 0, 512)
            if (newest != null) {
                views.setImageViewBitmap(R.id.photo_image, newest)
                views.setViewVisibility(R.id.photo_image, View.VISIBLE)
                views.setViewVisibility(R.id.photo_empty, View.GONE)
            } else {
                views.setViewVisibility(R.id.photo_image, View.GONE)
                views.setViewVisibility(R.id.photo_empty, View.VISIBLE)
                views.setTextViewText(
                    R.id.photo_empty,
                    context.getString(R.string.photo_load_failed),
                )
            }
            views.setOnClickPendingIntent(
                R.id.widget_root, pickerPendingIntent(context, appWidgetId),
            )
            return views
        }
    }
}
