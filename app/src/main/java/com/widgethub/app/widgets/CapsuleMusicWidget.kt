package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

class CapsuleMusicWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (MusicWidgetActions.handleExternal(context, intent.action)) return
        super.onReceive(context, intent)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_music_capsule)
            val state = WidgetUtils.musicUiState(context)
            val accent = WidgetHubPrefs.accent(context)
            val raw = state.art?.let { WidgetUtils.centerCrop(it, 112, 112) }
                ?: WidgetUtils.drawAlbumPlaceholder(context, 112, 112, accent)
            views.setImageViewBitmap(R.id.album_art, circleCrop(raw))
            views.setTextViewText(R.id.song_title, state.title)
            views.setTextViewText(R.id.song_artist, state.artist)
            views.setImageViewResource(
                R.id.btn_play_pause,
                if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play,
            )
            val cls = CapsuleMusicWidget::class.java
            views.setOnClickPendingIntent(R.id.btn_prev, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_PREV, 241, cls))
            views.setOnClickPendingIntent(R.id.btn_play_pause, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_PLAY_PAUSE, 242, cls))
            views.setOnClickPendingIntent(R.id.btn_next, WidgetUtils.musicButtonIntent(context, MusicWidgetActions.EXT_NEXT, 243, cls))
            views.setOnClickPendingIntent(R.id.widget_root, WidgetUtils.openMusicAppPendingIntent(context, 244))
            WidgetUtils.updateAll(context, cls, views)
        }

        private fun circleCrop(src: Bitmap): Bitmap {
            val size = minOf(src.width, src.height)
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            canvas.drawOval(RectF(0f, 0f, size.toFloat(), size.toFloat()), paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(src, 0f, 0f, paint)
            return out
        }
    }
}
