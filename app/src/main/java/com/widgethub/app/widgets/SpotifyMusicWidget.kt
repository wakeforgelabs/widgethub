package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Music 10. Spotify style — 4×2. Big album-art banner on top, song +
 * artist, progress bar, prev / BIG play-pause / next / stop. Green
 * (#1DB954) accent.
 *
 * STYLE ONLY: this is not the Spotify app and does not talk to Spotify.
 * It controls whatever is ALREADY playing in another app via notification
 * access (MediaControlService) — see MusicWidgetActions. When nothing is
 * playing anywhere, every button (and the widget body) opens the phone's
 * local music app so the song plays from there. WidgetHub plays nothing
 * itself any more.
 */
class SpotifyMusicWidget : AppWidgetProvider() {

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
        private val GREEN = Color.parseColor("#1DB954")

        fun refresh(context: Context) {
            val state = WidgetUtils.musicUiState(context)
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_music_spotify)
            val art = state.art?.let { WidgetUtils.centerCrop(it, 512, 220) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 512, 220, GREEN)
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
            wireButtons(context, views, SpotifyMusicWidget::class.java, 211)
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, the title opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 219),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_title,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, SpotifyMusicWidget::class.java, views)
        }

        /** Shared button wiring for the music widgets. Every button goes
         *  through the new external-only musicButtonIntent: session active
         *  -> broadcast to the provider (MusicWidgetActions forwards it to
         *  the active media session); nothing playing -> opens the phone's
         *  music app. Request codes: base = prev, +1 play/pause, +2 next,
         *  +3 stop. */
        fun wireButtons(
            context: Context,
            views: RemoteViews,
            providerClass: Class<*>,
            baseCode: Int,
        ) {
            views.setOnClickPendingIntent(
                R.id.btn_prev,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_PREV, baseCode, providerClass,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_play_pause,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_PLAY_PAUSE, baseCode + 1, providerClass,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_next,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_NEXT, baseCode + 2, providerClass,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_stop,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_STOP, baseCode + 3, providerClass,
                ),
            )
        }
    }
}
