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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.BuildConfig
import com.widgethub.app.R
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
    onOpenAodSetup: () -> Unit = {},
    onOpenPermissions: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { WidgetHubPrefs.prefs(context) }

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var refreshNotice by remember { mutableStateOf("") }
    var city by remember {
        mutableStateOf(
            prefs.getString(WidgetHubPrefs.KEY_WEATHER_CITY, WidgetHubPrefs.DEFAULT_CITY)
                ?: WidgetHubPrefs.DEFAULT_CITY,
        )
    }
    var weatherStatus by remember { mutableStateOf("") }
    var stepsGoal by remember {
        mutableFloatStateOf(
            prefs.getInt(WidgetHubPrefs.KEY_STEPS_GOAL, WidgetHubPrefs.DEFAULT_STEPS_GOAL).toFloat(),
        )
    }
    val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    val hasStepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    val aodActive = remember { WidgetHubPrefs.isAodEnabled(context) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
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
                    weatherStatus = "Detected: ${found.first}"
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Top App Brand Card
        RaisedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF0A0A0C)),
                    contentAlignment = Alignment.Center,
                ) {
                    PreviewImage(
                        drawableRes = R.mipmap.ic_launcher,
                        contentDescription = "AuraWidgets",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        buildAnnotatedString {
                            append("Aura")
                            withStyle(SpanStyle(color = Color(0xFFFB923C))) { append("Widgets") }
                        },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "v${BuildConfig.VERSION_NAME} • Transparent Widgets & AOD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }
            }
        }

        // Quick List Actions (AOD, Permissions, Battery, Privacy Policy, Refresh)
        RaisedCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                SettingsListRow(
                    icon = Icons.Filled.NightsStay,
                    iconColor = Color(0xFFFB923C),
                    title = "Always On Display",
                    subtitle = if (aodActive) "Active on lock screen" else "Tap to configure",
                    onClick = onOpenAodSetup,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                SettingsListRow(
                    icon = Icons.Filled.Security,
                    iconColor = Color(0xFF34D399),
                    title = "Permissions",
                    subtitle = "Manage battery, alarms, AOD & widget access",
                    onClick = onOpenPermissions,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                SettingsListRow(
                    icon = Icons.Filled.BatteryChargingFull,
                    iconColor = Color(0xFFFBBF24),
                    title = "Background Updates",
                    subtitle = "Set battery to Unrestricted for live clocks",
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                SettingsListRow(
                    icon = Icons.Filled.PrivacyTip,
                    iconColor = Color(0xFF60A5FA),
                    title = "Privacy Policy",
                    subtitle = "On-device data & permissions overview",
                    onClick = { showPrivacyDialog = true },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                SettingsListRow(
                    icon = Icons.Filled.Refresh,
                    iconColor = Color(0xFFA78BFA),
                    title = "Refresh All Widgets",
                    subtitle = refreshNotice.ifEmpty { "Force redraw all home-screen widgets" },
                    onClick = {
                        WidgetUtils.refreshAllAsync(context)
                        refreshNotice = "Widgets refreshed"
                    },
                )
            }
        }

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
                                    Color(0xFFEA580C),
                                    Color(0xFFEC4899),
                                    Color(0xFF3B82F6),
                                    Color(0xFF10B981),
                                    Color(0xFFF59E0B),
                                    Color(0xFFEA580C),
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

            Spacer(Modifier.height(14.dp))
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
        }

        // Weather & Steps
        SettingsSectionCard(title = "Weather & Steps", icon = Icons.Filled.LocationOn) {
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
                    colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Save")
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = { locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION) },
            ) {
                Text("Use current location", color = brightenForDark(WidgetHubPurple))
            }
            if (weatherStatus.isNotEmpty()) {
                Text(
                    weatherStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = brightenForDark(WidgetHubPurple),
                )
            }
            if (hasStepSensor) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Daily step goal", style = MaterialTheme.typography.labelMedium)
                    Text("${stepsGoal.toInt()}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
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
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "AuraWidgets stores your widget settings, notes, QR payloads, and chosen photos locally on your device. " +
                        "No analytics, tracking, or personal data is uploaded to any server.\n\n" +
                        "• Location (optional) is used only to look up weather for your city via Open-Meteo.\n" +
                        "• Photos, Calendar, Contacts, Camera, and Notification Access are used strictly on-device for the widgets you choose to add.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun SettingsListRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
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
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
        )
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
