package com.widgethub.app.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.widgethub.app.AodService
import com.widgethub.app.MediaControlService
import com.widgethub.app.WidgetHubPrefs

/**
 * v2.0 onboarding — splash first, then permission cards. This replaces
 * the v1.9 BatteryGateScreen, which blocked the whole app on ONE
 * permission before the user had seen anything (Jeetu: "permission
 * aise n lo"). Now: a light branded splash, then one short card per
 * permission the app really uses. Each card has Allow AND Skip, and
 * both work — Skip records the choice and moves on, the feature just
 * shows its normal permission state later. Nothing blocks app entry,
 * and a granted or skipped card is never asked again (change it later
 * from Profile > Permissions).
 */

// ------------------------------------------------------------------ splash

/** Light branded splash: logo + name + tagline. Shows briefly while the
 *  app finishes starting; no heavy work happens behind it. */
@Composable
fun SplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            WidgetHubLogo(modifier = Modifier.size(96.dp))
            Spacer(Modifier.height(20.dp))
            Text(
                "WidgetHub",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Smart Widgets, Better You",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(
                color = WidgetHubPurple,
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
            )
        }
    }
}

// ------------------------------------------------------- permission cards

/** One permission the app really uses. Runtime permissions go through
 *  the system prompt; special access opens its system settings page.
 *  minSdk hides cards that do not apply on this phone. */
data class OnboardPermission(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val line: String,
    val minSdk: Int = 1,
    val runtimePermission: String? = null,
    val settingsAction: String? = null,
    val isGranted: (Context) -> Boolean,
)

private fun runtimeGranted(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) ==
        PackageManager.PERMISSION_GRANTED

/** The photo permission for this Android version (same rule as
 *  WidgetUtils.photoPermission, duplicated so this file stays
 *  self-contained). */
fun onboardPhotoPermission(): String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

/** The cards, in the order they are shown. Only permissions the code
 *  really uses — verified against WidgetCatalog + the widgets:
 *  notification access (music control), battery exemption (clock tick),
 *  exact alarms (per-minute tick + timers), display over other apps
 *  (v2.1: the AOD service needs it to open the AOD screen when the
 *  screen turns off), photos (Photo Frame), calendar (Today's
 *  Schedule), Bluetooth (Bluetooth toggle), activity recognition
 *  (Steps). Deliberately NOT here: contacts (only Quick Dial needs
 *  it), location (optional — default city needs none), camera (only
 *  Torch), write settings (only Brightness), usage access (only Screen
 *  Time), POST_NOTIFICATIONS (step-service notices only). Those are
 *  all asked by the permission-first Add flow when the widget that
 *  needs them is added, or from Profile > Permissions. */
fun onboardPermissions(context: Context): List<OnboardPermission> = listOf(
    OnboardPermission(
        key = "notifications",
        icon = Icons.Filled.Notifications,
        title = "Notifications",
        line = "Music widgets control Spotify and YT Music.",
        settingsAction = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
        isGranted = { MediaControlService.isListenerEnabled(it) },
    ),
    OnboardPermission(
        key = "battery",
        icon = Icons.Filled.BatteryChargingFull,
        title = "Background running",
        line = "Keeps clocks ticking when the phone is idle.",
        settingsAction = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        isGranted = { ctx ->
            try {
                val power = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
                power.isIgnoringBatteryOptimizations(ctx.packageName)
            } catch (_: Exception) {
                false
            }
        },
    ),
    OnboardPermission(
        key = "exact_alarm",
        icon = Icons.Filled.Schedule,
        title = "Exact alarms",
        line = "Clocks tick every minute, timers ring on time.",
        settingsAction = Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        isGranted = { ctx ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) true
            else {
                try {
                    val alarm = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    alarm.canScheduleExactAlarms()
                } catch (_: Exception) {
                    false
                }
            }
        },
    ),
    OnboardPermission(
        key = "aod_overlay",
        icon = Icons.Filled.Visibility,
        title = "Display over other apps",
        line = "Lets WidgetHub show your AOD clock when the screen turns off.",
        settingsAction = Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        isGranted = { AodService.isOverlayGranted(it) },
    ),
    OnboardPermission(
        key = "photos",
        icon = Icons.Filled.Image,
        title = "Photos",
        line = "Photo Frame shows your own pictures.",
        runtimePermission = onboardPhotoPermission(),
        isGranted = { runtimeGranted(it, onboardPhotoPermission()) },
    ),
    OnboardPermission(
        key = "calendar",
        icon = Icons.Filled.CalendarMonth,
        title = "Calendar",
        line = "Today's Schedule shows your events.",
        runtimePermission = Manifest.permission.READ_CALENDAR,
        isGranted = { runtimeGranted(it, Manifest.permission.READ_CALENDAR) },
    ),
    OnboardPermission(
        key = "bluetooth",
        icon = Icons.Filled.Bluetooth,
        title = "Bluetooth",
        line = "Bluetooth toggle needs this to switch.",
        minSdk = Build.VERSION_CODES.S,
        runtimePermission = Manifest.permission.BLUETOOTH_CONNECT,
        isGranted = { runtimeGranted(it, Manifest.permission.BLUETOOTH_CONNECT) },
    ),
    OnboardPermission(
        key = "steps",
        icon = Icons.Filled.DirectionsWalk,
        title = "Step counting",
        line = "Steps widgets count your daily steps.",
        minSdk = Build.VERSION_CODES.Q,
        runtimePermission = Manifest.permission.ACTIVITY_RECOGNITION,
        isGranted = { runtimeGranted(it, Manifest.permission.ACTIVITY_RECOGNITION) },
    ),
)

/** True when the onboarding screen still has anything to ask: not done
 *  yet, and at least one card is neither granted nor skipped. */
fun needsOnboarding(context: Context): Boolean {
    if (WidgetHubPrefs.onboardingDone(context)) return false
    return onboardPermissions(context).any {
        it.minSdk <= Build.VERSION.SDK_INT &&
            !it.isGranted(context) &&
            !WidgetHubPrefs.onboardSkipped(context, it.key)
    }
}

private fun openSpecialSettings(context: Context, action: String) {
    val intent = Intent(action).apply {
        // The battery, exact-alarm and overlay pages open this app's own
        // entry directly when the intent carries the package Uri; the
        // notification-listener page is a plain list and takes no Uri.
        if (action == Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS ||
            action == Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM ||
            action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION
        ) {
            data = Uri.parse("package:${context.packageName}")
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        // No system page on this device — the card just stays.
    }
}

/**
 * The permission-cards screen.
 *
 * reviewMode = false (first run): only undecided cards are shown; the
 * screen closes itself (onDone) once nothing is left to ask.
 * reviewMode = true (opened from Profile): every card is shown with
 * its current state — granted cards show "Granted", skipped cards show
 * "Skipped" and still offer Allow to change the decision.
 */
@Composable
fun PermissionCardsScreen(
    reviewMode: Boolean = false,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }
    // Re-check on every return from a system settings page, so a card
    // granted there flips to Granted without reopening the screen. A
    // special card the user opened and came back from WITHOUT granting
    // counts as skipped — they saw the page and chose not to grant, so
    // it must not nag again. (The runtime-permission dialog has its own
    // result callback below, so this observer only watches the
    // settings-page flow via pendingSpecialKey.)
    var pendingSpecialKey by remember { mutableStateOf<String?>(null) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
                val key = pendingSpecialKey
                if (key != null) {
                    val card = onboardPermissions(context)
                        .firstOrNull { it.key == key }
                    if (card == null || card.isGranted(context)) {
                        pendingSpecialKey = null
                    } else {
                        WidgetHubPrefs.setOnboardSkipped(context, key, true)
                        pendingSpecialKey = null
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var pendingRuntimeKey by remember { mutableStateOf<String?>(null) }
    val runtimeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val key = pendingRuntimeKey
        pendingRuntimeKey = null
        if (key != null && !granted) {
            // Denied = a decision too: record the skip so the card is
            // never asked again on the next app open.
            WidgetHubPrefs.setOnboardSkipped(context, key, true)
        }
        refreshTick++
    }

    val cards = remember(refreshTick) {
        onboardPermissions(context).filter { it.minSdk <= Build.VERSION.SDK_INT }
    }
    val undecided = cards.filter {
        !it.isGranted(context) && !WidgetHubPrefs.onboardSkipped(context, it.key)
    }

    // First run: nothing left to ask — close without showing an empty screen.
    if (!reviewMode && undecided.isEmpty()) {
        LaunchedEffect(Unit) { onDone() }
        return
    }
    val shown = if (reviewMode) cards else undecided

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(top = 28.dp, bottom = 8.dp)) {
                Text(
                    if (reviewMode) "Permissions" else "A few permissions",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Only what you need. Skip anything — you can change it later in Profile.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                )
            }
        }
        items(shown, key = { it.key }) { card ->
            val granted = card.isGranted(context)
            val skipped = WidgetHubPrefs.onboardSkipped(context, card.key)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        card.icon,
                        contentDescription = null,
                        tint = brightenForDark(WidgetHubPurple),
                        modifier = Modifier.size(28.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(card.title, fontWeight = FontWeight.Bold)
                        Text(
                            card.line,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        )
                        if (granted) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Granted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF34D399),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        } else if (skipped) {
                            Text(
                                "Skipped",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    if (!granted) {
                        Column(horizontalAlignment = Alignment.End) {
                            Button(
                                onClick = {
                                    card.runtimePermission?.let { perm ->
                                        pendingRuntimeKey = card.key
                                        runtimeLauncher.launch(perm)
                                    } ?: card.settingsAction?.let { action ->
                                        pendingSpecialKey = card.key
                                        openSpecialSettings(context, action)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WidgetHubPurple,
                                ),
                                shape = RoundedCornerShape(50),
                            ) {
                                Text("Allow", fontWeight = FontWeight.Bold)
                            }
                            // Skip records the decision and moves on — the
                            // card disappears (first run) or flips to
                            // "Skipped" (review mode). The feature that
                            // needs it shows its normal permission state.
                            TextButton(
                                onClick = {
                                    WidgetHubPrefs.setOnboardSkipped(context, card.key, true)
                                    refreshTick++
                                },
                            ) {
                                Text(
                                    "Skip",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    // Continue without deciding the rest: everything still
                    // undecided counts as skipped, so nothing nags again.
                    undecided.forEach {
                        WidgetHubPrefs.setOnboardSkipped(context, it.key, true)
                    }
                    onDone()
                },
                colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(
                    if (reviewMode) "Done" else "Continue",
                    fontWeight = FontWeight.Bold,
                    fontSize = MaterialTheme.typography.titleMedium.fontSize,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
