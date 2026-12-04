package com.widgethub.app

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore

/**
 * Songs that are actually on this phone, via MediaStore.
 * No songs on the phone → empty list, and the UI says so honestly
 * ("No songs found on this phone — add music files first") instead of
 * showing a blank player or fake tracks.
 */
object MusicRepository {

    data class Song(
        val id: Long,
        val title: String,
        val artist: String,
        val durationMs: Long,
        val uri: Uri,
    )

    fun getSongs(context: Context): List<Song> {
        val songs = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.DURATION,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        return try {
            context.contentResolver.query(
                collection, projection, selection, null, sortOrder,
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    songs += Song(
                        id = id,
                        title = cursor.getString(titleCol) ?: "Unknown title",
                        artist = cursor.getString(artistCol) ?: "Unknown artist",
                        durationMs = cursor.getLong(durationCol),
                        uri = ContentUris.withAppendedId(collection, id),
                    )
                }
            }
            songs
        } catch (e: Exception) {
            emptyList()
        }
    }

    // One-song album-art cache: widgets refresh every second while playing,
    // and re-reading the embedded picture each time would be wasteful.
    private var artCacheUri: Uri? = null
    private var artCache: Bitmap? = null

    /** Embedded album art for a song (MediaMetadataRetriever), or null if
     *  the file has none. Callers show an accent placeholder instead. */
    fun albumArt(context: Context, song: Song): Bitmap? {
        if (artCacheUri == song.uri) return artCache
        val art = try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, song.uri)
            val bytes = retriever.embeddedPicture
            retriever.release()
            if (bytes != null) BitmapFactory.decodeByteArray(bytes, 0, bytes.size) else null
        } catch (e: Exception) {
            null
        }
        artCacheUri = song.uri
        artCache = art
        return art
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0) return "0:00"
        val totalSeconds = ms / 1000
        return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
    }
}
