package com.widgethub.app.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.widgethub.app.MediaControlService
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.delay

/**
 * Music tab (v1.2): EXTERNAL-session control ONLY.
 *
 * WidgetHub no longer plays music itself — the local player
 * (MusicPlaybackService + MusicRepository) is deleted, and there is no
 * song list and no music-source switch here any more. This screen shows
 * whatever is ALREADY playing in another app (Spotify, YT Music, …) via
 * MediaControlService (notification access) and lets the user control it
 * (play/pause, next, previous, stop). When nothing is playing, the big
 * "Open your music app" button opens the phone's local music app so the
 * song plays from there — then it can be controlled from the widgets.
 *
 * Honest limit (unchanged): this can only control what is already
 * playing; it cannot browse Spotify's library or start an arbitrary
 * song from here — that needs the Spotify Web API + a Premium account.
 */
@Composable
fun MusicScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // Re-read the external track once a second while this tab is open,
    // so the Now Playing card follows real playback.
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val externalState = remember(tick) { MediaControlService.state() }
    val listenerEnabled = remember(tick) { MediaControlService.isListenerEnabled(context) }

    fun openMusicApp() {
        context.startActivity(WidgetUtils.openMusicAppIntent(context))
    }

    fun openListenerSettings() {
        context.startActivity(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            },
        )
    }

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
            text = "Controls whatever is playing in Spotify, YT Music or any " +
                "player — WidgetHub plays nothing itself.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(12.dp))

        // Notification-access status: without it the widgets cannot see
        // or control the other app's session at all.
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = if (listenerEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    if (listenerEnabled) {
                        "Notification access is on"
                    } else {
                        "Notification access is off"
                    },
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    if (listenerEnabled) {
                        "Widgets can control Spotify / YT Music that is " +
                            "already playing."
                    } else {
                        "Allow WidgetHub in Settings so the widgets can see " +
                            "and control Spotify / YT Music. Until then, " +
                            "tapping a music widget just opens your music app."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                )
                if (!listenerEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = ::openListenerSettings) {
                        Text("Allow notification access")
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Now Playing: the live external track, with real controls.
        if (externalState != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Now Playing · ${externalState.appName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val art = externalState.art
                        if (art != null) {
                            Image(
                                bitmap = art.asImageBitmap(),
                                contentDescription = "Album art",
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(72.dp),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        ) {
                            Text(
                                externalState.title,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                            )
                            Text(
                                externalState.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                maxLines = 1,
                            )
                            Text(
                                if (externalState.isPlaying) "Playing" else "Paused",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            MediaControlService.prev()
                            WidgetUtils.refreshMusicWidgets(context)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Previous",
                            )
                        }
                        IconButton(onClick = {
                            MediaControlService.toggle()
                            WidgetUtils.refreshMusicWidgets(context)
                        }) {
                            Icon(
                                imageVector = if (externalState.isPlaying) {
                                    Icons.Filled.Pause
                                } else {
                                    Icons.Filled.PlayArrow
                                },
                                contentDescription = if (externalState.isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        IconButton(onClick = {
                            MediaControlService.next()
                            WidgetUtils.refreshMusicWidgets(context)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Next",
                            )
                        }
                        IconButton(onClick = {
                            MediaControlService.stop()
                            WidgetUtils.refreshMusicWidgets(context)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = "Stop",
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        } else {
            // Honest empty state: nothing is playing anywhere.
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Nothing playing right now",
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Open your music app to start a song, then control " +
                            "it from the widgets — play/pause, next, " +
                            "previous and stop.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // Always available: start a song in the phone's own music app.
        Button(
            onClick = ::openMusicApp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                imageVector = Icons.Filled.OpenInNew,
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp),
            )
            Text("Open your music app")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = ::openListenerSettings,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Notification access settings")
        }
    }
}
