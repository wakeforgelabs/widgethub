package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * 9. Music Player — 4×1. Richer than before: a 56dp album-art thumbnail
 * on the left, title / artist, progress bar, prev / play / next and a
 * STOP button.
 *
 * External-only (v1.2): it controls whatever is ALREADY playing in
 * another app via notification access (MediaControlService) — see
 * MusicWidgetActions. When nothing is playing anywhere, the widget shows
 * "Tap to open your music app" / "Nothing playing right now" and tapping
 * it opens the phone's local music app so the song plays from there.
 * WidgetHub plays nothing itself any more.
 *
 * STOP is a real stop (EXT_STOP): it stops the external session's
 * playback and resets the widget to the empty state — the song does NOT
 * auto-play again afterwards.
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
            val accent = WidgetHubPrefs.accent(context)

            // 56dp thumbnail: real album art (centre-cropped) or the
            // accent placeholder — never blank.
            val thumb = state.art?.let { WidgetUtils.centerCrop(it, 112, 112) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 112, 112, accent)
            views.setImageViewBitmap(R.id.album_art, thumb)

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
                    context, MusicWidgetActions.EXT_PREV, 201, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_play_pause,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_PLAY_PAUSE, 202, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_next,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_NEXT, 203, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_stop,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_STOP, 204, cls,
                ),
            )
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, it opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 209),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, MusicWidget::class.java, views)
        }
    }
}
