package com.widgethub.app

import android.content.ComponentName
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.widgethub.app.widgets.WidgetUtils

/**
 * Notification-listener service that lets WidgetHub control whatever is
 * playing in ANOTHER app (Spotify, YT Music, …) from its widgets.
 *
 * How it works: when the user grants notification access, Android lets this
 * service see active media sessions (MediaSessionManager). It tracks the
 * session that is playing (or the most recent one) and forwards
 * play/pause/next/prev/stop to its MediaController. Widgets read the
 * current track (title/artist/art/playing) from the companion state.
 *
 * Honest limits — this is control, not browsing:
 *  - It can only control what is ALREADY playing (or paused) in the other
 *    app: play/pause, next, previous, stop, and it can show the track's
 *    name, artist and album art. It CANNOT browse Spotify's library or
 *    start an arbitrary song from the widget — that needs the Spotify Web
 *    API + a Premium account, which is a different feature entirely.
 *  - If nothing is playing anywhere, the widgets fall back to WidgetHub's
 *    own local player (phone songs) so the buttons are never dead.
 *  - Notification access is a sensitive permission: the user grants it in
 *    system Settings, and can revoke it there at any time.
 */
class MediaControlService : NotificationListenerService() {

    data class ExternalState(
        val title: String,
        val artist: String,
        val appName: String,
        val isPlaying: Boolean,
        val art: Bitmap?,
    )

    private var sessionListener: MediaSessionManager.OnActiveSessionsChangedListener? = null

    override fun onListenerConnected() {
        super.onListenerConnected()
        val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        val listener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
            pickSession(sessions)
        }
        sessionListener = listener
        try {
            manager.addOnActiveSessionsChangedListener(
                listener, ComponentName(this, MediaControlService::class.java),
            )
            pickSession(
                manager.getActiveSessions(ComponentName(this, MediaControlService::class.java)),
            )
        } catch (e: SecurityException) {
            // Listener not enabled (yet) — nothing to track.
            activeController = null
        }
    }

    override fun onListenerDisconnected() {
        sessionListener?.let { listener ->
            val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            try {
                manager.removeOnActiveSessionsChangedListener(listener)
            } catch (e: Exception) {
                // Already gone.
            }
        }
        sessionListener = null
        activeController = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        maybeRefresh()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        maybeRefresh()
    }

    // v2.0: the whole refresh is guarded, not just the session lookup —
    // pickSession / updateState / the widget refresh can all throw on a
    // half-dead media session, and a throw here used to kill the service.
    private fun maybeRefresh() {
        try {
            val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            try {
                pickSession(
                    manager.getActiveSessions(ComponentName(this, MediaControlService::class.java)),
                )
            } catch (e: SecurityException) {
                // Not enabled.
            }
        } catch (_: Exception) {
            // Media session lookup failed — the widgets keep their last state.
        }
    }

    private fun pickSession(sessions: List<MediaController>?) {
        val playing = sessions?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        val next = playing ?: sessions?.firstOrNull()
        if (next !== activeController) {
            activeController?.unregisterCallback(controllerCallback)
            activeController = next
            activeController?.registerCallback(controllerCallback)
        }
        updateState()
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            updateState()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateState()
        }

        override fun onSessionDestroyed() {
            activeController = null
            updateState()
        }
    }

    private fun updateState() {
        val controller = activeController
        if (controller == null) {
            externalState = null
        } else {
            val metadata = controller.metadata
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
                ?: "Unknown title"
            val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
                ?: "Unknown artist"
            val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            externalState = ExternalState(
                title = title,
                artist = artist,
                appName = controller.packageName,
                isPlaying = playing,
                art = art,
            )
        }
        WidgetUtils.refreshMusicWidgets(this)
    }

    companion object {
        private var activeController: MediaController? = null
        private var externalState: ExternalState? = null

        /** True when the user granted notification access to WidgetHub. */
        fun isListenerEnabled(context: android.content.Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)

        /** True when an external app has an active media session. */
        fun hasActiveSession(): Boolean = activeController != null

        /** Current external track, or null when nothing is playing anywhere. */
        fun state(): ExternalState? = externalState

        fun toggle() {
            val controls = activeController?.transportControls ?: return
            if (activeController?.playbackState?.state == PlaybackState.STATE_PLAYING) {
                controls.pause()
            } else {
                controls.play()
            }
        }

        fun next() {
            activeController?.transportControls?.skipToNext()
        }

        fun prev() {
            activeController?.transportControls?.skipToPrevious()
        }

        /** External "stop": pause + stop the session's playback. */
        fun stop() {
            val controls = activeController?.transportControls ?: return
            controls.stop()
            externalState = externalState?.copy(isPlaying = false)
        }
    }
}
