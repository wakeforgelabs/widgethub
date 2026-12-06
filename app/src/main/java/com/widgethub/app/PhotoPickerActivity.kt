package com.widgethub.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.widgethub.app.widgets.PhotoFrameWidget
import com.widgethub.app.widgets.WidgetUtils
import java.io.File
import java.io.FileOutputStream

/**
 * Transparent photo picker for the Photo Frame widget.
 * Copies the picked image to app-private filesDir so it never loses
 * URI permissions after the picker closes or across reboots.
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
                // Local copy below handles non-persistable URIs.
            }
            val cropped = WidgetUtils.loadGalleryPhotoUri(this, uri, 512)
            if (cropped != null) {
                runCatching {
                    val outFile = File(filesDir, "photo_frame_$widgetId.jpg")
                    FileOutputStream(outFile).use { fos ->
                        cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                }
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
