package com.widgethub.app.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.content.Intent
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.MediaControlService
import com.widgethub.app.StepCounterService
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings tab: accent, text size, weather location, steps goal, about. */
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    accent: Color,
    textScale: Float,
    onAccentChange: (Color) -> Unit,
    onTextScaleChange: (Float) -> Unit,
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
            WidgetUtils.refreshAll(context)
        }
    }

    // Notification access (Spotify / YT Music control) + music source.
    var listenerEnabled by remember {
        mutableStateOf(MediaControlService.isListenerEnabled(context))
    }
    var musicSource by remember {
        mutableStateOf(
            prefs.getString(WidgetHubPrefs.KEY_MUSIC_SOURCE, "local") ?: "local",
        )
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
        WidgetUtils.refreshAll(context)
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
        WidgetUtils.refreshAll(context)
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

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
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
                }
                Spacer(Modifier.height(16.dp))
                Text("Widget text size", style = MaterialTheme.typography.bodySmall)
                Slider(
                    value = textScale,
                    onValueChange = onTextScaleChange,
                    valueRange = 0.85f..1.3f,
                    steps = 8,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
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

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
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
                        WidgetUtils.refreshAll(context)
                    },
                    valueRange = 1000f..20000f,
                    steps = 18,
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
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
                        "Notification access is OFF — widgets can only play " +
                            "songs stored on this phone. Allow WidgetHub in " +
                            "the system settings to control Spotify / YT Music."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    )
                    // Re-check when the user comes back (onResume refreshes
                    // the screen's state via the tick in the Music tab; here
                    // the status updates on the next visit).
                }) {
                    Text(if (listenerEnabled) "Notification access settings" else "Allow notification access")
                }
                Spacer(Modifier.height(12.dp))
                Text("Widget music source", style = MaterialTheme.typography.bodySmall)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    FilterChip(
                        selected = musicSource == "local",
                        onClick = {
                            musicSource = "local"
                            prefs.edit {
                                putString(WidgetHubPrefs.KEY_MUSIC_SOURCE, "local")
                            }
                            WidgetUtils.refreshMusicWidgets(context)
                        },
                        label = { Text("Phone ke gaane") },
                    )
                    FilterChip(
                        selected = musicSource == "external",
                        onClick = {
                            musicSource = "external"
                            prefs.edit {
                                putString(WidgetHubPrefs.KEY_MUSIC_SOURCE, "external")
                            }
                            WidgetUtils.refreshMusicWidgets(context)
                        },
                        label = { Text("Spotify / YT Music") },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Honest limit: this only controls what is ALREADY playing " +
                        "in the other app. It cannot browse Spotify's library " +
                        "or start any song from the widget — that needs the " +
                        "Spotify API and a Premium account. If nothing is " +
                        "playing anywhere, widgets fall back to phone songs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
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

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("About", fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "WidgetHub 1.1.0 — 51 transparent home-screen widgets in " +
                        "5 categories: Clocks (12), Weather (3), Music (6), " +
                        "Tools (21), Nothing (9).\n\n" +
                        "• Clocks update every minute; weather every 30 minutes.\n" +
                        "• 1-tap adding works on launchers that support pinning; " +
                        "others need the manual long-press route.\n" +
                        "• Music only plays files already on this phone — " +
                        "Spotify / YT Music styles are styles, not the apps. " +
                        "With notification access the widgets can control " +
                        "whatever is playing in those apps.\n" +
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
                    onClick = { WidgetUtils.refreshAll(context) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Refresh all widgets now")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}
