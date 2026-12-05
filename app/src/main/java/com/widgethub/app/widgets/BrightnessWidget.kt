package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Tools 10. Brightness — 2×1. Shows the real screen brightness % with
 * − / + buttons (steps of 10%). Writing brightness needs the "modify
 * system settings" permission — if it is not granted, tapping opens that
 * system page instead of pretending to work. Never a fake slider:
 * RemoteViews cannot host a working SeekBar, so buttons are the honest
 * control a widget can offer.
 */
class BrightnessWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_DOWN, ACTION_UP -> {
                if (!Settings.System.canWrite(context)) {
                    openWriteSettings(context)
                    return
                }
                val resolver = context.contentResolver
                val current = Settings.System.getInt(
                    resolver, Settings.System.SCREEN_BRIGHTNESS, 128,
                )
                val step = 26
                val next = when (intent.action) {
                    ACTION_DOWN -> (current - step).coerceAtLeast(10)
                    else -> (current + step).coerceAtMost(255)
                }
                Settings.System.putInt(
                    resolver, Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
                )
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, next)
                refresh(context)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_DOWN = "com.widgethub.app.tools.BRIGHT_DOWN"
        const val ACTION_UP = "com.widgethub.app.tools.BRIGHT_UP"

        private fun openWriteSettings(context: Context) {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:" + context.packageName)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }

        fun refresh(context: Context) {
            val value = Settings.System.getInt(
                context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128,
            )
            val percent = (value * 100 / 255).coerceIn(0, 100)
            val views = RemoteViews(context.packageName, R.layout.widget_brightness)
            // Raised glossy disc behind the sun: orange when the widget
            // can write brightness, grey when it still needs permission.
            views.setImageViewBitmap(
                R.id.brightness_disc,
                WidgetUtils.drawGlossyButton(
                    256,
                    if (Settings.System.canWrite(context)) {
                        WidgetHubPrefs.accent(context)
                    } else {
                        android.graphics.Color.parseColor("#BDBDBD")
                    },
                ),
            )
            views.setTextViewText(R.id.brightness_value, "$percent%")
            views.setTextColor(R.id.brightness_value, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.brightness_value, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 18f),
            )
            views.setProgressBar(R.id.brightness_bar, 100, percent, false)
            views.setTextViewText(
                R.id.brightness_hint,
                if (Settings.System.canWrite(context)) "Screen brightness" else "Tap to allow",
            )
            val cls = BrightnessWidget::class.java
            views.setOnClickPendingIntent(
                R.id.btn_brightness_down,
                WidgetUtils.broadcastPendingIntent(context, ACTION_DOWN, 451, cls),
            )
            views.setOnClickPendingIntent(
                R.id.btn_brightness_up,
                WidgetUtils.broadcastPendingIntent(context, ACTION_UP, 452, cls),
            )
            if (!Settings.System.canWrite(context)) {
                val settingsIntent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                    data = Uri.parse("package:" + context.packageName)
                }
                val pending = PendingIntent.getActivity(
                    context, 453, settingsIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.brightness_value, pending)
            }
            WidgetUtils.updateAll(context, BrightnessWidget::class.java, views)
        }
    }
}
