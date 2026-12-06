package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R

/** Music 12. Minimal player — 4×1. Transparent: just the song name and
 *  prev / play / next / stop. No banner, no progress bar. External-only:
 *  controls the active session via MediaControlService; when nothing is
 *  playing, tapping the widget opens the phone's music app. */
class MinimalMusicWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_music_minimal)
            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setTextColor(R.id.song_title, WidgetUtils.inkColor())
            views.setTextColor(R.id.song_artist, WidgetUtils.inkSecondary())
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
            SpotifyMusicWidget.wireButtons(context, views, MinimalMusicWidget::class.java, 231)
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, the text opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 239),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, MinimalMusicWidget::class.java, views)
        }
    }
}
