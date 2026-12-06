package com.widgethub.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.widgets.PhotoFrameWidget
import com.widgethub.app.widgets.WidgetUtils

/**
 * Transparent permission trampoline for widget taps. A home-screen widget
 * cannot request a runtime permission directly — only an activity can —
 * so a permission-gated widget (Photo Frame, Torch, Today's Schedule,
 * Bluetooth) opens this invisible activity instead of the app's Settings
 * tab, where the toggle was buried. The activity asks for the one
 * permission in EXTRA_PERMISSION, refreshes every widget with the result,
 * and finishes without ever showing a screen.
 *
 * Permanently denied ("Don't ask again", or denied twice in the app's
 * own Add flow — Android then auto-denies permanently): the runtime
 * dialog would never appear, so a plain request would silently do
 * nothing and the widget would look dead. In that case the activity
 * opens the system app-details page instead AND STAYS ALIVE for the
 * return (awaitingSettings): when the user comes back, the widgets are
 * refreshed if the permission was granted there, and the activity
 * closes either way. That "tap does nothing" trap is exactly what the
 * Photo Frame widget hit in v1.9 — the permission had been denied in
 * the Add flow, so the trampoline's request silently no-op'd.
 */
class PermissionRequestActivity : Activity() {

    /** True while the user is on the app-details page we opened. */
    private var awaitingSettings = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val permission = intent.getStringExtra(EXTRA_PERMISSION)
        if (permission.isNullOrEmpty()) {
            finish()
            return
        }
        if (ContextCompat.checkSelfPermission(this, permission) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            // v2.1: partial photo access also lands here — in partial
            // mode checkSelfPermission returns GRANTED, so a partial
            // grant is NOT treated as denied (the picker opens).
            afterGrant()
            finish()
            return
        }
        val askedKey = WidgetHubPrefs.KEY_PERMISSION_ASKED_PREFIX + permission
        val askedBefore = WidgetHubPrefs.prefs(this).getBoolean(askedKey, false)
        if (askedBefore &&
            !ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
        ) {
            // Permanently denied: the dialog would never appear.
            openAppDetails()
            awaitingSettings = true
            return
        }
        WidgetHubPrefs.prefs(this).edit { putBoolean(askedKey, true) }
        ActivityCompat.requestPermissions(this, arrayOf(permission), REQUEST_CODE)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        val permission = intent.getStringExtra(EXTRA_PERMISSION) ?: run {
            finish()
            return
        }
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            afterGrant()
            finish()
            return
        }
        // Denied. If the system will not show the dialog again, a second
        // request would silently do nothing — open the app-details page
        // instead and wait for the user to come back (see onResume).
        if (!ActivityCompat.shouldShowRequestPermissionRationale(this, permission)) {
            openAppDetails()
            awaitingSettings = true
            return
        }
        WidgetUtils.refreshAll(this)
        finish()
    }

    override fun onResume() {
        super.onResume()
        if (!awaitingSettings) return
        awaitingSettings = false
        // Back from the app-details page: refresh if the permission was
        // granted there, then close either way — no loop, no nagging.
        // The picker only opens when the permission really is granted
        // now (the user may have just pressed Back in Settings).
        val permission = intent.getStringExtra(EXTRA_PERMISSION)
        val granted = permission != null &&
            ContextCompat.checkSelfPermission(this, permission) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) {
            afterGrant()
        } else {
            WidgetUtils.refreshAll(this)
        }
        finish()
    }

    /** v2.1: what to do once the permission is granted. The Photo
     *  Frame's tap asked for the permission first and then wants the
     *  picker — without this the user would have to tap the frame a
     *  second time. Anything else just refreshes the widgets. */
    private fun afterGrant() {
        WidgetUtils.refreshAll(this)
        if (intent.getStringExtra(EXTRA_AFTER_GRANT) == AFTER_GRANT_PHOTO_PICKER) {
            val widgetId = intent.getIntExtra(
                EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            PhotoFrameWidget.openPicker(this, widgetId)
        }
    }

    private fun openAppDetails() {
        val settingsIntent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            startActivity(settingsIntent)
        } catch (_: Exception) {
            finish()
        }
    }

    companion object {
        const val EXTRA_PERMISSION = "permission"
        /** v2.1: what to do once the permission is granted. */
        const val EXTRA_AFTER_GRANT = "after_grant"
        /** After-grant action: open the Photo Frame picker. */
        const val AFTER_GRANT_PHOTO_PICKER = "photo_picker"
        /** The widget instance the after-grant action is for. */
        const val EXTRA_APPWIDGET_ID = "appwidget_id"
        private const val REQUEST_CODE = 1001
    }
}
