package com.widgethub.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import java.util.Locale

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
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val hasStepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null

    val needsActivityPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
    var hasActivityPermission by remember {
        mutableStateOf(
            !needsActivityPermission ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasActivityPermission = granted
        if (granted) {
            StepCounterService.stop(context)
            StepCounterService.startIfAvailable(context)
            WidgetUtils.refreshAllAsync(context)
        }
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            scope.launch {
                val found = withContext(Dispatchers.IO) { resolveDeviceCity(context) }
                if (found != null) {
                    city = found.first
                    prefs.edit {
                        putString(WidgetHubPrefs.KEY_WEATHER_CITY, found.first)
                        putFloat(WidgetHubPrefs.KEY_WEATHER_LAT, found.second)
                        putFloat(WidgetHubPrefs.KEY_WEATHER_LON, found.third)
                    }
                    WidgetUpdateScheduler.refreshWeatherNow(context)
                    weatherStatus = "Updated to ${found.first}"
                }
            }
        }
    }

    var listenerEnabled by remember {
        mutableStateOf(MediaControlService.isListenerEnabled(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerEnabled = MediaControlService.isListenerEnabled(context)
                hasLocationPermission = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.ACCESS_FINE_LOCATION,
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(top = 16.dp),
        )

        // Appearance
        SettingsSectionCard(title = "Appearance", icon = Icons.Filled.Palette) {
            Text(
                "Accent colour",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
            Row(
                modifier = Modifier.padding(top = 10.dp),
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

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Widget text size",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                )
                Text(
                    "${(textScale * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Slider(
                value = textScale,
                onValueChange = onTextScaleChange,
                valueRange = 0.85f..1.3f,
                steps = 8,
            )

            Spacer(Modifier.height(8.dp))
            Text(
                "Theme tint",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetHubPrefs.THEMES.forEach { (id, name, bgArgb) ->
                    val selected = themeId == id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant,
                            )
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) brightenForDark(MaterialTheme.colorScheme.primary) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onThemeChange(id) }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(bgArgb))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            name,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }

        // Weather & Location
        SettingsSectionCard(title = "Weather & Location", icon = Icons.Filled.LocationOn) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text("City") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        weatherStatus = "Updating…"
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
                                weatherStatus = "Saved: ${city.trim()}"
                            } else {
                                weatherStatus = "City not found"
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Save")
                }
            }
            if (weatherStatus.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    weatherStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = brightenForDark(MaterialTheme.colorScheme.primary),
                )
            }
        }

        // Widget Permissions
        SettingsSectionCard(title = "Widget Permissions", icon = Icons.Filled.CheckCircle) {
            PermissionToggleRow(
                icon = Icons.Filled.LocationOn,
                title = "Location",
                subtitle = "Auto-detect city for weather & sunrise widgets",
                granted = hasLocationPermission,
                onAction = {
                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            PermissionToggleRow(
                icon = Icons.Filled.DirectionsWalk,
                title = "Step counter",
                subtitle = if (hasStepSensor) "Daily goal: ${stepsGoal.toInt()} steps" else "No hardware step sensor",
                granted = !hasStepSensor || hasActivityPermission,
                showAction = hasStepSensor && !hasActivityPermission,
                onAction = {
                    activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                },
            )
            if (hasStepSensor) {
                Slider(
                    value = stepsGoal,
                    onValueChange = {
                        stepsGoal = it
                        prefs.edit { putInt(WidgetHubPrefs.KEY_STEPS_GOAL, it.toInt()) }
                        WidgetUtils.refreshAllAsync(context)
                    },
                    valueRange = 1000f..20000f,
                    steps = 18,
                )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            PermissionToggleRow(
                icon = Icons.Filled.MusicNote,
                title = "Music control",
                subtitle = "Control Spotify & YT Music from widgets",
                granted = listenerEnabled,
                actionLabel = if (listenerEnabled) "Settings" else "Allow",
                showAction = true,
                onAction = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            PermissionToggleRow(
                icon = Icons.Filled.FlashlightOn,
                title = "Torch",
                subtitle = "Camera permission for flashlight widget",
                granted = hasTorchPermission,
                onAction = { torchPermissionLauncher.launch(torchPermission) },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            PermissionToggleRow(
                icon = Icons.Filled.Photo,
                title = "Photo frame",
                subtitle = "Gallery access for photo widgets",
                granted = hasPhotoPermission,
                onAction = { photoPermissionLauncher.launch(photoPermission) },
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            PermissionToggleRow(
                icon = Icons.Filled.BatteryChargingFull,
                title = "Background updates",
                subtitle = "Unrestricted battery keeps clocks & widgets live",
                granted = false,
                actionLabel = "Open",
                showAction = true,
                onAction = {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                },
            )
        }

        // Actions & Info
        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Button(
                    onClick = { WidgetUtils.refreshAllAsync(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Refresh all widgets", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "WidgetHub • Transparent Home-Screen Widgets & AOD",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    RaisedCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = brightenForDark(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun PermissionToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String = "Allow",
    showAction: Boolean = !granted,
    onAction: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (granted) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
        Spacer(Modifier.width(8.dp))
        if (showAction) {
            OutlinedButton(
                onClick = onAction,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        } else if (granted) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF143326))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Text(
                    "Allowed",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF34D399),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private fun resolveDeviceCity(context: Context): Triple<String, Float, Float>? {
    return try {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val loc = lm.getProviders(true)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        @Suppress("DEPRECATION")
        val addr = Geocoder(context, Locale.getDefault())
            .getFromLocation(loc.latitude, loc.longitude, 1)
            ?.firstOrNull()
        val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: return null
        Triple(city, loc.latitude.toFloat(), loc.longitude.toFloat())
    } catch (_: Exception) {
        null
    }
}
