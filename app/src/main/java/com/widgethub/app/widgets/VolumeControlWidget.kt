package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetUpdateScheduler

/**
 * Volume — 2x2. Real media (music) volume: the % and bar show the
 * phone's actual STREAM_MUSIC level, − / + really raise and lower it
 * (AudioManager.adjustStreamVolume), and tapping the body opens the
 * system volume panel (adjustVolume with ADJUST_SAME + FLAG_SHOW_UI).
 * Refreshed every minute by the tick so it stays true when the volume
 * changes outside the widget.
 */
class VolumeControlWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        when (intent.action) {
            ACTION_DOWN -> {
                audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_LOWER,
                    AudioManager.FLAG_SHOW_UI,
                )
                refresh(context)
                return
            }
            ACTION_UP -> {
                audio.adjustStreamVolume(
                    AudioManager.STREAM_MUSIC,
                    AudioManager.ADJUST_RAISE,
                    AudioManager.FLAG_SHOW_UI,
                )
                refresh(context)
                return
            }
            ACTION_SHOW -> {
                audio.adjustVolume(AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                return
            }
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_DOWN = "com.widgethub.app.tools.VOLUME_DOWN"
        const val ACTION_UP = "com.widgethub.app.tools.VOLUME_UP"
        const val ACTION_SHOW = "com.widgethub.app.tools.VOLUME_SHOW"

        fun refresh(context: Context) {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val current = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            val pct = (current * 100 / max).coerceIn(0, 100)
            val views = RemoteViews(context.packageName, R.layout.widget_volume)
            views.setTextViewText(R.id.volume_value, "$pct%")
            views.setTextColor(R.id.volume_value, WidgetUtils.inkColor())
            views.setTextViewTextSize(
                R.id.volume_value, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 22f),
            )
            views.setProgressBar(R.id.volume_bar, 100, pct, false)
            views.setOnClickPendingIntent(
                R.id.btn_volume_down,
                WidgetUtils.broadcastPendingIntent(context, ACTION_DOWN, 481, VolumeControlWidget::class.java),
            )
            views.setOnClickPendingIntent(
                R.id.btn_volume_up,
                WidgetUtils.broadcastPendingIntent(context, ACTION_UP, 482, VolumeControlWidget::class.java),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(context, ACTION_SHOW, 483, VolumeControlWidget::class.java),
            )
            WidgetUtils.updateAll(context, VolumeControlWidget::class.java, views)
        }
    }
}
