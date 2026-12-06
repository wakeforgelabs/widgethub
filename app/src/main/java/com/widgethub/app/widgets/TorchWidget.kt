package com.widgethub.app.widgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Tools 4. Torch — 2×1. One tap turns the flashlight on/off for real
 * (CameraManager.setTorchMode). Needs the CAMERA permission — if it is
 * not granted, tapping asks for it right there (transparent permission
 * trampoline). The icon shows the real on/off state.
 */
class TorchWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            toggle(context)
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "com.widgethub.app.tools.TORCH_TOGGLE"

        private fun flashCameraId(context: Context): String? {
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            return try {
                manager.cameraIdList.firstOrNull { id ->
                    manager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            } catch (_: Exception) {
                null
            }
        }

        fun isTorchOn(context: Context): Boolean =
            WidgetHubPrefs.prefs(context).getBoolean(WidgetHubPrefs.KEY_TORCH_ON, false)

        fun hasPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED

        /** Toggles the real torch. Returns false when the permission is missing. */
        fun toggle(context: Context): Boolean {
            if (!hasPermission(context)) return false
            val id = flashCameraId(context) ?: return false
            val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val next = !isTorchOn(context)
            return try {
                manager.setTorchMode(id, next)
                WidgetHubPrefs.prefs(context).edit {
                    putBoolean(WidgetHubPrefs.KEY_TORCH_ON, next)
                }
                true
            } catch (_: Exception) {
                false
            }
        }

        fun refresh(context: Context) {
            val on = isTorchOn(context)
            val views = RemoteViews(context.packageName, R.layout.widget_torch)
            views.setImageViewResource(
                R.id.torch_icon,
                if (on) R.drawable.ic_flashlight_on else R.drawable.ic_flashlight,
            )
            // Raised glossy disc behind the bolt: dark when ON (the orange
            // bolt pops on it), grey when OFF. The bolt icon itself is
            // orange when on, dark when off — so the disc must contrast
            // with it, not match it.
            views.setImageViewBitmap(
                R.id.torch_disc,
                WidgetUtils.drawGlossyButton(
                    256,
                    if (on) android.graphics.Color.parseColor("#222222")
                    else android.graphics.Color.parseColor("#BDBDBD"),
                ),
            )
            views.setTextViewText(
                R.id.torch_state,
                when {
                    !hasPermission(context) -> "Tap to allow"
                    on -> "Torch ON"
                    else -> "Torch OFF"
                },
            )
            views.setTextColor(R.id.torch_state, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.torch_state, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            if (hasPermission(context)) {
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.broadcastPendingIntent(
                        context, ACTION_TOGGLE, 430, TorchWidget::class.java,
                    ),
                )
            } else {
                // No permission yet — tapping asks for it right here
                // (transparent permission trampoline), instead of opening
                // the app's Settings tab where the toggle was buried.
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.permissionRequestPendingIntent(
                        context, android.Manifest.permission.CAMERA, 431,
                    ),
                )
            }
            WidgetUtils.updateAll(context, TorchWidget::class.java, views)
        }
    }
}
