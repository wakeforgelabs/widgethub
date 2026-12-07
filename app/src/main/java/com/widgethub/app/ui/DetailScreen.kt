package com.widgethub.app.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import com.widgethub.app.AodModeActivity
import com.widgethub.app.AodService
import com.widgethub.app.Category
import com.widgethub.app.PermissionKind
import com.widgethub.app.WeatherRepository
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetInfo
import com.widgethub.app.WidgetUpdateScheduler
import com.widgethub.app.widgets.WidgetUtils
import kotlin.math.roundToInt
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
    "gradient" to "Theme",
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
 * Widget detail screen, GLASSIFY-style: big preview on a wallpaper
 * backdrop (frosted glass panel), name + one-line description, a
 * "Background" section (Enable / Fill / Customize — the preview
 * backdrop only, the live widget stays transparent), a "Content"
 * section with the face-variant grid (selected variant gets a white
 * border) and a Customize row that scrolls to the detail options,
 * then "Customize" (City / Time format / Size / Face Colour / Text
 * Color / Show Percentage — only the rows that apply to this widget),
 * a Permissions section, favourite heart + a check button in the top
 * bar, and a big "+ Add to Home Screen" button that uses the
 * permission-first flow.
 *
 * Honest notes kept in the UI: the S/M/L size is display-only (the real
 * size depends on the launcher), and style/background choices are saved
 * per widget and shown in the preview here — the live home-screen
 * widget keeps its own transparent design.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    widget: WidgetInfo,
    accent: Color,
    themeBg: Color,
    onBack: () -> Unit,
    // AOD now lives here, not in a tab (Jeetu, 2026-12-07): tapping
    // "Set as AOD" opens the AOD setup overlay with this clock
    // preselected. Defaults to no-op so older call sites keep working.
    onOpenAodSetup: (String) -> Unit = {},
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
    var clockOutline by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.widgetOutline(context, widget.id))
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
    fun applyClockOutline(on: Boolean) {
        clockOutline = on
        WidgetHubPrefs.setWidgetOutline(context, widget.id, on)
        WidgetUtils.refreshAllAsync(context)
    }
    var bgChoice by remember(widget.id) {
        mutableStateOf(prefs.getString(bgKey, "gradient") ?: "gradient")
    }
    // Background section (GLASSIFY detail layout): the wallpaper backdrop
    // behind the big preview. Enable toggles it; Fill picks which
    // wallpaper; both are saved per widget. The LIVE widget stays
    // transparent — this only changes the preview backdrop here.
    val bgEnabledKey = "detail_bg_enabled_${widget.id}"
    var bgEnabled by remember(widget.id) {
        mutableStateOf(prefs.getBoolean(bgEnabledKey, true))
    }
    fun applyBgEnabled(on: Boolean) {
        bgEnabled = on
        prefs.edit { putBoolean(bgEnabledKey, on) }
    }
    fun applyBgChoice(choice: String) {
        bgChoice = choice
        prefs.edit { putString(bgKey, choice) }
    }
    var showFillPicker by remember { mutableStateOf(false) }
    // Scroll anchor for the Content section's "Customize" row: it scrolls
    // down to the detail options (Time format / Face colour / ...) below.
    val scrollState = rememberScrollState()
    var optionsOffsetPx by remember { mutableStateOf(0) }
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
    val isDigitalClock = widget.id in WidgetCatalog.DIGITAL_CLOCK_IDS
    val isScreenTime = widget.id == "screen_time"
    val isPomodoro = widget.id == "nothing_pomodoro"
    val isTintableClock = (widget.category == Category.CLOCK ||
        widget.category == Category.AOD) &&
        widget.id != "aod_music" && widget.id != "date_day"
    val supportsStyle = isClock ||
        (widget.category == Category.AOD && widget.id != "aod_music") ||
        widget.id in NOTES_STYLE_IDS
    val hasLocationOption = widget.permissions.any {
        it.optional && it.permission == Manifest.permission.ACCESS_FINE_LOCATION
    }
    val hasCustomOptions = hasLocationOption || supportsStyle || isDigitalClock || isScreenTime || isPomodoro || isTintableClock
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
        // Top bar: back + widget title + favourite heart.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                widget.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
            )
            IconButton(
                onClick = {
                    isFavorite = !isFavorite
                    WidgetHubPrefs.setFavorite(context, widget.id, isFavorite)
                },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
            ) {
                Icon(
                    if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                    tint = if (isFavorite) Color(0xFFEC4899) else MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(8.dp))
            // Apply (check) — same action as "+ Add to Home Screen" below:
            // the permission-first Add flow for this widget.
            IconButton(
                onClick = { addFlow.start(widget) },
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent),
            ) {
                Icon(Icons.Filled.Check, contentDescription = "Add widget", tint = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Big preview on a wallpaper backdrop, like the GLASSIFY
            // reference: the widget sits on a frosted glass panel over a
            // diagonal wallpaper. The backdrop is the preview only — the
            // live home-screen widget stays transparent. Turning
            // Background off shows the preview on plain black instead.
            val wallpaperBrush: Brush = when {
                !bgEnabled -> Brush.linearGradient(
                    listOf(Color(0xFF0B0B0E), Color(0xFF0B0B0E)),
                )
                bgChoice == "purple" -> Brush.linearGradient(
                    listOf(Color(0xFFE9E4FF), Color(0xFFC9B8F5)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                )
                bgChoice == "blue" -> Brush.linearGradient(
                    listOf(Color(0xFFD6E6FF), Color(0xFFA8C8F0)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                )
                bgChoice == "pink" -> Brush.linearGradient(
                    listOf(Color(0xFFFFDCE8), Color(0xFFF5B8CC)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                )
                bgChoice == "green" -> Brush.linearGradient(
                    listOf(Color(0xFFD9F5E3), Color(0xFFA8E0BC)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                )
                else -> Brush.linearGradient(
                    listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF1E3A8A), Color(0xFF0F172A)),
                    start = Offset.Zero,
                    end = Offset.Infinite,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(wallpaperBrush)
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Frosted glass panel behind the widget, like the
                // reference's glass square over the wallpaper.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DetailPreviewImage(
                        widget = widget,
                        style = style,
                        tint = clockTint,
                        shadow = clockShadow,
                        outline = clockOutline,
                        timeFormat = timeFormat,
                        modifier = Modifier.fillMaxWidth(),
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

            // Background — the wallpaper behind the big preview above
            // (GLASSIFY detail layout). Enable toggles the wallpaper;
            // Fill picks which one; Customize opens the fill picker.
            // This is the preview backdrop only — the live home-screen
            // widget stays transparent.
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Background",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Enable", style = MaterialTheme.typography.bodyLarge)
                        Switch(
                            checked = bgEnabled,
                            onCheckedChange = { applyBgEnabled(it) },
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFillPicker = !showFillPicker },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Fill", style = MaterialTheme.typography.bodyLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                BG_LABELS[bgChoice] ?: "Theme",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            )
                            Icon(
                                Icons.Filled.KeyboardArrowDown,
                                contentDescription = if (showFillPicker) "Hide fills" else "Show fills",
                            )
                        }
                    }
                    if (showFillPicker) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BG_CHOICES.forEach { (id, color) ->
                                val selectedFill = bgChoice == id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (id == "gradient") {
                                                Brush.linearGradient(
                                                    listOf(Color(0xFF1E1B4B), Color(0xFF4C1D95), Color(0xFF1E3A8A)),
                                                    start = Offset.Zero,
                                                    end = Offset.Infinite,
                                                )
                                            } else {
                                                Brush.linearGradient(listOf(color, color))
                                            },
                                        )
                                        .border(
                                            if (selectedFill) 2.dp else 1.dp,
                                            if (selectedFill) Color.White else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(12.dp),
                                        )
                                        .clickable { applyBgChoice(id) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selectedFill) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = "Selected",
                                            tint = if (id == "gradient") Color.White else Color(0xFF1A1A1A),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showFillPicker = true },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Customize", style = MaterialTheme.typography.bodyLarge)
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Customize background")
                    }
                }
            }

            if (hasCustomOptions) {
                Text(
                    "Customize",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .padding(top = 8.dp)
                        .onGloballyPositioned { coords ->
                            // positionInParent()/positionInWindow()/
                            // positionInRoot() are extension functions in
                            // androidx.compose.ui.layout that this file
                            // does not import, so they do not resolve
                            // here. Use the member equivalents instead —
                            // identical results: the header's offset
                            // inside the scrollable Column is what
                            // animateScrollTo needs.
                            val parent = coords.parentLayoutCoordinates
                            optionsOffsetPx = if (parent != null) {
                                parent.windowToLocal(coords.localToWindow(Offset.Zero)).y.roundToInt()
                            } else {
                                coords.localToRoot(Offset.Zero).y.roundToInt()
                            }
                        },
                )
            }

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
                    }
                }
            }

            // Style — 3D / Simple / Minimal (and Sketch for Notes).
            if (supportsStyle) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Content — the face-variant grid (GLASSIFY detail
                        // layout). The selected variant gets a white border,
                        // like the reference; "New" marks the section.
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Content",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF2563EB))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    "New",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            styleOptions.forEach { (id, name, _) ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    StyleThumb(
                                        widget = widget,
                                        styleId = id,
                                        themeBg = themeBg,
                                        selected = style == id,
                                        onClick = { applyStyle(id) },
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (style == id) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { scrollState.animateScrollTo(optionsOffsetPx) }
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Customize", style = MaterialTheme.typography.bodyLarge)
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Open customization options")
                        }
                    }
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                WidgetHubPrefs.TIME_FORMAT_SYSTEM to "Auto",
                                WidgetHubPrefs.TIME_FORMAT_12 to "12h",
                                WidgetHubPrefs.TIME_FORMAT_24 to "24h",
                            ).forEach { (id, shortLabel) ->
                                val selected = timeFormat == id
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) accent else Color.Transparent)
                                        .clickable { applyTimeFormat(id) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        shortLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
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
                                    pair.forEach { (id, name, _) ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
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
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pomodoro duration — Nothing Pomodoro only.
            if (isPomodoro) {
                var pomoMin by remember(widget.id) {
                    mutableIntStateOf(WidgetHubPrefs.pomodoroMinutes(context))
                }
                val presets = remember { listOf(15, 25, 45, 60) }
                var customPomo by remember(widget.id) {
                    mutableStateOf(pomoMin !in presets)
                }
                var customPomoText by remember(widget.id) {
                    mutableStateOf(pomoMin.toString())
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        OptionRowHeader(
                            icon = Icons.Filled.Schedule,
                            title = "Focus duration",
                            value = "$pomoMin min",
                        )
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            presets.forEach { mins ->
                                val selected = !customPomo && pomoMin == mins
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) accent else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            customPomo = false
                                            pomoMin = mins
                                            WidgetHubPrefs.setPomodoroMinutes(context, mins)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 9.dp),
                                ) {
                                    Text(
                                        "${mins}m",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (customPomo) accent else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { customPomo = true }
                                    .padding(horizontal = 14.dp, vertical = 9.dp),
                            ) {
                                Text(
                                    "Custom",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (customPomo) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                        if (customPomo) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = customPomoText,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    customPomoText = digits
                                    digits.toIntOrNull()?.takeIf { it in 1..180 }?.let { m ->
                                        pomoMin = m
                                        WidgetHubPrefs.setPomodoroMinutes(context, m)
                                    }
                                },
                                label = { Text("Minutes (1–180)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Face Colour + Shadow — tintable clock & AOD faces only.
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
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Drop Shadow", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Switch(
                                checked = clockShadow,
                                onCheckedChange = { applyClockShadow(it) },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Outline", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Switch(
                                checked = clockOutline,
                                onCheckedChange = { applyClockOutline(it) },
                            )
                        }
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
                    }
                }
            }

            // Lock Screen / AOD — shown only when Android 16+ lock-screen widgets
            // are supported OR when this face supports AOD Mode.
            val supportsAodMode = (widget.category == Category.AOD ||
                widget.category == Category.CLOCK) &&
                widget.id != "date_day"
            if (Build.VERSION.SDK_INT >= 36 || supportsAodMode) {
                Text(
                    if (supportsAodMode) "Always On Display" else "Lock Screen",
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
                        if (Build.VERSION.SDK_INT >= 36) {
                            Text("Add to Lock Screen", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Long-press lock screen → Customize → Widgets → \"${widget.name}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        if (supportsAodMode) {
                            if (Build.VERSION.SDK_INT >= 36) Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = { onOpenAodSetup(widget.id) },
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Set as AOD", fontWeight = FontWeight.Bold)
                            }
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
                                Text("Preview in AOD Mode", fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.height(12.dp))
                            var aodTimeoutSec by remember(widget.id) {
                                mutableIntStateOf(WidgetHubPrefs.aodTimeoutSec(context))
                            }
                            val presetTimeouts = remember {
                                listOf(10 to "10 sec", 15 to "15 sec", 20 to "20 sec", 30 to "30 sec", 60 to "1 min")
                            }
                            var showCustomTimeout by remember(widget.id) {
                                mutableStateOf(presetTimeouts.none { it.first == aodTimeoutSec })
                            }
                            var customSecText by remember(widget.id) {
                                mutableStateOf(aodTimeoutSec.toString())
                            }
                            Text(
                                "Turn off after",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(8.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                presetTimeouts.forEach { (secs, label) ->
                                    val selected = !showCustomTimeout && aodTimeoutSec == secs
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (selected) accent else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable {
                                                showCustomTimeout = false
                                                aodTimeoutSec = secs
                                                WidgetHubPrefs.setAodTimeoutSec(context, secs)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (showCustomTimeout) accent else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { showCustomTimeout = true }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        "Custom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (showCustomTimeout) Color.White else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            if (showCustomTimeout) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = customSecText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(4)
                                        customSecText = digits
                                        digits.toIntOrNull()?.takeIf { it > 0 }?.let { sec ->
                                            aodTimeoutSec = sec
                                            WidgetHubPrefs.setAodTimeoutSec(context, sec)
                                        }
                                    },
                                    label = { Text("Custom duration (seconds)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            var aodScale by remember(widget.id) {
                                mutableFloatStateOf(WidgetHubPrefs.aodClockScale(context))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Clock size", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text("${(aodScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = brightenForDark(accent))
                            }
                            Slider(
                                value = aodScale,
                                onValueChange = {
                                    aodScale = it
                                    WidgetHubPrefs.setAodClockScale(context, it)
                                },
                                valueRange = 0.65f..1.35f,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.75f to "Small", 1.0f to "Normal", 1.25f to "Large").forEach { (preset, label) ->
                                    val active = kotlin.math.abs(aodScale - preset) < 0.06f
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (active) accent else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable {
                                                aodScale = preset
                                                WidgetHubPrefs.setAodClockScale(context, preset)
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            var isAodActiveHere by remember(widget.id) {
                                mutableStateOf(
                                    WidgetHubPrefs.isAodEnabled(context) &&
                                        WidgetHubPrefs.aodFaceId(context) == widget.id,
                                )
                            }
                            var aodMsg by remember(widget.id) { mutableStateOf("") }
                            Button(
                                onClick = {
                                    if (isAodActiveHere) {
                                        WidgetHubPrefs.setAodEnabled(context, false)
                                        AodService.stop(context)
                                        isAodActiveHere = false
                                        aodMsg = "AOD turned off"
                                    } else if (!AodService.isOverlayGranted(context)) {
                                        aodMsg = "Allow Display over other apps, then tap Set as AOD again"
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    Uri.parse("package:${context.packageName}"),
                                                ),
                                            )
                                        }
                                    } else {
                                        WidgetHubPrefs.setAodFaceId(context, widget.id)
                                        WidgetHubPrefs.setAodEnabled(context, true)
                                        AodService.start(context)
                                        isAodActiveHere = true
                                        aodMsg = "AOD set to ${widget.name}"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isAodActiveHere) Color(0xFF143326) else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (isAodActiveHere) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    if (isAodActiveHere) "✓ Active as AOD (Tap to turn off)" else "Set as AOD",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (aodMsg.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    aodMsg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brightenForDark(accent),
                                )
                            }
                        }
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
    onClick: () -> Unit,
) {
    val borderWidth = if (selected) 2.dp else 1.dp
    // Selected variant gets a white border, like the GLASSIFY reference.
    val borderColor = if (selected) Color.White else MaterialTheme.colorScheme.outline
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
    style: String,
    tint: Int,
    shadow: Boolean,
    outline: Boolean,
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
    LaunchedEffect(widget.id, style, tint, shadow, outline, timeFormat, minutesTick) {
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
    style: String,
    tint: Int,
    shadow: Boolean,
    outline: Boolean,
    timeFormat: String,
    modifier: Modifier = Modifier,
) {
    val isTintableClock = (widget.category == Category.CLOCK ||
        widget.category == Category.AOD) &&
        widget.id != "aod_music" && widget.id != "date_day"
    if (isTintableClock) {
        LiveClockPreview(
            widget = widget,
            style = style,
            tint = tint,
            shadow = shadow,
            outline = outline,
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
