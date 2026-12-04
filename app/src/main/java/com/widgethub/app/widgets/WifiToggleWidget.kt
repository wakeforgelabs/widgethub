package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.Build
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R

/**
 * Tools 5. Wi-Fi — 2×1. Shows the real Wi-Fi state (Off / On / Connected).
 * HONEST LIMIT: since Android 10 a normal app cannot switch Wi-Fi on or
 * off directly — so tapping opens the real Wi-Fi panel instead of a fake
 * toggle that does nothing. Never a dead button.
 */
class WifiToggleWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun state(context: Context): String {
            val wifi = context.applicationContext
                .getSystemService(Context.WIFI_SERVICE) as WifiManager
            if (!wifi.isWifiEnabled) return "Wi-Fi off"
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            return if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) {
                "Wi-Fi connected"
            } else {
                "Wi-Fi on"
            }
        }

        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_wifi)
            views.setTextViewText(R.id.wifi_state, state(context))
            views.setTextColor(R.id.wifi_state, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.wifi_state, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 14f),
            )
            val panelIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Intent(Settings.Panel.ACTION_WIFI)
            } else {
                Intent(Settings.ACTION_WIFI_SETTINGS)
            }
            val pending = PendingIntent.getActivity(
                context, 440, panelIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, WifiToggleWidget::class.java, views)
        }
    }
}
