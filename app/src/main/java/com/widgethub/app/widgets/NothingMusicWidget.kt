package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.MusicPlaybackService
import com.widgethub.app.R

/**
 * Nothing 6. Music — 2×2. Black face with a dark screen strip showing the
 * current song in dot text, a dot grid, one big red round play/pause
 * button — and a small white stop square (bottom-left) that really stops
 * the music. Same songs as the normal Music widget (MediaStore), or the
 * active external session when that source is picked.
 */
class NothingMusicWidget : AppWidgetProvider() {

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
            val state = WidgetUtils.musicUiState(context)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_music)
            val bitmap = WidgetUtils.drawNothingMusic(context, 512, 512, state.title)
            views.setImageViewBitmap(R.id.music_face, bitmap)
            views.setImageViewResource(
                R.id.btn_nothing_play,
                if (state.isPlaying) R.drawable.ic_pause_white
                else R.drawable.ic_play_white,
            )
            val cls = NothingMusicWidget::class.java
            views.setOnClickPendingIntent(
                R.id.btn_nothing_play,
                WidgetUtils.musicButtonIntent(
                    context, MusicPlaybackService.ACTION_PLAY_PAUSE,
                    MusicWidgetActions.EXT_PLAY_PAUSE, 302, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_nothing_stop,
                WidgetUtils.musicButtonIntent(
                    context, MusicPlaybackService.ACTION_STOP,
                    MusicWidgetActions.EXT_STOP, 304, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.music_face,
                WidgetUtils.openAppTabPendingIntent(context, "music"),
            )
            WidgetUtils.updateAll(context, NothingMusicWidget::class.java, views)
        }
    }
}
