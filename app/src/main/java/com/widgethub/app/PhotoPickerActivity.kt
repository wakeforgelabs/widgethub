package com.widgethub.app

import androidx.activity.ComponentActivity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.widgethub.app.widgets.PhotoFrameWidget

/**
 * v2.1: transparent photo picker for the Photo Frame widget — the
 * "choose" Jeetu asked for: tap the frame, pick an image, the frame
 * shows it. Opens the system photo picker immediately on launch, with
 * no screen of its own, and finishes either way.
 *
 * The picked Uri is saved per widget (KEY_PHOTO_FRAME_URI_<id>) with
 * a persistable Uri permission, so the frame keeps showing it after a
 * reboot. If the photo is later deleted or the permission is lost,
 * the frame falls back to the newest gallery photo instead of going
 * blank. A cancelled pick just closes.
 */
class PhotoPickerActivity : ComponentActivity() {

    private val pickPhoto = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val widgetId = intent.getIntExtra(
            EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (uri != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            } catch (_: Exception) {
                // The picker Uri may not grant persistable access on
                // some devices — the frame still shows the photo until
                // the Uri stops resolving, then falls back.
            }
            WidgetHubPrefs.setPhotoFrameUri(this, widgetId, uri.toString())
            PhotoFrameWidget.refreshOne(this, widgetId)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pickPhoto.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
    }

    companion object {
        const val EXTRA_APPWIDGET_ID = "appwidget_id"
    }
}
