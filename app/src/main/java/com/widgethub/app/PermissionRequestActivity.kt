package com.widgethub.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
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
 * Permanently denied ("Don't ask again"): the runtime dialog would never
 * appear, so it goes straight to the system app-details page, where the
 * permission can still be switched on. Coming back from that page the
 * widgets self-heal on their 30-minute update (or the next app open).
 */
class PermissionRequestActivity : Activity() {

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
            WidgetUtils.refreshAll(this)
            finish()
            return
        }
        val askedKey = WidgetHubPrefs.KEY_PERMISSION_ASKED_PREFIX + permission
        val askedBefore = WidgetHubPrefs.prefs(this).getBoolean(askedKey, false)
        if (askedBefore &&
            !ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null),
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            startActivity(settingsIntent)
            finish()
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
        WidgetUtils.refreshAll(this)
        finish()
    }

    companion object {
        const val EXTRA_PERMISSION = "permission"
        private const val REQUEST_CODE = 1001
    }
}
