package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.MusicPlaybackService
import com.widgethub.app.R

/**
 * 9. Music Player — 4×1. Title / artist, progress bar, prev / play / next
 * and a STOP button. Plays songs from MediaStore. If the phone has no
 * songs, the widget says so honestly instead of showing a blank player.
 *
 * STOP is a real stop (ACTION_STOP): it releases the player, removes the
 * notification, stops the service and resets the widget to "Tap play to
 * start" — the song does NOT auto-play again afterwards. (Before this fix
 * there was no Stop button anywhere, so music could never be turned off.)
 *
 * When the user picks "Spotify / YT Music" as the music source (needs
 * notification access), the same buttons drive the external session
 * instead — see MusicWidgetActions.
 */
class MusicWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (MusicWidgetActions.handleExternal(context, intent.action)) return
        super.onReceive(context, intent)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            val state = WidgetUtils.musicUiState(context)

            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setProgressBar(R.id.music_progress, 100, state.progress, false)
            views.setTextViewText(R.id.music_time, state.positionText)
            views.setTextColor(R.id.song_title, WidgetUtils.inkColor())
            views.setTextColor(R.id.song_artist, WidgetUtils.inkSecondary())
            views.setTextColor(R.id.music_time, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.song_title, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 14f),
            )
            views.setTextViewTextSize(
                R.id.song_artist, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            )
            val cls = MusicWidget::class.java
            views.setOnClickPendingIntent(
                R.id.btn_prev,
                WidgetUtils.musicButtonIntent(
                    context, MusicPlaybackService.ACTION_PREV,
                    MusicWidgetActions.EXT_PREV, 201, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_play_pause,
                WidgetUtils.musicButtonIntent(
                    context, MusicPlaybackService.ACTION_PLAY_PAUSE,
                    MusicWidgetActions.EXT_PLAY_PAUSE, 202, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_next,
                WidgetUtils.musicButtonIntent(
                    context, MusicPlaybackService.ACTION_NEXT,
                    MusicWidgetActions.EXT_NEXT, 203, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_stop,
                WidgetUtils.musicButtonIntent(
                    context, MusicPlaybackService.ACTION_STOP,
                    MusicWidgetActions.EXT_STOP, 204, cls,
                ),
            )
            // Tapping the song text opens the Music tab in the app.
            views.setOnClickPendingIntent(
                R.id.song_text_area,
                WidgetUtils.openAppTabPendingIntent(context, "music"),
            )
            WidgetUtils.updateAll(context, MusicWidget::class.java, views)
        }
    }
}
