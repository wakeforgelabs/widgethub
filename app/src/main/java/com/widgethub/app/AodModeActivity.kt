package com.widgethub.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * v2.0: full-screen "AOD Mode" — the second of the two placement
 * options for clock widgets (the first is the normal home-screen
 * widget, added from the lock-screen picker on Android 16 QPR1+).
 * Since v2.1 every clock face can open here, not just the AOD
 * category — the detail screen shows the option for all clocks.
 *
 * What it is: a pure-black full-screen clock shown OVER the lock
 * screen (showWhenLocked + turnScreenOn + keep screen on), tap
 * anywhere to exit. It draws the exact same face as the home-screen
 * widget (same WidgetUtils.drawClockFaceBitmap as the widget and the
 * detail-screen live preview), refreshed every second while it is
 * visible.
 *
 * v2.1: this is also what the AOD service opens on screen-off, with
 * the face the user SET in the AOD setup screen (persisted choice).
 * When no widget id is passed, the persisted AOD face is used. The
 * screen now closes itself when the user unlocks (USER_PRESENT), turns
 * off after the setup timeout when auto-launched, and shifts the clock
 * a few pixels every minute so the same pixels are never lit for hours
 * (burn-in protection, like other AOD apps). A "Change face" button
 * opens the AOD setup screen — the "set" option Jeetu asked for.
 *
 * Honest limit, also shown in the app: Android does not let a
 * third-party app replace the system Always On Display, so this is
 * WidgetHub's own AOD-style screen, not the system AOD. It only runs
 * while the user opens it (or while the AOD service wakes it on
 * screen-off) — it cannot wake the phone by itself when the screen
 * is off.
 */
class AodModeActivity : ComponentActivity() {

    private var unlockReceiver: BroadcastReceiver? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        // v2.1: no widget id (opened by the AOD service) means the face
        // the user SET in the setup screen, not a fixed default.
        val widgetId = intent.getStringExtra(EXTRA_WIDGET_ID)
            ?: WidgetHubPrefs.aodFaceId(this)
        val widget = WidgetCatalog.byId(widgetId)
        if (widget == null) {
            finish()
            return
        }
        val autoLaunched = intent.getBooleanExtra(EXTRA_AUTO_LAUNCHED, false)
        // Close when the user unlocks: a real AOD disappears on unlock,
        // it must not sit on top of the home screen afterwards.
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == Intent.ACTION_USER_PRESENT) finish()
            }
        }
        unlockReceiver = receiver
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(
                    receiver, IntentFilter(Intent.ACTION_USER_PRESENT),
                    Context.RECEIVER_NOT_EXPORTED,
                )
            } else {
                registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_PRESENT))
            }
        } catch (_: Exception) {
            // Unlock detection unavailable — tap-to-exit still works.
        }
        setContent {
            AodModeScreen(
                widget = widget,
                autoLaunched = autoLaunched,
                onExit = { finish() },
                onOpenSetup = {
                    startActivity(
                        Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(MainActivity.EXTRA_OPEN_AOD_SETUP, true)
                        },
                    )
                    finish()
                },
            )
        }
    }

    override fun onDestroy() {
        try {
            unlockReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {
            // Already unregistered.
        }
        unlockReceiver = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_WIDGET_ID = "widget_id"
        /** True when the AOD service opened this screen on screen-off
         *  (not the user tapping a widget): the setup timeout applies. */
        const val EXTRA_AUTO_LAUNCHED = "auto_launched"
    }
}

@Composable
private fun AodModeScreen(
    widget: WidgetInfo,
    autoLaunched: Boolean,
    onExit: () -> Unit,
    onOpenSetup: () -> Unit,
) {
    val context = LocalContext.current
    var face by remember { mutableStateOf<Bitmap?>(null) }
    var musicState by remember { mutableStateOf(MediaControlService.state()) }
    // Burn-in shift: every minute the face moves a few pixels, so the
    // same pixels are never lit for hours (other AOD apps do the same).
    var minutesShown by remember { mutableIntStateOf(0) }
    val shift = when (minutesShown % 4) {
        1 -> 8.dp to 6.dp
        2 -> (-6).dp to 8.dp
        3 -> (-8).dp to (-6).dp
        else -> 0.dp to 0.dp
    }
    // Auto-launched by the AOD service: turn off after the timeout the
    // user picked in setup (0 = never), so the phone can sleep again.
    LaunchedEffect(autoLaunched) {
        if (!autoLaunched) return@LaunchedEffect
        val minutes = WidgetHubPrefs.aodTimeoutMin(context)
        if (minutes <= 0) return@LaunchedEffect
        delay(minutes * 60_000L)
        onExit()
    }
    LaunchedEffect(widget.id) {
        while (true) {
            delay(60_000)
            minutesShown++
        }
    }
    // One redraw a second while visible (off the main thread). Analog
    // faces move their second hand here too — this is a foreground
    // activity, so no alarm chain is needed for it.
    LaunchedEffect(widget.id) {
        while (true) {
            // v2.0: the same per-widget colour + shadow as the home-screen
            // face, so AOD Mode matches the customized widget.
            face = withContext(Dispatchers.Default) {
                WidgetUtils.drawClockFaceBitmap(context, widget.id)?.let {
                    WidgetUtils.styleClockBitmap(context, widget.id, it)
                }
            }
            musicState = MediaControlService.state()
            delay(1000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onExit() },
        contentAlignment = Alignment.Center,
    ) {
        if (widget.id == "aod_music") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                Text(
                    musicState?.title ?: "No music playing",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    musicState?.artist ?: "Play something in Spotify or YT Music",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            face?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = widget.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .offset { IntOffset(shift.first.roundToPx(), shift.second.roundToPx()) },
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
        ) {
            Text(
                "Tap anywhere to exit",
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "WidgetHub AOD Mode — not the system Always On Display",
                color = Color.White.copy(alpha = 0.3f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpenSetup) {
                Text(
                    "Change face",
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
