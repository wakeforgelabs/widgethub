package com.widgethub.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.widgethub.app.MediaControlService
import com.widgethub.app.StepCounterService
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Settings screen (v1.2): accent picker + text-size slider (kept working
 * — they affect widget previews via prefs), bokeh theme picker (3
 * themes), weather city, steps goal, torch/photo permission cards, and
 * the notification-access card (status re-checked on resume).
 *
 * No music-source UI here any more: WidgetHub no longer plays music
 * itself (the old music-source key is deleted), so there is
 * nothing to choose. Music widgets only control what is already
 * playing in Spotify / YT Music.
 */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    accent: Color,
    textScale: Float,
    onAccentChange: (Color) -> Unit,
    onTextScaleChange: (Float) -> Unit,
    themeId: String,
    onThemeChange: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { WidgetHubPrefs.prefs(context) }

    var city by remember {
        mutableStateOf(
            prefs.getString(WidgetHubPrefs.KEY_WEATHER_CITY, WidgetHubPrefs.DEFAULT_CITY)
                ?: WidgetHubPrefs.DEFAULT_CITY,
        )
    }
    var weatherStatus by remember { mutableStateOf("") }
    var stepsGoal by remember {
        mutableFloatStateOf(
            prefs.getInt(
                WidgetHubPrefs.KEY_STEPS_GOAL,
                WidgetHubPrefs.DEFAULT_STEPS_GOAL,
            ).toFloat(),
        )
    }
    val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val hasStepSensor =
        sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    // Step counting needs ACTIVITY_RECOGNITION on Android 10+ — without it
    // the sensor delivers no events at all (steps stay at 0 forever).
    val needsActivityPermission =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    var hasActivityPermission by remember {
        mutableStateOf(
            !needsActivityPermission ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACTIVITY_RECOGNITION,
                ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasActivityPermission = granted
        if (granted) {
            // Restart the service so the sensor registers with the
            // permission now granted (a service started before the grant
            // may never receive events).
            StepCounterService.stop(context)
            StepCounterService.startIfAvailable(context)
            WidgetUtils.refreshAllAsync(context)
        }
    }

    // Notification access (Spotify / YT Music control) — re-checked every
    // time the user comes back from the system settings page.
    var listenerEnabled by remember {
        mutableStateOf(MediaControlService.isListenerEnabled(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = MediaControlService.isListenerEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Torch needs the camera permission; the photo frame needs photo access.
    val torchPermission = Manifest.permission.CAMERA
    var hasTorchPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, torchPermission) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val torchPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasTorchPermission = granted
        WidgetUtils.refreshAllAsync(context)
    }
    val photoPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var hasPhotoPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, photoPermission) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val photoPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPhotoPermission = granted
        WidgetUtils.refreshAllAsync(context)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp),
        )

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Appearance", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Text("Accent colour", style = MaterialTheme.typography.bodySmall)
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WidgetHubPrefs.ACCENTS.forEach { argb ->
                        val color = Color(argb)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (color == accent) 3.dp else 0.dp,
                                    color = Color.White,
                                    shape = CircleShape,
                                )
                                .clickable { onAccentChange(color) },
                        )
                    }
                    // "System" — Material You dynamic colour from the wallpaper
                    // (Android 12+). Stored as accent 0; MainActivity resolves it.
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        Color(0xFF7C3AED),
                                        Color(0xFFEC4899),
                                        Color(0xFF3B82F6),
                                        Color(0xFF10B981),
                                        Color(0xFFF59E0B),
                                        Color(0xFF7C3AED),
                                    ),
                                ),
                            )
                            .border(
                                width = if (accent == Color.Transparent) 3.dp else 0.dp,
                                color = Color.White,
                                shape = CircleShape,
                            )
                            .clickable { onAccentChange(Color.Transparent) },
                    )
                }
                Text(
                    "System follows your wallpaper colours (Android 12+).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 8.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text("Widget text size", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = textScale,
                    onValueChange = onTextScaleChange,
                    valueRange = 0.85f..1.3f,
                    steps = 8,
                )
                Spacer(Modifier.height(16.dp))
                Text("Background theme", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                WidgetHubPrefs.THEMES.forEach { (id, name, bgArgb) ->
                    Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (themeId == id) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else Color.Transparent,
                            )
                            .clickable { onThemeChange(id) }
                            .padding(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(bgArgb))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                        Text(
                            name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (themeId == id) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp),
                        )
                        if (themeId == id) {
                            Text(
                                "✓",
                                color = brightenForDark(MaterialTheme.colorScheme.primary),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Text(
                    "Tints the app background and widget previews — the " +
                        "home-screen widgets themselves stay transparent.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        }

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Weather location", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    weatherStatus = "Looking up $city…"
                    scope.launch {
                        val coords = withContext(Dispatchers.IO) {
                            WeatherRepository.geocode(city.trim())
                        }
                        if (coords != null) {
                            prefs.edit {
                                putString(WidgetHubPrefs.KEY_WEATHER_CITY, city.trim())
                                putFloat(WidgetHubPrefs.KEY_WEATHER_LAT, coords.first)
                                putFloat(WidgetHubPrefs.KEY_WEATHER_LON, coords.second)
                            }
                            WidgetUpdateScheduler.refreshWeatherNow(context)
                            weatherStatus = "Saved — weather will update for $city."
                        } else {
                            weatherStatus =
                                "Could not find “$city”. Check the spelling or your internet."
                        }
                    }
                }) {
                    Text("Save location")
                }
                if (weatherStatus.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(weatherStatus, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Weather comes from Open-Meteo (free, no account). " +
                        "Without internet the widgets show labelled sample data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Steps", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (hasStepSensor) {
                        "This phone has a step-counter sensor."
                    } else {
                        "This phone has no step-counter sensor — the Steps widget " +
                            "will say so instead of showing a fake number."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (hasStepSensor && !hasActivityPermission) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Android needs your permission to count steps — " +
                            "without it the counter stays at 0.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = {
                        activityPermissionLauncher.launch(
                            Manifest.permission.ACTIVITY_RECOGNITION,
                        )
                    }) {
                        Text("Allow step counting")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("Daily goal: ${stepsGoal.toInt()} steps", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = stepsGoal,
                    onValueChange = {
                        stepsGoal = it
                        prefs.edit {
                            putInt(WidgetHubPrefs.KEY_STEPS_GOAL, it.toInt())
                        }
                        WidgetUtils.refreshAllAsync(context)
                    },
                    valueRange = 1000f..20000f,
                    steps = 18,
                )
            }
        }

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Control Spotify / YT Music from widgets", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (listenerEnabled) {
                        "Notification access is ON — widgets can control " +
                            "whatever is playing in Spotify, YT Music or any " +
                            "other player (play/pause, next, previous, stop, " +
                            "track name and art)."
                    } else {
                        "Notification access is OFF — widgets can only show " +
                            "what is playing once you start it in the music " +
                            "app. Allow WidgetHub in the system settings to " +
                            "control Spotify / YT Music."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    )
                    // Status re-checks on resume (see the observer above).
                }) {
                    Text(if (listenerEnabled) "Notification access settings" else "Allow notification access")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Honest limit: this only controls what is ALREADY playing " +
                        "in the other app. It cannot browse Spotify's library " +
                        "or start any song from the widget. If nothing is " +
                        "playing, tapping a music widget opens your phone's " +
                        "music app so you can start a song there.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Torch & Photo frame", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    if (hasTorchPermission) {
                        "Torch: camera permission allowed — the Torch widget works."
                    } else {
                        "Torch: needs the camera permission (the flashlight is " +
                            "part of the camera). Without it the Torch widget " +
                            "opens this page instead."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!hasTorchPermission) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { torchPermissionLauncher.launch(torchPermission) }) {
                        Text("Allow torch")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    if (hasPhotoPermission) {
                        "Photo frame: photo access allowed — your gallery photos " +
                            "show on the home screen."
                    } else {
                        "Photo frame: needs photo access to show your gallery " +
                            "photos. Without it the widget shows a message " +
                            "instead of a photo."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!hasPhotoPermission) {
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { photoPermissionLauncher.launch(photoPermission) }) {
                        Text("Allow photo access")
                    }
                }
            }
        }

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Widgets not updating?", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "On Android 15 some phones pause widgets when battery " +
                        "optimisation kicks in — frozen widgets are the #1 " +
                        "complaint about widget apps. If a clock or widget " +
                        "ever looks stuck, open the battery settings below " +
                        "and set WidgetHub to Unrestricted.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        context.startActivity(
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
                        )
                    },
                ) {
                    Text("Battery settings")
                }
            }
        }

        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("About", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "WidgetHub 1.4.0 — 100 transparent home-screen widgets in " +
                        "10 categories: Clocks (26), Weather (5), Calendar (4), " +
                        "Battery (1), Health (3), Steps (1), Music (6), " +
                        "More (24), Nothing (15), AOD (15).\n\n" +
                        "• Clocks update every minute; weather every 30 minutes.\n" +
                        "• 1-tap adding works on launchers that support pinning; " +
                        "others need the manual long-press route.\n" +
                        "• Music widgets only control what is already playing " +
                        "in Spotify / YT Music. If nothing is playing, " +
                        "tapping a music widget opens your phone's music app.\n" +
                        "• Steps need a hardware step sensor. Wi-Fi and " +
                        "Bluetooth open the real settings panel — Android " +
                        "does not let an app switch them directly.\n" +
                        "• Every widget that shows a number reads the real " +
                        "number — nothing is faked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { WidgetUtils.refreshAllAsync(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Refresh all widgets now")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
