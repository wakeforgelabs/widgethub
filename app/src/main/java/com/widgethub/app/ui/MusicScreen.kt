package com.widgethub.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.MediaControlService
import com.widgethub.app.MusicPlaybackService
import com.widgethub.app.MusicRepository
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.delay

/**
 * Music tab: songs from MediaStore with an honest empty state, a Now
 * Playing bar (play/pause + STOP), and the music-source switch.
 *
 * Bug fixes vs v1.0: (1) there was no Stop anywhere, so music could never
 * be turned off — the bar now has a real STOP button; (2) tapping the
 * current song used to restart it from the beginning — now it toggles
 * pause/play instead.
 *
 * Source switch: "Phone ke gaane" drives WidgetHub's own player;
 * "Spotify / YT Music" drives whatever is playing in another app via
 * notification access — but only play/pause/next/prev/stop and the track
 * name, never browsing that app's library.
 */
@Composable
fun MusicScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var songs by remember { mutableStateOf<List<MusicRepository.Song>>(emptyList()) }
    var nowPlayingIndex by remember { mutableIntStateOf(MusicPlaybackService.currentIndex) }
    var playing by remember { mutableStateOf(MusicPlaybackService.isPlaying) }
    var musicSource by remember {
        mutableStateOf(
            WidgetHubPrefs.prefs(context)
                .getString(WidgetHubPrefs.KEY_MUSIC_SOURCE, "local") ?: "local",
        )
    }
    // Re-read the external track + local state once a second while this tab
    // is open, so the Now Playing bar follows real playback.
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val externalState = remember(tick) { MediaControlService.state() }
    val externalMode = musicSource == "external" && externalState != null
    val listenerEnabled = remember(tick) { MediaControlService.isListenerEnabled(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(hasPermission) {
        if (hasPermission) {
            val loaded = MusicRepository.getSongs(context)
            songs = loaded
            MusicPlaybackService.playlist = loaded
        }
    }

    fun setSource(source: String) {
        musicSource = source
        WidgetHubPrefs.prefs(context).edit {
            putString(WidgetHubPrefs.KEY_MUSIC_SOURCE, source)
        }
        WidgetUtils.refreshMusicWidgets(context)
    }

    fun stopAll() {
        if (externalMode) {
            MediaControlService.stop()
        } else {
            MusicPlaybackService.send(context, MusicPlaybackService.ACTION_STOP)
        }
        playing = false
        nowPlayingIndex = -1
        WidgetUtils.refreshMusicWidgets(context)
    }

    fun togglePlayPause() {
        if (externalMode) {
            MediaControlService.toggle()
            playing = externalState?.isPlaying != true
        } else {
            MusicPlaybackService.send(context, MusicPlaybackService.ACTION_PLAY_PAUSE)
            playing = !playing
        }
        WidgetUtils.refreshMusicWidgets(context)
    }

    val nowPlayingTitle = when {
        externalMode -> externalState?.title ?: ""
        nowPlayingIndex in songs.indices -> songs[nowPlayingIndex].title
        else -> ""
    }
    val nowPlayingArtist = when {
        externalMode -> (externalState?.artist ?: "") +
            (externalState?.appName?.let { " · $it" } ?: "")
        nowPlayingIndex in songs.indices -> songs[nowPlayingIndex].artist
        else -> ""
    }
    val showNowPlaying = externalMode || nowPlayingIndex in songs.indices

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Text(
            text = "Music",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
        )
        Text(
            text = "Songs stored on this phone. Nothing is streamed or downloaded.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(12.dp))

        // Music source switch.
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = musicSource == "local",
                onClick = { setSource("local") },
                label = { Text("Phone ke gaane") },
            )
            FilterChip(
                selected = musicSource == "external",
                onClick = { setSource("external") },
                label = { Text("Spotify / YT Music") },
            )
        }
        if (musicSource == "external" && !listenerEnabled) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Notification access is off — allow WidgetHub in Settings " +
                    "so the widgets can control Spotify / YT Music. " +
                    "Until then the widgets fall back to phone songs.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
        }
        Spacer(Modifier.height(12.dp))

        // Now Playing bar: name + play/pause toggle + STOP.
        if (showNowPlaying) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Now Playing" + if (externalMode) " · Spotify / YT Music" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                        Text(
                            nowPlayingTitle,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Text(
                            nowPlayingArtist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            maxLines = 1,
                        )
                    }
                    IconButton(onClick = ::togglePlayPause) {
                        Icon(
                            imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playing) "Pause" else "Play",
                        )
                    }
                    IconButton(onClick = ::stopAll) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop",
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        when {
            !hasPermission -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "WidgetHub needs permission to read your music files.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { permissionLauncher.launch(audioPermission) }) {
                            Text("Allow access to music")
                        }
                    }
                }
            }
            songs.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "No songs found on this phone",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Add music files first — copy MP3s to the phone's Music " +
                                "folder, then come back. The widget will show the same message " +
                                "until songs exist.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                        )
                    }
                }
            }
            else -> {
                Text(
                    "${songs.size} songs",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(songs, key = { it.id }) { song ->
                        val index = songs.indexOf(song)
                        val isCurrent = index == nowPlayingIndex && !externalMode
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isCurrent) {
                                        // Tapping the current song toggles
                                        // pause/play — it used to restart it.
                                        togglePlayPause()
                                    } else {
                                        if (musicSource != "local") setSource("local")
                                        MusicPlaybackService.send(
                                            context,
                                            MusicPlaybackService.ACTION_PLAY_INDEX,
                                            index,
                                        )
                                        nowPlayingIndex = index
                                        playing = true
                                    }
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isCurrent && playing) {
                                        Icons.Filled.Pause
                                    } else if (isCurrent) {
                                        Icons.Filled.PlayArrow
                                    } else {
                                        Icons.Filled.MusicNote
                                    },
                                    contentDescription = null,
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 12.dp),
                                ) {
                                    Text(
                                        song.title,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                    )
                                    Text(
                                        song.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                        maxLines = 1,
                                    )
                                }
                                Text(
                                    MusicRepository.formatDuration(song.durationMs),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
