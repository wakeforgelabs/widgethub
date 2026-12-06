package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R

/**
 * Music 11. YT Music style — 4×2. Big thumbnail banner, song + artist,
 * progress, prev / BIG play-pause / next / stop. Red (#FF0000) accent.
 * STYLE ONLY — same honest limit as the Spotify-style widget: it controls
 * whatever is ALREADY playing in another app via notification access
 * (MediaControlService); it is not the YouTube Music app and cannot
 * browse its library. When nothing is playing, tapping the widget opens
 * the phone's local music app. WidgetHub plays nothing itself any more.
 */
class YtMusicWidget : AppWidgetProvider() {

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
        private val RED = Color.parseColor("#FF0000")

        fun refresh(context: Context) {
            val state = WidgetUtils.musicUiState(context)
            val views = RemoteViews(context.packageName, R.layout.widget_music_yt)
            val art = state.art?.let { WidgetUtils.centerCrop(it, 512, 220) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 512, 220, RED)
            views.setImageViewBitmap(R.id.banner_art, art)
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
                if (state.isPlaying) R.drawable.ic_pause_white else R.drawable.ic_play_white,
            )
            SpotifyMusicWidget.wireButtons(context, views, YtMusicWidget::class.java, 221)
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, the title opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 229),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_title,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, YtMusicWidget::class.java, views)
        }
    }
}
