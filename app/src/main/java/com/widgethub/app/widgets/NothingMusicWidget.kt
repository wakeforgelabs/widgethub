package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.widget.RemoteViews
import com.widgethub.app.R

/**
 * Nothing 6. Music — 2×2. Black rounded-square face with a dark screen
 * strip showing the current song in dot text (title line + artist line),
 * a dot grid, one big red round play/pause button and a small white stop
 * square — BOTH buttons anchored INSIDE the black face (16dp margins),
 * so they can never land outside the black block (the v1.1 bug: a square
 * bitmap letterboxed in the wider-than-tall widget and the buttons landed
 * in the transparent band outside the face).
 *
 * The face bitmap is drawn per instance at the widget's real size
 * (nothingWidgetSizePx). Dot text is truncated (take(14)) and fitted
 * before drawing, so song titles can never overflow or scramble — the
 * dot font now also has J/Q/V/X/Z/'/, so titles with those letters read
 * correctly instead of rendering as blanks.
 *
 * No local player: buttons broadcast to the provider (session active →
 * MusicWidgetActions forwards to the active media session, e.g. Spotify
 * / YT Music); nothing playing → the phone's music app opens. Tapping
 * the face also opens the phone's music app.
 */
class NothingMusicWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (MusicWidgetActions.handleExternal(context, intent.action)) return
        super.onReceive(context, intent)
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingMusicWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val state = WidgetUtils.musicUiState(context)
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 250, 250)
            // Two dot-text lines, truncated BEFORE drawing so they can
            // never overflow the screen strip or scramble.
            val title = if (state.hasSongs) state.title.take(14) else "NO SONGS"
            val artist = if (state.hasSongs) state.artist.take(14) else "TAP TO PLAY"
            val bitmap = WidgetUtils.drawNothingMusic(context, wPx, hPx, title)
            // Artist line: drawNothingMusic draws only the title inside
            // the screen strip, so the artist is drawn here, below the
            // strip and above the dot grid, with the same pitch rules.
            val canvas = Canvas(bitmap)
            val pad = wPx * 0.06f
            val artistPitch = WidgetUtils.fitPitch(
                artist.uppercase(), wPx * 0.78f, wPx * 0.014f,
            )
            WidgetUtils.drawDotTextLeft(
                canvas, artist, pad * 1.6f, hPx * 0.36f, artistPitch, Color.WHITE,
            )
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_music)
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
                    context, MusicWidgetActions.EXT_PLAY_PAUSE, 302, cls,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.btn_nothing_stop,
                WidgetUtils.musicButtonIntent(
                    context, MusicWidgetActions.EXT_STOP, 304, cls,
                ),
            )
            // Face tap opens the notification-access page when that
            // access is missing, else the phone's music app.
            views.setOnClickPendingIntent(
                R.id.music_face,
                WidgetUtils.musicEmptyTapPendingIntent(context, 305),
            )
            WidgetUtils.updateOne(context, cls, appWidgetId, views)
        }
    }
}
