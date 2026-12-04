package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.MusicPlaybackService
import com.widgethub.app.MusicRepository
import com.widgethub.app.R

/** 9. Music Player — 4×1. Title / artist, progress bar, prev / play / next.
 *  Plays songs from MediaStore. If the phone has no songs, the widget says
 *  so honestly instead of showing a blank player. */
class MusicWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        private fun servicePendingIntent(
            context: Context,
            action: String,
            requestCode: Int,
        ): PendingIntent {
            val intent = Intent(context, MusicPlaybackService::class.java).apply {
                this.action = action
            }
            return PendingIntent.getService(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            val songs = MusicPlaybackService.playlist.ifEmpty {
                MusicRepository.getSongs(context)
            }
            val index = MusicPlaybackService.currentIndex
            val song = if (index in songs.indices) songs[index] else null

            when {
                songs.isEmpty() -> {
                    views.setTextViewText(R.id.song_title, "No songs on this phone")
                    views.setTextViewText(R.id.song_artist, "Add music files first")
                    views.setProgressBar(R.id.music_progress, 100, 0, false)
                    views.setTextViewText(R.id.music_time, "")
                }
                song == null -> {
                    views.setTextViewText(R.id.song_title, "${songs.size} songs found")
                    views.setTextViewText(R.id.song_artist, "Tap play to start")
                    views.setProgressBar(R.id.music_progress, 100, 0, false)
                    views.setTextViewText(R.id.music_time, "")
                }
                else -> {
                    views.setTextViewText(R.id.song_title, song.title)
                    views.setTextViewText(R.id.song_artist, song.artist)
                    val duration = MusicPlaybackService.lastDurationMs
                        .takeIf { it > 0 } ?: song.durationMs
                    val position = MusicPlaybackService.lastPositionMs
                    val progress = if (duration > 0) {
                        ((position * 100) / duration).toInt().coerceIn(0, 100)
                    } else 0
                    views.setProgressBar(R.id.music_progress, 100, progress, false)
                    views.setTextViewText(
                        R.id.music_time,
                        "${MusicRepository.formatDuration(position)} / " +
                            MusicRepository.formatDuration(duration),
                    )
                }
            }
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
                if (MusicPlaybackService.isPlaying) R.drawable.ic_pause
                else R.drawable.ic_play,
            )
            views.setOnClickPendingIntent(
                R.id.btn_prev,
                servicePendingIntent(context, MusicPlaybackService.ACTION_PREV, 201),
            )
            views.setOnClickPendingIntent(
                R.id.btn_play_pause,
                servicePendingIntent(context, MusicPlaybackService.ACTION_PLAY_PAUSE, 202),
            )
            views.setOnClickPendingIntent(
                R.id.btn_next,
                servicePendingIntent(context, MusicPlaybackService.ACTION_NEXT, 203),
            )
            // Tapping the song text opens the Music tab in the app.
            views.setOnClickPendingIntent(
                R.id.song_text_area,
                WidgetUtils.openAppTabPendingIntent(context, "music"),
            )
            WidgetUtils.updateAll(context, MusicWidget::class.java, views)
        }
    }
}
