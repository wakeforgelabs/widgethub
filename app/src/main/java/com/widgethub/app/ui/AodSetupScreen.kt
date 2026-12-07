package com.widgethub.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.widgethub.app.AodDeviceAdminReceiver
import com.widgethub.app.AodModeActivity
import com.widgethub.app.AodService
import com.widgethub.app.Category
import com.widgethub.app.MediaControlService
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetInfo

/**
 * v2.1: AOD setup — the "set" Jeetu asked for, like other AOD apps.
 *
 * The flow other AOD apps use (Always On AMOLED and friends): pick a
 * clock face, grant "Display over other apps", turn the service on —
 * then the chosen face appears on its own when the screen turns off.
 * That is what this screen does:
 *  1. Face picker — all 48 clock faces (AOD + CLOCK), tap to choose.
 *  2. Permissions — overlay (required: without it Android blocks the
 *     service from opening the AOD screen when the phone wakes), battery
 *     exemption (keeps the service alive), notification access
 *     (optional: only for showing notifications on the AOD later),
 *     screen off (device admin — lets the timeout turn the screen off,
 *     and pauses face unlock so the screen never brightens for it in
 *     the dark).
 *  3. Timeout — how long the AOD stays on before the screen sleeps.
 *  4. Set AOD — saves the face, starts the service, and the AOD is on.
 *     The on/off switch at the top turns it off again.
 *
 * Honest note, shown on the screen: this is WidgetHub own AOD-style
 * screen, not the system Always On Display — Android gives no
 * third-party app the hardware always-on mode. The screen stays on,
 * dimmed, with a black clock, so it uses more battery than the system
 * AOD. If Android or the phone maker kills the service, the AOD stops
 * appearing until the app is opened again.
 */
@Composable
fun AodSetupScreen(
    preselectId: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = true,
    onFaceClick: ((WidgetInfo) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // v2.1: every clock face, not just the AOD category (Jeetu:
    // "jitni bhi clock hai sab me AOD ka option do") — 48 faces: the
    // 23 AOD faces + the 25 bitmap CLOCK faces. date_day is the one
    // exception: it is text, not a bitmap face, so AOD Mode would show
    // a blank black screen for it. aod_music stays: AOD Mode shows its
    // now-playing view instead of a face bitmap.
    val allFaces = remember {
        WidgetCatalog.all.filter {
            (it.category == Category.AOD || it.category == Category.CLOCK) &&
                it.id != "date_day"
        }
    }
    val digitalFaces = remember(allFaces) {
        allFaces.filter { it.id in WidgetCatalog.DIGITAL_CLOCK_IDS }
    }
    val analogFaces = remember(allFaces) {
        allFaces.filter {
            it.id !in WidgetCatalog.DIGITAL_CLOCK_IDS &&
                (it.id.contains("analog") || it.id == "line_clock")
        }
    }
    val otherAodFaces = remember(allFaces, digitalFaces, analogFaces) {
        val used = (digitalFaces + analogFaces).map { it.id }.toSet()
        allFaces.filter { it.id !in used }
    }
    var selectedId by remember(preselectId) {
        mutableStateOf(
            preselectId?.takeIf { id -> allFaces.any { it.id == id } }
                ?: WidgetHubPrefs.aodFaceId(context),
        )
    }
    val selectedFace = remember(selectedId, allFaces) {
        allFaces.firstOrNull { it.id == selectedId } ?: allFaces.firstOrNull()
    }
    var timeoutSec by remember {
        mutableIntStateOf(WidgetHubPrefs.aodTimeoutSec(context))
    }
    var clockScale by remember {
        mutableFloatStateOf(WidgetHubPrefs.aodClockScale(context))
    }
    var aodOn by remember { mutableStateOf(WidgetHubPrefs.isAodEnabled(context)) }
    var confirmText by remember { mutableStateOf("") }

    // Recomputed on every resume (refreshTick), so a permission granted
    // in Settings flips to Granted when the user comes back.
    val overlayGranted = remember(refreshTick) { AodService.isOverlayGranted(context) }
    val batteryGranted = remember(refreshTick) {
        try {
            val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            power.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Exception) {
            false
        }
    }
    val notificationsGranted = remember(refreshTick) {
        MediaControlService.isListenerEnabled(context)
    }
    val deviceAdminGranted = remember(refreshTick) {
        AodDeviceAdminReceiver.isActive(context)
    }

    fun openOverlaySettings() {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        } catch (_: Exception) {
            // No system page on this device.
        }
    }

    fun openBatterySettings() {
        try {
            context.startActivity(
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        } catch (_: Exception) {
            // No system page on this device.
        }
    }

    fun openNotificationSettings() {
        try {
            context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        } catch (_: Exception) {
            // No system page on this device.
        }
    }

    fun openDeviceAdminSettings() {
        try {
            context.startActivity(AodDeviceAdminReceiver.activationIntent(context))
        } catch (_: Exception) {
            // No system page on this device.
        }
    }

    fun setAod() {
        if (!overlayGranted) {
            confirmText = "Grant Display over other apps first — without it the AOD cannot appear when you wake the phone."
            openOverlaySettings()
            return
        }
        WidgetHubPrefs.setAodFaceId(context, selectedId)
        WidgetHubPrefs.setAodTimeoutSec(context, timeoutSec)
        WidgetHubPrefs.setAodClockScale(context, clockScale)
        WidgetHubPrefs.setAodEnabled(context, true)
        aodOn = true
        AodService.start(context)
        val facePaused = AodDeviceAdminReceiver.setFaceUnlockDisabled(context, true)
        confirmText = if (facePaused) {
            "AOD set — wake your phone and the chosen clock shows; it turns off again after the timeout. Face unlock is paused while AOD is on, so the screen never brightens for it."
        } else {
            "AOD set — but face unlock could not be paused, so the screen may still brighten for face lock. Allow 'Screen off after timeout' once and press Set AOD again."
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = if (showBackButton) 8.dp else 16.dp),
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
                Text(
                    "Always On Display",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                )
                Spacer(Modifier.weight(1f))
                Switch(
                    checked = aodOn,
                    onCheckedChange = { on ->
                        if (on) {
                            setAod()
                        } else {
                            WidgetHubPrefs.setAodEnabled(context, false)
                            aodOn = false
                            AodService.stop(context)
                            AodDeviceAdminReceiver.setFaceUnlockDisabled(context, false)
                            confirmText = "AOD turned off. Face unlock is back on."
                        }
                    },
                )
            }
            Text(
                "Choose a clock face for your lock screen",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }

        // Live selected AOD stage
        if (selectedFace != null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.Black)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0A0A0C))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            PreviewImage(
                                drawableRes = selectedFace.previewRes,
                                contentDescription = selectedFace.name,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = clockScale
                                        scaleY = clockScale
                                    },
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                selectedFace.name,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                if (aodOn) "Active • ${if (timeoutSec >= 60) "1 min" else "$timeoutSec sec"}" else "Tap Set AOD to activate",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (aodOn) Color(0xFF34D399) else Color.White.copy(alpha = 0.6f),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(context, AodModeActivity::class.java).apply {
                                        putExtra(AodModeActivity.EXTRA_WIDGET_ID, selectedId)
                                    },
                                )
                            },
                            shape = RoundedCornerShape(50),
                        ) {
                            Text("Preview", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Separate AOD Sections: Digital Clocks, Analog Clocks, Date/Music/More
        listOf(
            "Digital Clocks" to digitalFaces,
            "Analog Clocks" to analogFaces,
            "Date, Music & More" to otherAodFaces,
        ).forEach { (sectionTitle, sectionList) ->
            if (sectionList.isNotEmpty()) {
                item(key = "hdr_$sectionTitle") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        Text(
                            sectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${sectionList.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                        )
                    }
                }
                item(key = "row_$sectionTitle") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(sectionList, key = { it.id }) { face ->
                            val selected = selectedId == face.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(106.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(106.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) WidgetHubPurple
                                            else MaterialTheme.colorScheme.outline,
                                            shape = RoundedCornerShape(14.dp),
                                        )
                                        .clickable {
                                            selectedId = face.id
                                            onFaceClick?.invoke(face)
                                        }
                                        .padding(8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    PreviewImage(
                                        drawableRes = face.previewRes,
                                        contentDescription = face.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    face.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Permissions.
        item {
            Text(
                "Permissions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AodPermissionRow(
                        title = "Display over other apps",
                        detail = "Required — without it Android blocks the AOD from opening when the screen turns off.",
                        granted = overlayGranted,
                        onAllow = { openOverlaySettings() },
                    )
                    AodPermissionRow(
                        title = "Background running",
                        detail = "Keeps the AOD service alive when the phone is idle. Allowing it does not harm the phone or the battery.",
                        granted = batteryGranted,
                        onAllow = { openBatterySettings() },
                    )
                    AodPermissionRow(
                        title = "Notification access (optional)",
                        detail = "Only for showing notifications on the AOD later. The clock works without it.",
                        granted = notificationsGranted,
                        onAllow = { openNotificationSettings() },
                    )
                    AodPermissionRow(
                        title = "Screen off after timeout",
                        detail = "Lets the AOD turn the screen off, and pauses face unlock so the screen never brightens for it in the dark. Without it the timeout just shows the lock screen and face lock still brightens.",
                        granted = deviceAdminGranted,
                        onAllow = { openDeviceAdminSettings() },
                    )
                }
            }
        }

        // Face unlock — paused while the AOD is on, so the lock screen
        // never brightens to see the face in the dark. Research
        // (2026-12-07): the bright flash IS face unlock, and it starts
        // the moment the screen turns on — before any AOD can cover
        // the lock screen. Pausing it is the only way an app can stop
        // it; it comes back on the lock screen after the AOD is tapped,
        // and when the AOD is off. Needs the device admin above.
        item {
            Text(
                "Face unlock pauses while AOD is on",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "The bright flash in the dark is face unlock lighting up your face. While AOD is on, face unlock is paused — the phone unlocks with fingerprint or PIN. It comes back on the lock screen after you tap the AOD, and when AOD is off.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }

        // Timeout — how long the AOD stays on before the screen turns
        // off. Touch-only (2026-12-07): the AOD opens only when the
        // user wakes the phone, so this is also how long it shows after
        // a wake before it turns the screen off again.
        item {
            Text(
                "Timeout",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(5 to "5 sec", 10 to "10 sec", 15 to "15 sec", 30 to "30 sec", 60 to "1 min").forEach { (sec, label) ->
                    val selected = timeoutSec == sec
                    OutlinedButton(
                        onClick = { timeoutSec = sec },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (selected) WidgetHubPurple else Color.Transparent,
                            contentColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
            Text(
                "The AOD turns the screen off after this long. Wake the phone to show it again.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }

        // Set + Test.
        item {
            Button(
                onClick = { setAod() },
                colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text("Set AOD", fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.titleMedium.fontSize)
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    context.startActivity(
                        Intent(context, AodModeActivity::class.java).apply {
                            putExtra(AodModeActivity.EXTRA_WIDGET_ID, selectedId)
                        },
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text("Test now — show this face", fontWeight = FontWeight.Bold)
            }
            if (confirmText.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    confirmText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (aodOn) Color(0xFF34D399)
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Honest note: this is WidgetHub own AOD-style screen, not " +
                    "the system Always On Display. The real one is hardware " +
                    "— the display lights only the clock pixels and refreshes " +
                    "once a second — and no app can do that; this one keeps " +
                    "the screen on dimly with a black clock, so it uses more " +
                    "battery than the system AOD. If Android or your phone " +
                    "maker stops the service, the AOD stops appearing until " +
                    "you open the app again. The AOD only appears when you " +
                    "wake the phone (touch or power button) — it never turns " +
                    "on by itself, so it stays off in the dark. Face unlock " +
                    "is paused while AOD is on, so the screen never brightens " +
                    "for it; it comes back on the lock screen after you tap " +
                    "the AOD. With Screen off allowed, the timeout turns the " +
                    "screen off; waking the phone shows the AOD again, and " +
                    "tapping it shows the lock screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AodPermissionRow(
    title: String,
    detail: String,
    granted: Boolean,
    onAllow: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (title.contains("Display")) Icons.Filled.Visibility
            else if (title.contains("Background")) Icons.Filled.BatteryChargingFull
            else if (title.contains("Screen off")) Icons.Filled.Lock
            else Icons.Filled.Notifications,
            contentDescription = null,
            tint = brightenForDark(WidgetHubPurple),
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                detail,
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
            }
        }
        if (!granted) {
            Button(
                onClick = onAllow,
                colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                shape = RoundedCornerShape(50),
            ) {
                Text("Allow", fontWeight = FontWeight.Bold)
            }
        }
    }
}
