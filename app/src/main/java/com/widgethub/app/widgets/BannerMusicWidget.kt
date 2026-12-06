package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/** Music 13. Big banner player — 4×2. The whole widget IS the album art
 *  (or an accent placeholder when the song has none), with the song name
 *  and white controls overlaid on a dark strip at the bottom. External-
 *  only: controls the active session via MediaControlService; when
 *  nothing is playing, tapping the widget opens the phone's music app. */
class BannerMusicWidget : AppWidgetProvider() {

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
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_music_banner)
            val art = state.art?.let { WidgetUtils.centerCrop(it, 512, 256) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 512, 256, accent)
            views.setImageViewBitmap(R.id.banner_art, art)
            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setProgressBar(R.id.music_progress, 100, state.progress, false)
            views.setTextViewText(R.id.music_time, state.positionText)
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
            SpotifyMusicWidget.wireButtons(context, views, BannerMusicWidget::class.java, 241)
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, the title opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 249),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_title,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, BannerMusicWidget::class.java, views)
        }
    }
}
