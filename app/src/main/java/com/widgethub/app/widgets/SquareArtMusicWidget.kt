package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

class SquareArtMusicWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (MusicWidgetActions.handleExternal(context, intent.action)) return
        super.onReceive(context, intent)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_music_square_art)
            val state = WidgetUtils.musicUiState(context)
            val accent = WidgetHubPrefs.accent(context)
            val thumb = state.art?.let { WidgetUtils.centerCrop(it, 320, 320) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 320, 320, accent)
            views.setImageViewBitmap(R.id.album_art, thumb)
            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            )
            val cls = SquareArtMusicWidget::class.java
            views.setOnClickPendingIntent(R.id.btn_play_pause, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_PLAY_PAUSE, 251, cls))
            views.setOnClickPendingIntent(R.id.btn_next, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_NEXT, 252, cls))
            views.setOnClickPendingIntent(R.id.widget_root, WidgetUtils.openMusicAppPendingIntent(context, 253))
            WidgetUtils.updateAll(context, cls, views)
        }
    }
}
