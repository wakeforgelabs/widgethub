package com.widgethub.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Geocoder
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.AodModeActivity
import com.widgethub.app.Category
import com.widgethub.app.MainActivity
import com.widgethub.app.PermissionKind
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetInfo
import com.widgethub.app.WidgetUpdateScheduler
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val BG_CHOICES = listOf(
    "gradient" to Color(0xFF7C3AED),
    "purple" to Color(0xFFE9E4FF),
    "blue" to Color(0xFFD6E6FF),
    "pink" to Color(0xFFFFDCE8),
    "green" to Color(0xFFD9F5E3),
)
private val BG_LABELS = mapOf(
    "gradient" to "Gradient",
    "purple" to "Purple",
    "blue" to "Blue",
    "pink" to "Pink",
    "green" to "Green",
)

private val TEXT_COLORS = listOf(
    "White" to Color.White,
    "Black" to Color(0xFF1A1A1A),
    "Purple" to Color(0xFF7C3AED),
    "Blue" to Color(0xFF2563EB),
    "Pink" to Color(0xFFDB2777),
)

/** Face-colour choices for clock faces (v2.0): the same palette as the
 *  text colours, plus WidgetHub orange and sage (the AOD sage faces).
 *  "Default" is not a colour — it keeps the face's own colours. */
private val TINT_COLORS = TEXT_COLORS + listOf(
    "Orange" to Color(0xFFF2500E),
    "Sage" to Color(0xFF7FA08D),
)

/** The 3 style options: "3d" (depth/shadow, default), "simple", "minimal".
 *  Stored per widget via WidgetHubPrefs.widgetStyle(). Every clock reads
 *  this in its drawing code, so the LIVE widget changes style too (v1.3:
 *  3D is real extrusion, not a flat shadow); other families save the
 *  choice and show it in the preview. */
private val STYLE_OPTIONS = listOf(
    Triple(WidgetHubPrefs.STYLE_3D, "3D", "Depth + shadow, raised look"),
    Triple(WidgetHubPrefs.STYLE_SIMPLE, "Simple", "Clean, light lines, more space"),
    Triple(WidgetHubPrefs.STYLE_MINIMAL, "Minimal", "Cleanest, small text, lots of whitespace"),
)

/** The 4th style, only for the Notes family: hand-drawn sketch paper. */
private val SKETCH_OPTION = Triple(
    WidgetHubPrefs.STYLE_SKETCH, "Sketch", "Hand-drawn paper, doodle lines",
)

/** Widgets that offer the Sketch style (and default to it). */
private val NOTES_STYLE_IDS = setOf("notes_todo", "quick_note", "sketch_checklist")

/** The 3 time-format options for digital clocks (v1.9): follow the
 *  phone setting (default), or force 12-hour / 24-hour. Stored per
 *  widget via WidgetHubPrefs.setWidgetTimeFormat. Only shown for the
 *  widgets in WidgetCatalog.DIGITAL_CLOCK_IDS. */
private val TIME_FORMAT_OPTIONS = listOf(
    Triple(WidgetHubPrefs.TIME_FORMAT_SYSTEM, "System default", "Follows your phone setting"),
    Triple(WidgetHubPrefs.TIME_FORMAT_12, "12-hour", "01–12"),
    Triple(WidgetHubPrefs.TIME_FORMAT_24, "24-hour", "00–23"),
)

/** The Screen Time digit styles (v2.0): Classic is the clean bold
 *  TextView value; Chunky / Playful / Sage draw the same value with
 *  the AOD num-clock glyph sheets, like those clock faces. Only shown
 *  for the Screen Time widget. */
private val SCREEN_TIME_STYLE_OPTIONS = listOf(
    Triple(WidgetHubPrefs.SCREEN_TIME_CLASSIC, "Classic", "Clean bold numbers"),
    Triple(WidgetHubPrefs.SCREEN_TIME_CHUNKY, "Chunky", "AOD chunky digits"),
    Triple(WidgetHubPrefs.SCREEN_TIME_PLAYFUL, "Playful", "AOD playful digits"),
    Triple(WidgetHubPrefs.SCREEN_TIME_SAGE, "Sage", "AOD sage digits"),
)

/**
 * Widget detail screen, like the reference: big preview on a theme-bokeh
 * background (never a checkerboard), name + one-line description,
 * "Customization Options" (City / Style / Size / Background / Text
 * Color / Show Percentage — only the rows that apply to this widget),
 * a Permissions section, favourite heart, and a big purple
 * "+ Add to Home Screen" button that uses the permission-first flow.
 *
 * Honest notes kept in the UI: the S/M/L size is display-only (the real
 * size depends on the launcher), and style/background choices are saved
 * per widget and shown in the preview here — the live home-screen
 * widget keeps its own transparent design.
 */
@Composable
fun DetailScreen(
    widget: WidgetInfo,
    accent: Color,
    themeBg: Color,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { WidgetHubPrefs.prefs(context) }
    val addFlow = rememberAddWidgetFlow()

    val bgKey = "detail_bg_${widget.id}"
    val textColorKey = "detail_textcolor_${widget.id}"
    val showPctKey = "detail_show_pct"

    var isFavorite by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.isFavorite(context, widget.id))
    }
    var style by remember(widget.id) {
        mutableStateOf(
            if (widget.id in NOTES_STYLE_IDS) WidgetHubPrefs.notesStyle(context, widget.id)
            else WidgetHubPrefs.widgetStyle(context, widget.id),
        )
    }
    // Notes family also offers the hand-drawn Sketch style (their default).
    val styleOptions = if (widget.id in NOTES_STYLE_IDS) STYLE_OPTIONS + SKETCH_OPTION else STYLE_OPTIONS
    fun applyStyle(newStyle: String) {
        style = newStyle
        WidgetHubPrefs.setWidgetStyle(context, widget.id, newStyle)
        // Live widgets that read the style (Pixel Signature clocks) redraw.
        WidgetUtils.refreshAllAsync(context)
    }
    // Time format, digital clocks only (v1.9): System default follows the
    // phone setting, so a widget added on a 12-hour phone already shows
    // 12-hour time until the user picks otherwise here.
    var timeFormat by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.widgetTimeFormat(context, widget.id))
    }
    fun applyTimeFormat(newFormat: String) {
        timeFormat = newFormat
        WidgetHubPrefs.setWidgetTimeFormat(context, widget.id, newFormat)
        // Live digital clocks redraw with the new format.
        WidgetUtils.refreshAllAsync(context)
    }
    // Screen Time digit style (v2.0): Classic / Chunky / Playful / Sage.
    var screenTimeStyle by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.screenTimeStyle(context))
    }
    fun applyScreenTimeStyle(newStyle: String) {
        screenTimeStyle = newStyle
        WidgetHubPrefs.setScreenTimeStyle(context, newStyle)
        // Live Screen Time widgets redraw with the new digits.
        WidgetUtils.refreshAllAsync(context)
    }
    // Clock face colour + shadow (v2.0): tint is an ARGB int, 0 keeps
    // the face's own colours; shadow is off by default.
    var clockTint by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.widgetTint(context, widget.id))
    }
    var clockShadow by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.widgetShadow(context, widget.id))
    }
    fun applyClockTint(color: Int) {
        clockTint = color
        WidgetHubPrefs.setWidgetTint(context, widget.id, color)
        WidgetUtils.refreshAllAsync(context)
    }
    fun applyClockShadow(on: Boolean) {
        clockShadow = on
        WidgetHubPrefs.setWidgetShadow(context, widget.id, on)
        WidgetUtils.refreshAllAsync(context)
    }
    var bgChoice by remember(widget.id) {
        mutableStateOf(prefs.getString(bgKey, "gradient") ?: "gradient")
    }
    var textColorName by remember(widget.id) {
        mutableStateOf(
            TEXT_COLORS.firstOrNull { it.second.toArgb() == prefs.getInt(textColorKey, 0) }
                ?.first ?: "White",
        )
    }
    var showPct by remember(widget.id) {
        mutableStateOf(prefs.getBoolean(showPctKey, true))
    }
    var sizeChoice by remember { mutableStateOf("M") }

    val isClock = widget.category == Category.CLOCK
    val isBattery = widget.category == Category.BATTERY
    val hasLocationOption = widget.permissions.any {
        it.optional && it.permission == Manifest.permission.ACCESS_FINE_LOCATION
    }
    var city by remember(widget.id) {
        mutableStateOf(
            prefs.getString(WidgetHubPrefs.KEY_WEATHER_CITY, WidgetHubPrefs.DEFAULT_CITY)
                ?: WidgetHubPrefs.DEFAULT_CITY,
        )
    }
    var cityStatus by remember { mutableStateOf("") }
    var locationBusy by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            cityStatus = "Location permission denied — type the city instead."
            return@rememberLauncherForActivityResult
        }
        locationBusy = true
        scope.launch {
            val found = withContext(Dispatchers.IO) { lookupCityFromDevice(context) }
            locationBusy = false
            if (found != null) {
                city = found.first
                prefs.edit {
                    putString(WidgetHubPrefs.KEY_WEATHER_CITY, found.first)
                    putFloat(WidgetHubPrefs.KEY_WEATHER_LAT, found.second)
                    putFloat(WidgetHubPrefs.KEY_WEATHER_LON, found.third)
                }
                WidgetUpdateScheduler.refreshWeatherNow(context)
                cityStatus = "Location set to ${found.first} — weather will update."
            } else {
                cityStatus = "Location mil gayi but city name nahi mila — type the city."
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(themeBg),
    ) {
        // Top bar: back + favourite heart.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = {
                    isFavorite = !isFavorite
                    WidgetHubPrefs.setFavorite(context, widget.id, isFavorite)
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) Color(0xFFDB2777) else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Big preview — its treatment follows the chosen style
            // IMMEDIATELY (state-driven, no reload needed).
            val previewBrush: Brush = if (bgChoice == "gradient") {
                Brush.linearGradient(
                    listOf(Color(0xFF8B5CF6), Color(0xFFDDD6FE), Color(0xFFF3F0FF)),
                )
            } else {
                val solid = BG_CHOICES.firstOrNull { it.first == bgChoice }?.second ?: themeBg
                Brush.linearGradient(listOf(solid, solid))
            }
            when (style) {
                // 3D: raised — big drop shadow + glossy top highlight.
                WidgetHubPrefs.STYLE_3D -> RaisedCard(
                    shape = RoundedCornerShape(24.dp),
                    elevation = 16.dp,
                    background = previewBrush,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetailPreviewImage(
                            widget = widget,
                            tint = clockTint,
                            shadow = clockShadow,
                            timeFormat = timeFormat,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                // Simple: flat, thin border, more whitespace, no shadow.
                WidgetHubPrefs.STYLE_SIMPLE -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(previewBrush)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                        .padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DetailPreviewImage(
                        widget = widget,
                        tint = clockTint,
                        shadow = clockShadow,
                        timeFormat = timeFormat,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // Sketch: hand-drawn paper — warm white, dark wobbly
                // border, slight tilt, like a sketchbook page.
                WidgetHubPrefs.STYLE_SKETCH -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { rotationZ = -1f }
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFFFFFEF8))
                        .border(2.dp, Color(0xFF333333), RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DetailPreviewImage(
                        widget = widget,
                        tint = clockTint,
                        shadow = clockShadow,
                        timeFormat = timeFormat,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                // Minimal: smallest, most whitespace, plain surface
                // (v1.4: dark surface instead of the old white block).
                else -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DetailPreviewImage(
                        widget = widget,
                        tint = clockTint,
                        shadow = clockShadow,
                        timeFormat = timeFormat,
                        modifier = Modifier.fillMaxWidth(0.8f),
                    )
                }
            }

            Text(
                widget.name,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                widget.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    widget.category.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = brightenForDark(accent),
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "  •  ${widget.sizeLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
                if (widget.rating > 0f) {
                    Text(
                        "  •  ${widget.rating} ★",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFF59E0B),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                "Customization Options",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )

            // City — weather widgets only (the optional-location ones).
            if (hasLocationOption) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OptionRowHeader(icon = Icons.Filled.LocationOn, title = "City", value = city)
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = city,
                            onValueChange = { city = it },
                            label = { Text("City") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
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
                                            cityStatus = "Saved — weather will update for ${city.trim()}."
                                        } else {
                                            cityStatus = "Could not find “${city.trim()}”. Check the spelling."
                                        }
                                    }
                                },
                            ) { Text("Save city") }
                            Button(
                                onClick = {
                                    if (ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                        ) == PackageManager.PERMISSION_GRANTED
                                    ) {
                                        locationBusy = true
                                        scope.launch {
                                            val found = withContext(Dispatchers.IO) {
                                                lookupCityFromDevice(context)
                                            }
                                            locationBusy = false
                                            if (found != null) {
                                                city = found.first
                                                prefs.edit {
                                                    putString(WidgetHubPrefs.KEY_WEATHER_CITY, found.first)
                                                    putFloat(WidgetHubPrefs.KEY_WEATHER_LAT, found.second)
                                                    putFloat(WidgetHubPrefs.KEY_WEATHER_LON, found.third)
                                                }
                                                WidgetUpdateScheduler.refreshWeatherNow(context)
                                                cityStatus = "Location set to ${found.first}."
                                            } else {
                                                cityStatus = "Location mil gayi but city name nahi mila — type the city."
                                            }
                                        }
                                    } else {
                                        locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    }
                                },
                            ) {
                                Text(if (locationBusy) "Locating…" else "Use my location")
                            }
                        }
                        if (cityStatus.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(cityStatus, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Default city is New Delhi and needs no permission — " +
                                "location is only used if you pick “Use my location”.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            // Style — 3D / Simple / Minimal, saved per widget via
            // WidgetHubPrefs.setWidgetStyle. The preview above changes
            // immediately; Pixel Signature clocks redraw live too.
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OptionRowHeader(
                        icon = Icons.Filled.Palette,
                        title = "Style",
                        value = styleOptions.firstOrNull { it.first == style }?.second ?: "3D",
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        styleOptions.forEach { (id, name, desc) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f),
                            ) {
                                StyleThumb(
                                    widget = widget,
                                    styleId = id,
                                    themeBg = themeBg,
                                    selected = style == id,
                                    accent = accent,
                                    onClick = { applyStyle(id) },
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    desc,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    Text(
                        "All clocks draw in this style on the home screen too — " +
                            "3D has real extruded depth you can see from the front, " +
                            "Simple is flat with more space, Minimal is the " +
                            "cleanest. Notes widgets also offer Sketch — hand-drawn " +
                            "paper with doodle lines. Other widgets save the choice " +
                            "and show it in the preview above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // Time format — digital clocks only (v1.9). System default
            // follows the phone setting, so a widget added on a 12-hour
            // phone already shows 12-hour time.
            if (widget.id in WidgetCatalog.DIGITAL_CLOCK_IDS) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OptionRowHeader(
                            icon = Icons.Filled.Schedule,
                            title = "Time format",
                            value = TIME_FORMAT_OPTIONS.firstOrNull { it.first == timeFormat }?.second ?: "System default",
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TIME_FORMAT_OPTIONS.forEach { (id, name, desc) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (timeFormat == id) accent else MaterialTheme.colorScheme.surfaceVariant,
                                            )
                                            .clickable { applyTimeFormat(id) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            name,
                                            color = if (timeFormat == id) Color.White
                                            else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        desc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        Text(
                            "System default follows your phone setting — a 12-hour " +
                                "phone shows 12-hour time, a 24-hour phone shows " +
                                "24-hour time. Pick 12-hour or 24-hour to force it " +
                                "for this widget only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            // Digit style — Screen Time only (v2.0). Classic is the clean
            // bold value; the other three draw the same value with the AOD
            // num-clock glyph sheets.
            if (widget.id == "screen_time") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OptionRowHeader(
                            icon = Icons.Filled.Palette,
                            title = "Digit style",
                            value = SCREEN_TIME_STYLE_OPTIONS.firstOrNull { it.first == screenTimeStyle }?.second ?: "Classic",
                        )
                        Spacer(Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SCREEN_TIME_STYLE_OPTIONS.chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    pair.forEach { (id, name, desc) ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (screenTimeStyle == id) accent else MaterialTheme.colorScheme.surfaceVariant,
                                                    )
                                                    .clickable { applyScreenTimeStyle(id) }
                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    name,
                                                    color = if (screenTimeStyle == id) Color.White
                                                    else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = FontWeight.Bold,
                                                    textAlign = TextAlign.Center,
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                desc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            "Glyph styles use the same digit sheets as the AOD " +
                                "num clocks. The number comes from usage stats " +
                                "since midnight — Settings (Digital Wellbeing) " +
                                "can show a few minutes more or less: it " +
                                "refreshes on its own schedule and counts the " +
                                "home screen differently. The preview above " +
                                "shows Classic; the live widget follows your pick.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            // Widget Size — display only, honest note.
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OptionRowHeader(title = "Widget Size", value = sizeChoice)
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("S", "M", "L").forEach { size ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (sizeChoice == size) accent else MaterialTheme.colorScheme.surfaceVariant,
                                    )
                                    .clickable { sizeChoice = size }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    size,
                                    color = if (sizeChoice == size) Color.White
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Text(
                        "Display only — the real size on your home screen depends " +
                            "on your launcher (this widget is ${widget.sizeLabel}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // Background — Gradient + colour dots, saved per widget.
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OptionRowHeader(
                        title = "Background",
                        value = BG_LABELS[bgChoice] ?: "Gradient",
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        BG_CHOICES.forEach { (id, color) ->
                            val selected = bgChoice == id
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (id == "gradient") {
                                            Brush.linearGradient(
                                                listOf(Color(0xFF7C3AED), Color(0xFFDDD6FE)),
                                            )
                                        } else {
                                            Brush.linearGradient(listOf(color, color))
                                        },
                                    )
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) accent else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        bgChoice = id
                                        prefs.edit { putString(bgKey, id) }
                                    },
                            )
                        }
                    }
                    Text(
                        "Changes the preview background above — the live widget " +
                            "stays transparent on your home screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }

            // Text Color — clock widgets only, saved per widget.
            if (isClock) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OptionRowHeader(title = "Text Color", value = textColorName)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TEXT_COLORS.forEach { (name, color) ->
                                val selected = textColorName == name
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) accent else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            textColorName = name
                                            prefs.edit { putInt(textColorKey, color.toArgb()) }
                                        },
                                )
                            }
                        }
                        Text(
                            "Saved for this widget — clock widgets that support a " +
                                "custom text colour use it on the next refresh.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            // Face Colour + Shadow — clock faces only (v2.0). Tints the
            // whole face one colour and/or adds a drop shadow. Only faces
            // drawn as a bitmap can be tinted — the AOD music face and
            // the Date/Day text widget are not, so the card hides there.
            val isTintableClock = (widget.category == Category.CLOCK ||
                widget.category == Category.AOD) &&
                widget.id != "aod_music" && widget.id != "date_day"
            if (isTintableClock) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OptionRowHeader(
                            title = "Face Colour",
                            value = if (clockTint == 0) "Default"
                            else TINT_COLORS.firstOrNull { it.second.toArgb() == clockTint }?.first ?: "Custom",
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Default: no tint — the face keeps its own colours.
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(
                                        width = if (clockTint == 0) 3.dp else 1.dp,
                                        color = if (clockTint == 0) accent else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape,
                                    )
                                    .clickable { applyClockTint(0) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "–",
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            TINT_COLORS.forEach { (name, color) ->
                                val selected = clockTint == color.toArgb()
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) accent else MaterialTheme.colorScheme.outline,
                                            shape = CircleShape,
                                        )
                                        .clickable { applyClockTint(color.toArgb()) },
                                )
                            }
                        }
                        Text(
                            "Colour tints the whole face one colour — Default " +
                                "keeps the face's own colours. The preview above " +
                                "is live: it shows your colour and shadow pick " +
                                "right away, exactly as the widget will look.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Shadow", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "A soft drop shadow under the face.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                )
                            }
                            Switch(
                                checked = clockShadow,
                                onCheckedChange = { applyClockShadow(it) },
                            )
                        }
                    }
                }
            }

            // Show Percentage — battery widget only.
            if (isBattery) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Show Percentage", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Show the battery % number on the widget.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                        Switch(
                            checked = showPct,
                            onCheckedChange = {
                                showPct = it
                                prefs.edit { putBoolean(showPctKey, it) }
                                WidgetUtils.refreshAllAsync(context)
                            },
                        )
                    }
                }
            }

            // Permissions.
            if (widget.permissions.isNotEmpty()) {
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
                    Column(modifier = Modifier.padding(16.dp)) {
                        widget.permissions.forEachIndexed { index, perm ->
                            if (index > 0) Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.Top) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        perm.label +
                                            if (perm.optional) " (optional)" else "",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        perm.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                    )
                                }
                                Text(
                                    when (perm.kind) {
                                        PermissionKind.INFO_ONLY -> "No prompt"
                                        PermissionKind.SPECIAL -> "System page"
                                        else -> "Asked first"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brightenForDark(accent),
                                )
                            }
                        }
                        Text(
                            "Adding asks for these FIRST — the widget is only " +
                                "pinned after everything is allowed. Deny, and it " +
                                "simply is not added.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            // Lock Screen (v1.5): Android 16 QPR1+ lets users add widgets
            // to the lock screen, like the phone's own widgets. All 100
            // widgets declare widgetCategory home_screen|keyguard, so the
            // system lock-screen picker offers them. Android gives apps NO
            // direct "pin to lock screen" API (requestPinAppWidget is
            // home-screen only), so this card shows the real system steps
            // instead of a fake button that pretends to add it.
            Text(
                "Lock Screen",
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
                Column(modifier = Modifier.padding(16.dp)) {
                    // 36 = Android 16 (API 36). Build.VERSION_CODES.BAKLAVA
                    // needs compileSdk 36; this project compiles against
                    // 35, so the literal is used. QPR1 is also API 36, so
                    // the note below names the update explicitly.
                    if (Build.VERSION.SDK_INT >= 36) {
                        Text(
                            "Add to Lock Screen",
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "1. Long-press your lock screen\n" +
                                "2. Tap Customize\n" +
                                "3. Tap Widgets and pick \"${widget.name}\" from WidgetHub",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            "Needs Android 16 with the QPR1 update or newer. " +
                                "Android does not give apps a direct button " +
                                "for the lock screen — widgets are added from " +
                                "the lock screen itself, just like the phone's " +
                                "own widgets.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    } else {
                        Text(
                            "Not supported on this phone",
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            "Lock screen widgets need Android 16 (QPR1 " +
                                "update) or newer. This phone runs an older " +
                                "Android version, so this widget can only be " +
                                "added to the home screen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    // v2.0: the second placement option for AOD widgets —
                    // AOD Mode. A full-screen pure-black clock shown over
                    // the lock screen (tap anywhere to exit). Works on any
                    // Android version. Honest limit: it is WidgetHub's own
                    // AOD-style screen, not the system Always On Display —
                    // Android does not let a third-party app replace the
                    // system AOD, so this screen only runs while you open
                    // it; it cannot wake the phone by itself.
                    // v2.1: every clock gets the option, not just the
                    // AOD category (Jeetu: "jitni bhi clock hai sab me
                    // AOD ka option do"). date_day is the one exception:
                    // it is text, not a bitmap face, so AOD Mode would
                    // show a blank black screen for it.
                    if ((widget.category == Category.AOD ||
                        widget.category == Category.CLOCK) &&
                        widget.id != "date_day"
                    ) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(context, AodModeActivity::class.java).apply {
                                        putExtra(AodModeActivity.EXTRA_WIDGET_ID, widget.id)
                                    },
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Lock screen (AOD Mode)", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Opens this face full-screen over the lock " +
                                "screen. Tap anywhere to exit.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        // v2.1: the "set" Jeetu asked for — pick a face
                        // and set it, so the AOD service shows it on its
                        // own when the screen turns off. Preselects this
                        // face in the setup picker.
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(context, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                                        putExtra(MainActivity.EXTRA_OPEN_AOD_SETUP, true)
                                        putExtra(MainActivity.EXTRA_AOD_PRESELECT, widget.id)
                                    },
                                )
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Set up AOD", fontWeight = FontWeight.Bold)
                        }
                        Text(
                            "Pick a face and set it — the AOD then shows " +
                                "on its own when the screen turns off.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // Big purple Add button (permission-first flow).
        Button(
            onClick = { addFlow.start(widget) },
            colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(56.dp),
        ) {
            Text("+ Add to Home Screen", fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.titleMedium.fontSize)
        }
    }

    addFlow.Dialogs()
}

/** One style thumbnail: the widget preview rendered with that style's
 *  own treatment, so the picker shows what each style actually looks
 *  like — 3D raised with shadow + gloss, Simple flat with a thin
 *  border, Minimal small with lots of whitespace. */
@Composable
private fun StyleThumb(
    widget: WidgetInfo,
    styleId: String,
    themeBg: Color,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val borderWidth = if (selected) 2.dp else 1.dp
    val borderColor = if (selected) accent else MaterialTheme.colorScheme.outline
    val shape = RoundedCornerShape(12.dp)
    when (styleId) {
        WidgetHubPrefs.STYLE_3D -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, shape)
                .clip(shape)
                .background(themeBg)
                .border(borderWidth, borderColor, shape)
                .clickable { onClick() }
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            PreviewImage(
                drawableRes = widget.previewRes,
                contentDescription = "3D style preview",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = 0.35f),
                            0.6f to Color.Transparent,
                        ),
                    ),
            )
        }
        WidgetHubPrefs.STYLE_SIMPLE -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(borderWidth, borderColor, shape)
                .clickable { onClick() }
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            PreviewImage(
                drawableRes = widget.previewRes,
                contentDescription = "Simple style preview",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        WidgetHubPrefs.STYLE_SKETCH -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { rotationZ = -1.5f }
                .clip(shape)
                .background(Color(0xFFFFFEF8))
                .border(2.dp, Color(0xFF333333), shape)
                .clickable { onClick() }
                .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            PreviewImage(
                drawableRes = widget.previewRes,
                contentDescription = "Sketch style preview",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        else -> Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(borderWidth, borderColor, shape)
                .clickable { onClick() }
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            PreviewImage(
                drawableRes = widget.previewRes,
                contentDescription = "Minimal style preview",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(0.7f),
            )
        }
    }
}

/**
 * v2.1: live-drawn preview for tintable clock faces. The big preview
 * on the detail screen is drawn by the SAME WidgetUtils calls as the
 * home-screen widget (drawClockFaceBitmap + styleClockBitmap), not
 * the static previewRes PNG — so picking a face colour, shadow or
 * time format redraws it right away, exactly as the widget will
 * look. It refreshes every minute while the screen is open, so the
 * time stays current. The tint / shadow / timeFormat params are
 * recompute keys: styleClockBitmap reads the saved prefs itself.
 * Non-tintable widgets fall back to the async PreviewImage.
 */
@Composable
private fun LiveClockPreview(
    widget: WidgetInfo,
    tint: Int,
    shadow: Boolean,
    timeFormat: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var bitmap by remember(widget.id) { mutableStateOf<Bitmap?>(null) }
    var minutesTick by remember(widget.id) { mutableIntStateOf(0) }
    LaunchedEffect(widget.id) {
        while (true) {
            delay(60_000)
            minutesTick++
        }
    }
    LaunchedEffect(widget.id, tint, shadow, timeFormat, minutesTick) {
        bitmap = withContext(Dispatchers.Default) {
            WidgetUtils.drawClockFaceBitmap(context, widget.id)?.let {
                WidgetUtils.styleClockBitmap(context, widget.id, it)
            }
        }
    }
    val drawn = bitmap
    if (drawn != null) {
        Image(
            bitmap = drawn.asImageBitmap(),
            contentDescription = "${widget.name} preview",
            contentScale = ContentScale.FillWidth,
            modifier = modifier,
        )
    } else {
        PreviewImage(
            drawableRes = widget.previewRes,
            contentDescription = "${widget.name} preview",
            modifier = modifier,
        )
    }
}

/** Big preview on the detail screen: live-drawn for tintable clocks,
 *  static PNG for everything else (same rule as the Face Colour card:
 *  CLOCK + AOD faces except aod_music and date_day). */
@Composable
private fun DetailPreviewImage(
    widget: WidgetInfo,
    tint: Int,
    shadow: Boolean,
    timeFormat: String,
    modifier: Modifier = Modifier,
) {
    val isTintableClock = (widget.category == Category.CLOCK ||
        widget.category == Category.AOD) &&
        widget.id != "aod_music" && widget.id != "date_day"
    if (isTintableClock) {
        LiveClockPreview(
            widget = widget,
            tint = tint,
            shadow = shadow,
            timeFormat = timeFormat,
            modifier = modifier,
        )
    } else {
        PreviewImage(
            drawableRes = widget.previewRes,
            contentDescription = "${widget.name} preview",
            modifier = modifier,
        )
    }
}

@Composable
private fun OptionRowHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    title: String,
    value: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = brightenForDark(MaterialTheme.colorScheme.primary), modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        Icon(
            Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            modifier = Modifier.size(18.dp),
        )
    }
}

/**
 * Last-known device location → city name, using only framework APIs
 * (LocationManager + Geocoder — no new dependencies). Returns
 * (city, lat, lon) or null when no location / no name is available.
 */
@Suppress("DEPRECATION")
private fun lookupCityFromDevice(context: Context): Triple<String, Float, Float>? {
    return try {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return null
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val location = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        ).firstNotNullOfOrNull { provider ->
            try {
                manager.getLastKnownLocation(provider)
            } catch (_: Exception) {
                null
            }
        } ?: return null
        val addresses = Geocoder(context, Locale.getDefault())
            .getFromLocation(location.latitude, location.longitude, 1)
        val name = addresses?.firstOrNull()?.locality
            ?: addresses?.firstOrNull()?.subAdminArea
            ?: return null
        Triple(name, location.latitude.toFloat(), location.longitude.toFloat())
    } catch (_: Exception) {
        null
    }
}
