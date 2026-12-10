package com.widgethub.app.ui

import android.Manifest
import android.app.AlarmManager
import android.app.AppOpsManager
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.widgethub.app.AodService
import com.widgethub.app.BuildConfig
import com.widgethub.app.Category
import com.widgethub.app.MediaControlService
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetInfo

private const val REMOVE_MANUAL_TEXT =
    "Android does not let an app delete a widget from the home screen " +
        "directly, so this app cannot remove it for you.\n\n" +
        "Remove it manually:\n" +
        "1. Long-press the widget on your home screen\n" +
        "2. Tap Remove"

/**
 * Library tab: two top tabs —
 *  1. "In Use" (active AOD face + live home-screen widgets)
 *  2. "Favorites" (hearted widgets)
 */
@Composable
fun MyWidgetsScreen(
    themeBg: Color,
    onWidgetClick: (WidgetInfo) -> Unit,
    // Opens the AOD setup overlay (the AOD tab was removed 2026-12-07;
    // AOD now lives in the clock widgets' detail screens).
    onOpenAodSetup: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedTopTab by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var removeWidget by remember { mutableStateOf<WidgetInfo?>(null) }

    val aodEnabled = remember(refreshTick) { WidgetHubPrefs.isAodEnabled(context) }
    val aodFace = remember(refreshTick) { WidgetCatalog.byId(WidgetHubPrefs.aodFaceId(context)) }
    val aodTimeoutSec = remember(refreshTick) { WidgetHubPrefs.aodTimeoutSec(context) }

    val added: List<Pair<WidgetInfo, Int>> = remember(refreshTick) {
        val manager = AppWidgetManager.getInstance(context)
        WidgetCatalog.all.mapNotNull { widget ->
            val count = try {
                manager.getAppWidgetIds(widget.componentName(context)).size
            } catch (_: Exception) {
                0
            }
            if (count > 0) widget to count else null
        }
    }
    val favorites: List<WidgetInfo> = remember(refreshTick) {
        WidgetHubPrefs.favorites(context).mapNotNull { WidgetCatalog.byId(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(themeBg),
    ) {
        // Same header as the Home gallery: bare orb + big white title.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
        ) {
            WidgetHubLogo(modifier = Modifier.size(52.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                "Library",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
            )
        }
        // Same pill tabs as the Home chips — the old TabRow looked
        // like a different app.
        val activeCount = added.sumOf { it.second } + if (aodEnabled) 1 else 0
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
        ) {
            LibraryTabPill("In Use ($activeCount)", selectedTopTab == 0) { selectedTopTab = 0 }
            LibraryTabPill("Favorites (${favorites.size})", selectedTopTab == 1) { selectedTopTab = 1 }
        }

        if (selectedTopTab == 0) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Spacer(Modifier.height(4.dp)) }
                if (aodEnabled && aodFace != null) {
                    item {
                        val timeoutLabel = if (aodTimeoutSec >= 60) "1 min" else "$aodTimeoutSec sec"
                        LibraryItemCard(
                            drawableRes = aodFace.previewRes,
                            title = "AOD • ${aodFace.name}",
                            subtitle = "Active on lock screen • $timeoutLabel",
                            subtitleColor = Color(0xFF34D399),
                            onClick = { onOpenAodSetup() },
                            trailing = {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF2B1416))
                                        .clickable {
                                            WidgetHubPrefs.setAodEnabled(context, false)
                                            AodService.stop(context)
                                            refreshTick++
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        "Turn Off",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFF87171),
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            },
                        )
                    }
                }
                if (added.isEmpty() && !aodEnabled) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Text(
                                    "Nothing in use yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Add a widget from Home or turn on AOD from any clock widget.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
                items(added, key = { it.first.id }) { (widget, count) ->
                    LibraryItemCard(
                        drawableRes = widget.previewRes,
                        title = widget.name,
                        subtitle = "$count active • ${widget.category.label} • ${widget.sizeLabel}",
                        onClick = { onWidgetClick(widget) },
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFF2B1416))
                                    .clickable { removeWidget = widget }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Text(
                                    "Remove",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFF87171),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        },
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Spacer(Modifier.height(4.dp)) }
                if (favorites.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(24.dp)) {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFFEC4899),
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "No favorites yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Tap the heart on any widget to save it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
                items(favorites, key = { it.id }) { widget ->
                    LibraryItemCard(
                        drawableRes = widget.previewRes,
                        title = widget.name,
                        subtitle = "${widget.category.label} • ${widget.sizeLabel}",
                        onClick = { onWidgetClick(widget) },
                        trailing = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFEA580C))
                                        .clickable { onWidgetClick(widget) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        "Add",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            WidgetHubPrefs.setFavorite(context, widget.id, false)
                                            refreshTick++
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Filled.Favorite,
                                        contentDescription = "Remove favorite",
                                        tint = Color(0xFFEC4899),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                    )
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    removeWidget?.let { widget ->
        AlertDialog(
            onDismissRequest = { removeWidget = null },
            title = { Text("Remove “${widget.name}”?") },
            text = { Text(REMOVE_MANUAL_TEXT) },
            confirmButton = {
                TextButton(onClick = { removeWidget = null }) { Text("Got it") }
            },
        )
    }
}

/** Pill tab for the Library, same look as the Home category chips. */
@Composable
private fun LibraryTabPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(
                if (selected) Color(0xFFEA580C)
                else Color(0xFF1C1C1F),
            )
            .then(
                if (!selected) Modifier.border(1.dp, Color(0xFF2C2C32), shape)
                else Modifier,
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (selected) Color.White else Color(0xFFD4D4D8),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun LibraryItemCard(
    drawableRes: Int,
    title: String,
    subtitle: String,
    subtitleColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
    onClick: () -> Unit,
    trailing: @Composable () -> Unit,
) {
    // Frosted-glass row, same language as the Home gallery cards.
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GlassBackgroundBrush)
            .border(1.5.dp, GlassBorderBrush, shape)
            .clickable { onClick() },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF09090B))
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                PreviewImage(
                    drawableRes = drawableRes,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = subtitleColor, maxLines = 1)
            }
            Spacer(Modifier.width(8.dp))
            trailing()
        }
        // Soft top gloss.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.16f),
                        0.35f to Color.Transparent,
                    ),
                ),
        )
    }
}

/**
 * Favorites tab: hearted widgets (WidgetHubPrefs.favorites()).
 * Tapping one opens its detail screen.
 */
@Composable
fun FavoritesScreen(
    themeBg: Color,
    onWidgetClick: (WidgetInfo) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val favorites: List<WidgetInfo> = remember(refreshTick) {
        WidgetHubPrefs.favorites(context).mapNotNull { WidgetCatalog.byId(it) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(themeBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            // Same header as the Home gallery: bare orb + big white title.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                WidgetHubLogo(modifier = Modifier.size(52.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "Favorites",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Tap the heart on any widget's detail screen to pin it here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }
        if (favorites.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = Color(0xFFDB2777),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "No favorites yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Heart a widget and it will show up here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
        items(favorites, key = { it.id }) { widget ->
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onWidgetClick(widget) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(widget.name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${widget.category.label}  •  ${widget.sizeLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                    }
                    Icon(
                        Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = Color(0xFFDB2777),
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private data class PermissionStatus(
    val label: String,
    val detail: String,
    val granted: Boolean,
    val runtimePermission: String? = null,
    val settingsAction: String? = null,
)

/**
 * Profile tab: About (version, widget + category counts), a link
 * to Settings, and a permissions status list — each row shows
 * granted / not granted, with a button to grant it or open settings.
 */
@Composable
fun ProfileScreen(
    themeBg: Color,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    // v2.1: opens the AOD setup screen (face picker + Set + service).
    onOpenAodSetup: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var refreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val singlePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { refreshTick++ }

    val photoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    fun runtimeGranted(perm: String): Boolean =
        ContextCompat.checkSelfPermission(context, perm) ==
            PackageManager.PERMISSION_GRANTED

    fun usageAccessGranted(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            ) == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    // v1.9: battery-optimizations exemption — the same grant the app-open
    // gate asks for. Recomputed on every resume (refreshTick).
    fun batteryOptGranted(): Boolean {
        return try {
            val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            power.isIgnoringBatteryOptimizations(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    // v2.0: exact-alarm permission — the same grant the onboarding
    // cards ask for. Below Android 12 exact alarms are always allowed.
    fun exactAlarmGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return try {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            alarm.canScheduleExactAlarms()
        } catch (_: Exception) {
            false
        }
    }

    // Recomputed on every resume (refreshTick) so statuses stay true.
    val statuses = remember(refreshTick) {
        listOf(
        PermissionStatus(
            label = "Background running",
            detail = "Lets the clock keep ticking when the phone is idle. Without it, clocks can freeze.",
            granted = batteryOptGranted(),
            settingsAction = Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        ),
        PermissionStatus(
            label = "Exact alarms",
            detail = "Lets clocks tick every minute and timers ring on time.",
            granted = exactAlarmGranted(),
            settingsAction = Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
        ),
        PermissionStatus(
            label = "Display over other apps",
            detail = "Lets the Always On Display clock show when the screen turns off.",
            granted = AodService.isOverlayGranted(context),
            settingsAction = Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        ),
        PermissionStatus(
            label = "Bluetooth",
            detail = "Needed for the Bluetooth toggle widget to switch Bluetooth.",
            granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runtimeGranted(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                true
            },
            runtimePermission = Manifest.permission.BLUETOOTH_CONNECT,
        ),
        PermissionStatus(
            label = "Notification access",
            detail = "Lets music widgets control Spotify / YT Music that is already playing.",
            granted = MediaControlService.isListenerEnabled(context),
            settingsAction = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS,
        ),
        PermissionStatus(
            label = "Step counting",
            detail = "Activity recognition — without it the Steps widgets stay at 0.",
            granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runtimeGranted(Manifest.permission.ACTIVITY_RECOGNITION)
            } else {
                true
            },
            runtimePermission = Manifest.permission.ACTIVITY_RECOGNITION,
        ),
        PermissionStatus(
            label = "Usage access",
            detail = "Needed for the Screen Time widget's real screen-on time.",
            granted = usageAccessGranted(),
            settingsAction = Settings.ACTION_USAGE_ACCESS_SETTINGS,
        ),
        PermissionStatus(
            label = "Contacts",
            detail = "Needed to pick a contact for the Quick Dial widget.",
            granted = runtimeGranted(Manifest.permission.READ_CONTACTS),
            runtimePermission = Manifest.permission.READ_CONTACTS,
        ),
        PermissionStatus(
            label = "Calendar",
            detail = "Needed for the Today's Schedule widget.",
            granted = runtimeGranted(Manifest.permission.READ_CALENDAR),
            runtimePermission = Manifest.permission.READ_CALENDAR,
        ),
        PermissionStatus(
            label = "Photos",
            detail = "Needed for the Photo Frame widget.",
            granted = runtimeGranted(photoPermission),
            runtimePermission = photoPermission,
        ),
        PermissionStatus(
            label = "Camera",
            detail = "Needed for the Torch widget (the flashlight is part of the camera).",
            granted = runtimeGranted(Manifest.permission.CAMERA),
            runtimePermission = Manifest.permission.CAMERA,
        ),
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(themeBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            // Same header as the Home gallery: bare orb + big white title.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                WidgetHubLogo(modifier = Modifier.size(52.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "Profile",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                )
            }
        }
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WidgetHubLogo(modifier = Modifier.size(48.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("WidgetHub", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "${WidgetCatalog.all.size} transparent home-screen widgets in " +
                            "${Category.values().size} categories.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Settings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Settings")
                    }
                }
            }
        }
        // v2.1: Always On Display — pick a face, Set it, and the clock
        // shows on the lock screen when the screen turns off.
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Always On Display",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Set a clock face that shows on the lock screen when the screen turns off.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onOpenAodSetup, modifier = Modifier.fillMaxWidth()) {
                        Text("Set up Always On Display")
                    }
                }
            }
        }
        // Credit row — small and tasteful, NOT a banner: one clean, light
        // line under the About section.
        item {
            Text(
                "Designed & Created by Muse AI  •  WidgetHub ${BuildConfig.VERSION_NAME}  •  ${WidgetCatalog.all.size} widgets",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item {
            Text(
                "Permissions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
            Text(
                "Grant only what you need — each widget asks for its own " +
                    "permissions before it is added.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onOpenPermissions,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Review permissions")
            }
        }
        items(statuses) { status ->
            GlassCard(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        if (status.granted) Icons.Filled.Check else Icons.Filled.Warning,
                        contentDescription = null,
                        tint = if (status.granted) Color(0xFF34D399) else Color(0xFFFBBF24),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(status.label, fontWeight = FontWeight.SemiBold)
                        Text(
                            status.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        )
                        Text(
                            if (status.granted) "Granted" else "Not granted",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status.granted) Color(0xFF34D399) else Color(0xFFFBBF24),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    if (!status.granted) {
                        TextButton(
                            onClick = {
                                status.runtimePermission?.let {
                                    singlePermissionLauncher.launch(it)
                                } ?: status.settingsAction?.let { action ->
                                    try {
                                        // v1.9: the battery request page
                                        // needs the package Uri to open
                                        // this app's entry directly. Same
                                        // for the overlay page (v2.1 AOD).
                                        val intent = Intent(action)
                                        if (action == Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS ||
                                            action == Settings.ACTION_MANAGE_OVERLAY_PERMISSION
                                        ) {
                                            intent.data = Uri.parse("package:${context.packageName}")
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        // No system page — status stays as-is.
                                    }
                                }
                            },
                        ) { Text("Grant") }
                    }
                }
            }
        }
        item {
            Text(
                "Honest limits: steps need a hardware step sensor; Wi-Fi and " +
                    "Bluetooth open the real settings panel (Android does not " +
                    "let an app switch them directly); music widgets only " +
                    "control what is already playing in Spotify / YT Music — " +
                    "if nothing is playing, tapping a music widget opens " +
                    "your phone's music app.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.padding(bottom = 16.dp),
            )
        }
    }
}
