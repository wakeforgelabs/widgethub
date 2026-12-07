package com.widgethub.app

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.shape.RoundedCornerShape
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
 * v2.1: this is also what the AOD service opens when the user wakes
 * the phone, with the face the user SET in the AOD setup screen
 * (persisted choice). When no widget id is passed, the persisted AOD
 * face is used. The screen now closes itself when the user unlocks
 * (USER_PRESENT), turns off after the setup timeout when auto-launched,
 * and shifts the clock a few pixels every minute so the same pixels
 * are never lit for hours (burn-in protection, like other AOD apps).
 * A "Change face" button opens the AOD setup screen — the "set" option
 * Jeetu asked for.
 *
 * Honest limit, also shown in the app: Android does not let a
 * third-party app replace the system Always On Display, so this is
 * WidgetHub's own AOD-style screen, not the system AOD. The AOD
 * service opens it when the screen turns off and when the user wakes
 * the phone — the clock shows without touching anything, like the
 * phone's own AOD.
 */
class AodModeActivity : ComponentActivity() {

    private var unlockReceiver: BroadcastReceiver? = null
    private var wasLockedOnStart: Boolean = false
    private var autoLaunched: Boolean = false
    private var dismissed: Boolean = false
    /** The one-shot timeout warning (Toast) was already shown once in
     *  this AOD session — the retry loop must not toast every 5 sec. */
    private var timeoutWarned: Boolean = false

    private fun isKeyguardLocked(): Boolean {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return km.isKeyguardLocked
    }

    private fun dismissToHome(goHome: Boolean) {
        if (dismissed) return
        dismissed = true
        if (goHome) {
            try {
                startActivity(
                    Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    },
                )
            } catch (_: Exception) {
                // Fallback to simply finishing the AOD task.
            }
        }
        finishAndRemoveTask()
    }

    /** The setup timeout ended on an auto-launched AOD. Turn the screen
     *  off for real (device admin lockNow) instead of only finishing —
     *  finishing leaves the lock screen on. Before turning it off,
     *  tell the service to ignore the screen-off that follows, or the
     *  service opens the AOD straight back (the loop). Then finish the
     *  activity too: without that, a later wake resumes this dismissed
     *  activity with dead taps instead of opening a fresh AOD.
     *
     *  Returns true when the screen is turning off (or the AOD is
     *  already dismissed), false when it could not — the caller retries
     *  after the same timeout, so a missing device admin does not leave
     *  the AOD on forever: grant the admin and the next attempt turns
     *  the screen off.
     *
     *  When the device admin is not active (or lockNow refuses), the
     *  screen CANNOT be turned off — no third-party app can do it
     *  without the admin. The old fallback finished to the lock screen,
     *  which is exactly what Jeetu does not want. So instead the AOD
     *  stays on and says what is missing, and the timeout keeps
     *  retrying. The AOD never exits to the lock screen on its own.
     *
     *  Before lockNow, the flags that can hold the screen on are
     *  dropped (FLAG_KEEP_SCREEN_ON, turn-screen-on) so nothing fights
     *  the sleep; if lockNow refuses they are put straight back so the
     *  AOD stays over the lock screen. */
    private fun timeoutTurnOff(): Boolean {
        if (dismissed) return true
        if (!AodDeviceAdminReceiver.isActive(this)) {
            if (!timeoutWarned) {
                timeoutWarned = true
                Toast.makeText(
                    this,
                    "Screen off ke liye device admin chahiye — AOD setup me 'Screen off after timeout' allow karo.",
                    Toast.LENGTH_LONG,
                ).show()
            }
            return false
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setTurnScreenOn(false)
        }
        AodService.suppressNextScreenOffLaunch()
        if (AodDeviceAdminReceiver.lockNow(this)) {
            dismissed = true
            finishAndRemoveTask()
            return true
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setTurnScreenOn(true)
        }
        if (!timeoutWarned) {
            timeoutWarned = true
            Toast.makeText(
                this,
                "Screen off nahi ho paya — AOD setup me 'Screen off after timeout' dobara allow karo.",
                Toast.LENGTH_LONG,
            ).show()
        }
        return false
    }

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
        autoLaunched = intent.getBooleanExtra(EXTRA_AUTO_LAUNCHED, false)
        if (autoLaunched) {
            window.attributes = window.attributes.apply { screenBrightness = 0.14f }
        }
        wasLockedOnStart = isKeyguardLocked()
        if (autoLaunched && !wasLockedOnStart) {
            dismissToHome(goHome = true)
            return
        }
        // v2.1: no widget id (opened by the AOD service) means the face
        // the user SET in the setup screen, not a fixed default.
        val widgetId = intent.getStringExtra(EXTRA_WIDGET_ID)
            ?: WidgetHubPrefs.aodFaceId(this)
        val widget = WidgetCatalog.byId(widgetId)
        if (widget == null) {
            finishAndRemoveTask()
            return
        }
        // Close when the user unlocks (fingerprint, face, or PIN/pattern):
        // dismiss AOD and go straight to Home without opening WidgetHub.
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_USER_PRESENT -> dismissToHome(goHome = true)
                    Intent.ACTION_SCREEN_ON -> {
                        if (wasLockedOnStart && !isKeyguardLocked()) {
                            dismissToHome(goHome = true)
                        }
                    }
                }
            }
        }
        unlockReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(
                    receiver, filter,
                    Context.RECEIVER_NOT_EXPORTED,
                )
            } else {
                registerReceiver(receiver, filter)
            }
        } catch (_: Exception) {
            // Unlock detection falls back to KeyguardManager checks.
        }
        setContent {
            AodModeScreen(
                widget = widget,
                autoLaunched = autoLaunched,
                watchUnlock = wasLockedOnStart || autoLaunched,
                isKeyguardLocked = { isKeyguardLocked() },
                onUnlocked = { dismissToHome(goHome = true) },
                onExit = { dismissToHome(goHome = autoLaunched) },
                onTimeout = { timeoutTurnOff() },
            )
        }
        isShowing = true
        // Smooth open: the whole window fades in over the lock screen
        // instead of cutting to the AOD (Jeetu: "smooth animation").
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
    }

    override fun onResume() {
        super.onResume()
        if ((wasLockedOnStart || autoLaunched) && !isKeyguardLocked()) {
            dismissToHome(goHome = true)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && (wasLockedOnStart || autoLaunched) && !isKeyguardLocked()) {
            dismissToHome(goHome = true)
        }
    }

    override fun onDestroy() {
        isShowing = false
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
        /** True when the AOD service opened this screen on wake (not
         *  the user tapping a widget): the setup timeout applies. */
        const val EXTRA_AUTO_LAUNCHED = "auto_launched"
        /** True while the AOD screen is visible. The service reads this
         *  so its screen-on handler does not relaunch the AOD the
         *  service itself just opened. Same process, so a plain var. */
        var isShowing: Boolean = false
    }
}

@Composable
private fun AodModeScreen(
    widget: WidgetInfo,
    autoLaunched: Boolean,
    watchUnlock: Boolean,
    isKeyguardLocked: () -> Boolean,
    onUnlocked: () -> Unit,
    onExit: () -> Unit,
    onTimeout: () -> Boolean,
) {
    val context = LocalContext.current
    var face by remember { mutableStateOf<Bitmap?>(null) }
    var musicState by remember { mutableStateOf(MediaControlService.state()) }
    var batteryInfo by remember { mutableStateOf(WidgetUtils.batteryState(context)) }
    val aodScale = remember { WidgetHubPrefs.aodClockScale(context) }
    val fadeIn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fadeIn.animateTo(1f, animationSpec = tween(350)) }
    // The clock bitmap is drawn off-thread and arrives after the window
    // opens, so it needs its own entrance — without this it pops in
    // abruptly once drawn (Jeetu: "smooth animation"). Runs once: the
    // face is redrawn every second, but the entrance must not repeat.
    val faceIn = remember { Animatable(0f) }
    var faceEntered by remember { mutableStateOf(false) }
    LaunchedEffect(face) {
        if (face != null && !faceEntered) {
            faceEntered = true
            faceIn.animateTo(1f, animationSpec = tween(450, easing = FastOutSlowInEasing))
        }
    }
    // Fast unlock poll (fingerprint / face unlock) so AOD dismisses to Home
    // immediately even before or without ACTION_USER_PRESENT.
    LaunchedEffect(watchUnlock) {
        if (!watchUnlock) return@LaunchedEffect
        while (true) {
            if (!isKeyguardLocked()) {
                onUnlocked()
                break
            }
            delay(250L)
        }
    }
    // Burn-in shift: every minute the face moves a few pixels, so the
    // same pixels are never lit for hours (other AOD apps do the same).
    var minutesShown by remember { mutableIntStateOf(0) }
    val shift = when (minutesShown % 4) {
        1 -> 8.dp to 6.dp
        2 -> (-6).dp to 8.dp
        3 -> (-8).dp to (-6).dp
        else -> 0.dp to 0.dp
    }
    // Auto-launched by the AOD service: turn the screen off after the
    // timeout the user picked in setup, so the phone can sleep. The
    // screen goes off with device admin lockNow — only finishing here
    // leaves the lock screen on and the AOD loops back (the bug).
    // Retry loop (2026-12-07): the old code tried once and gave up, so
    // a missing device admin left the AOD on forever. Now it shows a
    // tap-to-grant prompt on the AOD and tries again after the same
    // timeout — grant the admin and the next attempt turns it off.
    var adminPrompt by remember { mutableStateOf(false) }
    LaunchedEffect(autoLaunched) {
        if (!autoLaunched) return@LaunchedEffect
        val seconds = WidgetHubPrefs.aodTimeoutSec(context)
        if (seconds <= 0) return@LaunchedEffect
        while (true) {
            delay(seconds * 1_000L)
            if (onTimeout()) break
            adminPrompt = true
        }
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
            batteryInfo = WidgetUtils.batteryState(context)
            delay(1000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer { alpha = fadeIn.value }
            .clickable { onExit() },
        contentAlignment = Alignment.Center,
    ) {
        if (widget.id == "aod_music") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .graphicsLayer {
                        scaleX = aodScale
                        scaleY = aodScale
                    },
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
                        .graphicsLayer {
                            val grow = 0.94f + 0.06f * faceIn.value
                            alpha = faceIn.value
                            scaleX = aodScale * grow
                            scaleY = aodScale * grow
                        }
                        .offset { IntOffset(shift.first.roundToPx(), shift.second.roundToPx()) },
                )
            }
        }
        val dateText = remember(minutesShown) {
            SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date())
        }
        val (pct, charging) = batteryInfo
        val battLabel = if (charging) "⚡ $pct%" else "$pct%"
        Text(
            text = "$dateText  •  $battLabel",
            color = Color.White.copy(alpha = 0.42f),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .offset { IntOffset(shift.first.roundToPx(), shift.second.roundToPx()) },
        )
        // The timeout could not turn the screen off (device admin
        // missing or lockNow refused): a persistent tap-to-grant pill
        // on the AOD itself, so it can be fixed right here instead of
        // hunting through setup. Tapping it opens the system device
        // admin screen; granting it lets the next timeout retry turn
        // the screen off. Its own clickable swallows the tap, so the
        // Box tap-to-exit underneath does not fire.
        if (adminPrompt) {
            Text(
                text = "Screen off ke liye device admin chahiye — tap karo",
                color = Color.White.copy(alpha = 0.9f),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 84.dp, start = 32.dp, end = 32.dp)
                    .background(
                        Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(20.dp),
                    )
                    .clickable {
                        try {
                            context.startActivity(
                                AodDeviceAdminReceiver.activationIntent(context),
                            )
                        } catch (_: Exception) {
                            // No system page on this device.
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}
