package com.widgethub.app.widgets

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Tools 6. Bluetooth — 2×1. Shows the real Bluetooth state (On / Off).
 * HONEST LIMIT: since Android 13 a normal app cannot switch Bluetooth on
 * or off directly — so tapping opens the real Bluetooth panel instead of
 * a fake toggle. The state read needs BLUETOOTH_CONNECT on Android 12+;
 * without it the widget says so instead of guessing.
 */
class BluetoothToggleWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun state(context: Context): String {
            return try {
                val adapter = BluetoothAdapter.getDefaultAdapter()
                    ?: return "No Bluetooth"
                if (adapter.isEnabled) "Bluetooth on" else "Bluetooth off"
            } catch (_: SecurityException) {
                "Tap to allow"
            }
        }

        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_bluetooth)
            val stateText = state(context)
            views.setTextViewText(R.id.bt_state, stateText)
            views.setTextColor(R.id.bt_state, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.bt_state, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            // Raised glossy disc: orange when Bluetooth is on, grey when
            // off (or unknown — "Tap to allow" / "No Bluetooth").
            val on = stateText == "Bluetooth on"
            views.setImageViewBitmap(
                R.id.bt_disc,
                WidgetUtils.drawGlossyButton(
                    256,
                    if (on) WidgetHubPrefs.accent(context)
                    else android.graphics.Color.parseColor("#BDBDBD"),
                ),
            )
            // Tap target: without BLUETOOTH_CONNECT (Android 12+) the
            // state read throws and shows "Tap to allow" — tapping asks
            // for the permission right here; otherwise tapping opens the
            // real Bluetooth settings (Android 13+ cannot toggle BT
            // directly, so there is no fake toggle).
            val pending = if (stateText == "Tap to allow" &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            ) {
                WidgetUtils.permissionRequestPendingIntent(
                    context, Manifest.permission.BLUETOOTH_CONNECT, 442,
                )
            } else {
                // NOTE: Settings.Panel has NO ACTION_BLUETOOTH (only WIFI,
                // NFC, VOLUME, INTERNET_CONNECTIVITY) — using it fails
                // compilation. The Bluetooth settings screen is the
                // correct target on all API levels.
                val panelIntent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                PendingIntent.getActivity(
                    context, 441, panelIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            }
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, BluetoothToggleWidget::class.java, views)
        }
    }
}
