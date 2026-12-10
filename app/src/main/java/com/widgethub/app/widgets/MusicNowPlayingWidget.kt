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
 * Now Playing — 4×2 glass card (Jeetu's reference, 2026-12-10):
 * "NOW PLAYING" label, song title + artist, prev / play / next and
 * a progress bar, on a dark glass card. Like Music Player it controls
 * whatever is ALREADY playing in another app via notification access
 * (MediaControlService) — see MusicWidgetActions. The progress bar
 * shows the real progress only when the playing app reports a
 * position (external sessions report none yet, so the bar stays at
 * 0 — it is never faked). When nothing is playing, the card says so
 * and tapping it opens the phone's music app. WidgetHub plays
 * nothing itself.
 */
class MusicNowPlayingWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_music_now_playing)
            val state = WidgetUtils.musicUiState(context)

            views.setTextViewText(R.id.song_title, "\u266A " + state.title)
            val sub = if (state.positionText.isNotBlank()) {
                "${state.artist} • ${state.positionText}"
            } else {
                state.artist
            }
            views.setTextViewText(R.id.song_artist, sub)
            views.setProgressBar(R.id.music_progress, 100, state.progress, false)
            // The % is shown only when a real position is known; an
            // external session reports no position, so no fake number.
            views.setTextViewText(
                R.id.music_pct,
                if (state.progress > 0) "${state.progress}%" else "",
            )
            views.setTextColor(R.id.song_title, Color.WHITE)
            views.setTextColor(R.id.song_artist, Color.parseColor("#B3B3B3"))
            views.setTextColor(R.id.music_pct, Color.parseColor("#FB923C"))
            views.setTextViewTextSize(
                R.id.song_title, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 15f),
            )
            views.setTextViewTextSize(
                R.id.song_artist, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (state.isPlaying) R.drawable.ic_pause_white else R.drawable.ic_play_white,
            )
            val cls = MusicNowPlayingWidget::class.java
            views.setOnClickPendingIntent(
                R.id.btn_prev,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_PREV, 211, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_play_pause,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_PLAY_PAUSE, 212, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_next,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_NEXT, 213, cls,
                ),
            )
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, it opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 219),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, MusicNowPlayingWidget::class.java, views)
        }
    }
}
