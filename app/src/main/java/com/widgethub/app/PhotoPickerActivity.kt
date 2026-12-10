package com.widgethub.app

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.widgethub.app.widgets.PhotoFrameWidget
import com.widgethub.app.widgets.WidgetUtils
import java.io.File
import java.io.FileOutputStream

/**
 * Transparent photo picker for the Photo Frame widget.
 *
 * Flow (Jeetu, 2026-12-10 — "pahle photo select kro usko local store
 * kr lo fir show kro"): the user picks one photo, the picker stores
 * it as a LOCAL file (photo_frame_<widgetId>.jpg in app-private
 * filesDir) and verifies that file, and only then does the frame show
 * it. The local file is the only thing the frame trusts — the saved
 * Uri is just a backup, because a photo-picker Uri grant dies with
 * this activity and cannot be relied on after a reboot. If the local
 * copy cannot be stored, nothing is saved and the frame keeps its
 * "tap to choose" state instead of silently showing some other photo.
 */
class PhotoPickerActivity : ComponentActivity() {

    private val pickPhoto = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val widgetId = intent.getIntExtra(
            EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (uri != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            // 1. Select (done by the picker) -> 2. store locally and
            // verify -> 3. only then let the frame show it.
            val stored = storePickedPhoto(this, widgetId, uri)
            if (stored) {
                WidgetHubPrefs.setPhotoFrameUri(this, widgetId, uri.toString())
            } else {
                // Do NOT keep a dead Uri: the frame would try it, fail,
                // and fall back to some other photo. Leave the frame on
                // its "tap to choose" state instead.
                WidgetHubPrefs.setPhotoFrameUri(this, widgetId, null)
                Log.w(TAG, "Photo Frame $widgetId: picked photo could not be stored locally")
            }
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
        private const val TAG = "PhotoPicker"

        /**
         * Store the picked photo as the widget's local file and verify
         * it. First try: decode to a bitmap and save as JPEG (keeps the
         * file small). If decoding fails, copy the raw bytes — the frame
         * decodes the file on every refresh, so a valid image file is
         * enough. Returns true only when the file exists, is non-empty
         * and decodes back to a real image.
         */
        private fun storePickedPhoto(context: Context, widgetId: Int, uri: Uri): Boolean {
            val outFile = File(context.filesDir, "photo_frame_$widgetId.jpg")
            // Decode path.
            try {
                val cropped = WidgetUtils.loadGalleryPhotoUri(context, uri, 1024)
                if (cropped != null) {
                    FileOutputStream(outFile).use { fos ->
                        cropped.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                    if (verifyPhotoFile(outFile)) return true
                    outFile.delete()
                }
            } catch (_: Exception) {
                outFile.delete()
            }
            // Raw-copy path (no decode needed).
            try {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(outFile).use { output -> input.copyTo(output) }
                }
                if (verifyPhotoFile(outFile)) return true
                outFile.delete()
            } catch (_: Exception) {
                outFile.delete()
            }
            return false
        }

        /** The file is a real image only when it decodes with size. */
        private fun verifyPhotoFile(file: File): Boolean {
            if (!file.isFile || file.length() <= 0) return false
            return try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                opts.outWidth > 0 && opts.outHeight > 0
            } catch (_: Exception) {
                false
            }
        }
    }
}
