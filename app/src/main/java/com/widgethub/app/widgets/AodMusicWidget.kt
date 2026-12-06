package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.R

/**
 * AOD 4. Music — 4×1. Always On Display style: transparent face, white
 * song title / grey artist, thin progress bar with a RED fill, white
 * prev / play / next / stop controls.
 *
 * External-only, like every other music widget: it controls whatever is
 * ALREADY playing in another app via notification access
 * (MediaControlService) — see MusicWidgetActions. When nothing is playing
 * anywhere, the widget shows "Tap to open your music app" / "Nothing
 * playing right now" and tapping it opens the phone's local music app.
 * STOP is a real stop (EXT_STOP). The progress bar is drawn on a bitmap
 * (thin red fill on a dark track) because RemoteViews cannot tint a
 * ProgressBar red reliably; external sessions report no position yet, so
 * progress stays 0 until the service reports one.
 */
class AodMusicWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_aod_music)
            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setTextColor(R.id.song_title, WidgetUtils.aodWhite())
            views.setTextColor(R.id.song_artist, WidgetUtils.aodGrey())
            views.setTextViewTextSize(
                R.id.song_title, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 14f),
            )
            views.setTextViewTextSize(
                R.id.song_artist, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            views.setImageViewBitmap(
                R.id.music_progress_bar,
                WidgetUtils.drawAodMusicProgress(512, 16, state.progress),
            )
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (state.isPlaying) R.drawable.ic_pause_white else R.drawable.ic_play_white,
            )
            SpotifyMusicWidget.wireButtons(context, views, AodMusicWidget::class.java, 241)
            // Empty state: tapping opens the notification-access page
            // when that access is missing, else the phone's music app.
            // While a session is playing, it opens the Music tab.
            if (!state.hasSongs) {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.musicEmptyTapPendingIntent(context, 249),
                )
            } else {
                views.setOnClickPendingIntent(
                    R.id.song_text_area,
                    WidgetUtils.openAppTabPendingIntent(context, "music"),
                )
            }
            WidgetUtils.updateAll(context, AodMusicWidget::class.java, views)
        }
    }
}
