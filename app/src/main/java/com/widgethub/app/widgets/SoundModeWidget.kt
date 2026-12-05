package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R

/**
 * Tools 9. Sound Mode — 2×1. One tap cycles Ring → Vibrate → Silent →
 * Ring, for real (AudioManager.setRingerMode, MODIFY_AUDIO_SETTINGS).
 * The icon and label always show the phone's actual current mode.
 */
class SoundModeWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_CYCLE) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val next = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                else -> AudioManager.RINGER_MODE_NORMAL
            }
            try {
                audio.ringerMode = next
            } catch (_: SecurityException) {
                // Some devices block Silent without DND access — the widget
                // keeps showing the real (unchanged) mode.
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_CYCLE = "com.widgethub.app.tools.SOUND_CYCLE"

        fun refresh(context: Context) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val (label, icon) = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_VIBRATE -> "Vibrate" to R.drawable.ic_sound_vibrate
                AudioManager.RINGER_MODE_SILENT -> "Silent" to R.drawable.ic_sound_silent
                else -> "Ring" to R.drawable.ic_sound_ring
            }
            val views = RemoteViews(context.packageName, R.layout.widget_sound_mode)
            views.setImageViewResource(R.id.sound_icon, icon)
            // Raised glossy disc whose colour follows the real mode:
            // orange Ring, amber Vibrate, grey Silent.
            val discColor = when (audio.ringerMode) {
                AudioManager.RINGER_MODE_VIBRATE ->
                    android.graphics.Color.parseColor("#FFB300")
                AudioManager.RINGER_MODE_SILENT ->
                    android.graphics.Color.parseColor("#BDBDBD")
                else -> com.widgethub.app.WidgetHubPrefs.accent(context)
            }
            views.setImageViewBitmap(
                R.id.sound_disc,
                WidgetUtils.drawGlossyButton(256, discColor),
            )
            views.setTextViewText(R.id.sound_state, label)
            views.setTextColor(R.id.sound_state, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.sound_state, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_CYCLE, 450, SoundModeWidget::class.java,
                ),
            )
            WidgetUtils.updateAll(context, SoundModeWidget::class.java, views)
        }
    }
}
