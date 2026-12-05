package com.widgethub.app.widgets

import android.content.Context
import com.widgethub.app.MediaControlService

/**
 * Shared handling for music-widget buttons. WidgetHub no longer plays
 * music itself (the local MusicPlaybackService is deleted): EVERY music
 * button is an external action. Each music provider's onReceive()
 * delegates here first: if the action is an external one, it is executed
 * against the active media session (MediaControlService) and the widgets
 * are refreshed; otherwise the provider falls through to
 * super.onReceive().
 *
 * When nothing is playing anywhere, the buttons never reach this object
 * at all — WidgetUtils.musicButtonIntent() hands out a PendingIntent
 * that opens the phone's local music app instead, so the song plays
 * from there.
 */
object MusicWidgetActions {

    const val EXT_PLAY_PAUSE = "com.widgethub.app.music.ext.PLAY_PAUSE"
    const val EXT_NEXT = "com.widgethub.app.music.ext.NEXT"
    const val EXT_PREV = "com.widgethub.app.music.ext.PREV"
    const val EXT_STOP = "com.widgethub.app.music.ext.STOP"

    /** Returns true if [action] was an external music action (handled). */
    fun handleExternal(context: Context, action: String?): Boolean {
        when (action) {
            EXT_PLAY_PAUSE -> MediaControlService.toggle()
            EXT_NEXT -> MediaControlService.next()
            EXT_PREV -> MediaControlService.prev()
            EXT_STOP -> MediaControlService.stop()
            else -> return false
        }
        WidgetUtils.refreshMusicWidgets(context)
        return true
    }
}
