package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

class GlassBarMusicWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (MusicWidgetActions.handleExternal(context, intent.action)) return
        super.onReceive(context, intent)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_music_glass_bar)
            val state = WidgetUtils.musicUiState(context)
            val accent = WidgetHubPrefs.accent(context)
            val thumb = state.art?.let { WidgetUtils.centerCrop(it, 112, 112) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 112, 112, accent)
            views.setImageViewBitmap(R.id.album_art, thumb)
            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setProgressBar(R.id.music_progress, 100, state.progress, false)
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            )
            val cls = GlassBarMusicWidget::class.java
            views.setOnClickPendingIntent(R.id.btn_prev, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_PREV, 261, cls))
            views.setOnClickPendingIntent(R.id.btn_play_pause, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_PLAY_PAUSE, 262, cls))
            views.setOnClickPendingIntent(R.id.btn_next, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_NEXT, 263, cls))
            views.setOnClickPendingIntent(R.id.widget_root, WidgetUtils.openMusicAppPendingIntent(context, 264))
            WidgetUtils.updateAll(context, cls, views)
        }
    }
}
