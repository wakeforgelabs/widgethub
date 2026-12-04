package com.widgethub.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.widgethub.app.widgets.WidgetUtils

/**
 * Foreground service that actually plays the songs.
 *
 * The widget's prev / play / next buttons send intents here; the service owns
 * the MediaPlayer, keeps a foreground notification while playing, and pushes
 * progress + state back to the Music widget every second.
 *
 * If the phone has no songs, the service never starts — the widget and the
 * Music tab show the honest empty state instead.
 */
class MusicPlaybackService : Service() {

    companion object {
        const val ACTION_PLAY_PAUSE = "com.widgethub.app.music.PLAY_PAUSE"
        const val ACTION_NEXT = "com.widgethub.app.music.NEXT"
        const val ACTION_PREV = "com.widgethub.app.music.PREV"
        const val ACTION_PLAY_INDEX = "com.widgethub.app.music.PLAY_INDEX"
        const val ACTION_STOP = "com.widgethub.app.music.STOP"
        const val EXTRA_INDEX = "index"

        const val CHANNEL_ID = "music_playback"
        const val NOTIFICATION_ID = 101

        /** Playlist the app last loaded (set by the Music tab); the service
         *  re-queries MediaStore itself if this is empty (e.g. after a kill). */
        var playlist: List<MusicRepository.Song> = emptyList()
        var currentIndex: Int = -1
        var isPlaying: Boolean = false

        /** Last known playback position, for the widget progress bar. */
        var lastPositionMs: Long = 0L
        var lastDurationMs: Long = 0L

        /** Convenience: send an action to the service. */
        fun send(context: Context, action: String, index: Int = -1) {
            val intent = Intent(context, MusicPlaybackService::class.java).apply {
                this.action = action
                if (index >= 0) putExtra(EXTRA_INDEX, index)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private val progressRunnable = object : Runnable {
        override fun run() {
            if (isPlaying) {
                lastPositionMs = currentPositionMs()
                lastDurationMs = currentDurationMs()
                WidgetUtils.refreshMusicWidgets(this@MusicPlaybackService)
                handler.postDelayed(this, 1000)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_INDEX -> {
                val index = intent.getIntExtra(EXTRA_INDEX, 0)
                playIndex(index)
            }
            ACTION_PLAY_PAUSE -> togglePlayPause()
            ACTION_NEXT -> playNext()
            ACTION_PREV -> playPrev()
            ACTION_STOP -> stopPlayback()
        }
        return START_NOT_STICKY
    }

    private fun ensurePlaylist(): List<MusicRepository.Song> {
        if (playlist.isEmpty()) {
            playlist = MusicRepository.getSongs(this)
        }
        return playlist
    }

    private fun playIndex(index: Int) {
        val songs = ensurePlaylist()
        if (songs.isEmpty()) {
            WidgetUtils.refreshMusicWidgets(this)
            stopSelf()
            return
        }
        val safeIndex = index.coerceIn(0, songs.size - 1)
        currentIndex = safeIndex
        playSong(songs[safeIndex])
    }

    private fun playSong(song: MusicRepository.Song) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setDataSource(this@MusicPlaybackService, song.uri)
                setOnPreparedListener { mp ->
                    // Stop may have released the player while this song was
                    // still preparing — never start a song after a stop.
                    if (player !== mp) return@setOnPreparedListener
                    mp.start()
                    // NOTE: inside MediaPlayer.apply, bare `isPlaying` would
                    // resolve to MediaPlayer.isPlaying (a read-only val).
                    // `isPlaying` lives in the companion object, so it must
                    // be qualified with the class name, not `this@...`.
                    MusicPlaybackService.isPlaying = true
                    startForeground(NOTIFICATION_ID, buildNotification(song))
                    handler.post(progressRunnable)
                    WidgetUtils.refreshMusicWidgets(this@MusicPlaybackService)
                }
                setOnCompletionListener {
                    playNext(auto = true)
                }
                setOnErrorListener { _, _, _ ->
                    MusicPlaybackService.isPlaying = false
                    WidgetUtils.refreshMusicWidgets(this@MusicPlaybackService)
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            isPlaying = false
            WidgetUtils.refreshMusicWidgets(this)
        }
    }

    private fun togglePlayPause() {
        val mp = player
        if (mp == null) {
            // Nothing loaded yet — start the first song.
            playIndex(0)
            return
        }
        if (mp.isPlaying) {
            mp.pause()
            isPlaying = false
            handler.removeCallbacks(progressRunnable)
            updateNotification()
        } else {
            mp.start()
            isPlaying = true
            handler.post(progressRunnable)
            updateNotification()
        }
        WidgetUtils.refreshMusicWidgets(this)
    }

    private fun playNext(auto: Boolean = false) {
        val songs = ensurePlaylist()
        if (songs.isEmpty()) return
        val next = if (currentIndex < 0) 0 else (currentIndex + 1) % songs.size
        currentIndex = next
        playSong(songs[next])
    }

    private fun playPrev() {
        val songs = ensurePlaylist()
        if (songs.isEmpty()) return
        val prev = if (currentIndex <= 0) songs.size - 1 else currentIndex - 1
        currentIndex = prev
        playSong(songs[prev])
    }

    private fun stopPlayback() {
        handler.removeCallbacks(progressRunnable)
        player?.release()
        player = null
        isPlaying = false
        currentIndex = -1
        lastPositionMs = 0L
        lastDurationMs = 0L
        stopForeground(STOP_FOREGROUND_REMOVE)
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .cancel(NOTIFICATION_ID)
        stopSelf()
        WidgetUtils.refreshMusicWidgets(this)
    }

    /** Current position / duration for the widget progress bar. */
    fun currentPositionMs(): Long = try {
        player?.currentPosition?.toLong() ?: 0L
    } catch (e: Exception) {
        0L
    }

    fun currentDurationMs(): Long = try {
        player?.duration?.toLong() ?: 0L
    } catch (e: Exception) {
        0L
    }

    private fun currentSong(): MusicRepository.Song? {
        val songs = playlist
        return if (currentIndex in songs.indices) songs[currentIndex] else null
    }

    private fun updateNotification() {
        val song = currentSong() ?: return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(song))
    }

    private fun buildNotification(song: MusicRepository.Song): Notification {
        createChannel()
        val toggleIntent = PendingIntent.getService(
            this, 1,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_PLAY_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val nextIntent = PendingIntent.getService(
            this, 2,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_NEXT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 3,
            Intent(this, MusicPlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(song.title)
            .setContentText(song.artist)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setOngoing(isPlaying)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "Pause" else "Play",
                toggleIntent,
            )
            .addAction(android.R.drawable.ic_media_next, "Next", nextIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopIntent)
            .setContentIntent(openMusicTabIntent())
            .build()
    }

    private fun openMusicTabIntent(): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TAB, "music")
        }
        return PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Music playback",
                        NotificationManager.IMPORTANCE_LOW,
                    ).apply { description = "Shows the song currently playing from WidgetHub" },
                )
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(progressRunnable)
        player?.release()
        player = null
        isPlaying = false
        super.onDestroy()
    }
}
