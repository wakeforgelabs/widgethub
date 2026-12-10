package com.widgethub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgethub.app.Category
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetInfo

/**
 * Home tab, GLASSIFY-style gallery on top of the AuraWidgets theme
 * (black background, dark-orange accent — Jeetu: "Aurawidgets rhga").
 *
 * Layout like Jeetu's gallery screenshot (2026-12-10): orange orb logo
 * + big white "AuraWidgets" title at the top, a rounded search pill
 * under it, a horizontally scrollable row of category chips (Popular
 * selected, orange), then a 2-column grid of frosted-glass cards —
 * preview filling the card, widget name in small orange capitals
 * inside the card at the bottom-left. Tapping a card opens the detail
 * screen.
 *
 * Our widgets and categories only — no Icons / Themes / Walls tabs
 * (those features do not exist, and dead tabs are forbidden). The
 * bottom tabs stay Home / Library / Settings (see MainActivity).
 */
private enum class GalleryFilter(val label: String) {
    POPULAR("Popular"),
    ALL("All"),
    NEW("New"),
    CLOCK("Clock"),
    DIGITAL("Digital"),
    ANALOG("Analog"),
    WEATHER("Weather"),
    CALENDAR("Calendar"),
    BATTERY("Battery"),
    HEALTH("Health"),
    STEPS("Steps"),
    MUSIC("Music"),
    NOTHING("Nothing"),
    MORE("More"),
}

/**
 * "New" = the newest home-screen faces: the v1.8 glyph set (Pixel
 * Signature colour variants, Retro Pixel, Pixel Outline) plus the
 * v1.9 digit faces. One list to change if Jeetu wants other faces
 * here.
 */
private val NEW_WIDGET_IDS = listOf(
    "pixel_sig_mint", "pixel_sig_pink", "pixel_sig_white",
    "retro_pixel", "pixel_outline",
    "digital_condensed_outline", "digital_dot_accent",
    "digital_stencil_bold", "digital_striped_retro", "digital_dot_matrix",
)

private fun widgetsFor(filter: GalleryFilter): List<WidgetInfo> {
    // The former AOD faces are clock widgets too — since the AOD tab
    // was removed (Jeetu, 2026-12-07) and the faces were reclassified
    // as Digital/Analog clocks, they are listed here under All, Clock,
    // Digital and Analog like every other clock face.
    val catalogue = WidgetCatalog.all
    return when (filter) {
        GalleryFilter.POPULAR ->
            WidgetCatalog.popular()
        GalleryFilter.ALL -> catalogue
        GalleryFilter.NEW ->
            NEW_WIDGET_IDS.mapNotNull { WidgetCatalog.byId(it) }
        GalleryFilter.CLOCK ->
            catalogue.filter { it.category == Category.CLOCK }
        GalleryFilter.DIGITAL ->
            catalogue.filter { it.id in WidgetCatalog.DIGITAL_CLOCK_IDS }
        GalleryFilter.ANALOG ->
            catalogue.filter { it.id in WidgetCatalog.ANALOG_CLOCK_IDS }
        GalleryFilter.WEATHER ->
            catalogue.filter { it.category == Category.WEATHER }
        GalleryFilter.CALENDAR ->
            catalogue.filter { it.category == Category.CALENDAR }
        GalleryFilter.BATTERY ->
            catalogue.filter { it.category == Category.BATTERY }
        GalleryFilter.HEALTH ->
            catalogue.filter { it.category == Category.HEALTH }
        GalleryFilter.STEPS ->
            catalogue.filter { it.category == Category.STEPS }
        GalleryFilter.MUSIC ->
            catalogue.filter { it.category == Category.MUSIC }
        GalleryFilter.NOTHING ->
            catalogue.filter { it.category == Category.NOTHING }
        GalleryFilter.MORE ->
            catalogue.filter { it.category == Category.MORE }
    }
}

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    accent: Color,
    onWidgetClick: (WidgetInfo) -> Unit,
) {
    // The screenshot's first screen is Popular, so the gallery opens
    // there. The search filters the current chip's widgets by name.
    var filter by remember { mutableStateOf(GalleryFilter.POPULAR) }
    var query by remember { mutableStateOf("") }
    val widgets = remember(filter, query) {
        widgetsFor(filter).filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Header like Jeetu's screenshot: orange orb logo + big white
        // "AuraWidgets" title. No settings/flame circles here —
        // Settings lives on the bottom tab, Popular is a chip below.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        ) {
            WidgetHubLogo(modifier = Modifier.size(52.dp))
            Text(
                "AuraWidgets",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.padding(start = 14.dp),
            )
        }

        // Search — filters the gallery by widget name, live.
        TextField(
            value = query,
            onValueChange = { query = it },
            placeholder = {
                Text("Search widgets...", color = Color.White.copy(alpha = 0.45f))
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.55f),
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF1C1C1F),
                unfocusedContainerColor = Color(0xFF1C1C1F),
                disabledContainerColor = Color(0xFF1C1C1F),
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = accent,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        )

        // Category chips — horizontally scrollable, like the reference.
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.padding(top = 14.dp, bottom = 14.dp),
        ) {
            items(GalleryFilter.values(), key = { it.name }) { item ->
                GalleryChip(
                    label = item.label,
                    selected = filter == item,
                    accent = accent,
                    onClick = { filter = item },
                )
            }
        }

        // 2-column grid of glass cards. A search with no match gets a
        // plain empty state instead of a blank grid.
        if (widgets.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (query.isBlank()) "No widgets here yet"
                    else "No widgets found for \"$query\"",
                    color = Color.White.copy(alpha = 0.55f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                modifier = Modifier.weight(1f),
            ) {
                items(widgets, key = { it.id }) { widget ->
                    WidgetGridCard(
                        widget = widget,
                        onClick = { onWidgetClick(widget) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) accent else Color(0xFF1C1C1F))
            .border(
                1.dp,
                if (selected) Color.Transparent else Color(0xFF2A2A2E),
                RoundedCornerShape(50),
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
    }
}

/**
 * Glass card like Jeetu's screenshot: a frosted dark tile with a warm
 * gradient border (bright at the top, orange glow at the bottom), a
 * soft top gloss, the preview filling the card (fitted, never
 * cropped), and the widget name in small orange capitals inside the
 * card at the bottom-left, over a subtle scrim. The name no longer
 * sits under the card. No Add button here (Add lives only on the
 * detail screen), no heart here (favourite from the detail screen;
 * favourites are listed in the Library tab). Tapping the card opens
 * the detail screen.
 */
@Composable
fun WidgetGridCard(
    widget: WidgetInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Gallery card — frosted glass like Jeetu's screenshot: warm
    // dark gradient, a soft light bloom behind the preview (so dark
    // faces like Line Clock stay readable on the dark card), a warm
    // glow border that is bright at the top and orange at the
    // bottom, and a top gloss. The first version used a near-black
    // cool gradient with a faint 1dp border and read as flat dark
    // grey on a real phone (2026-12-11).
    val cardShape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(cardShape)
            .background(GlassBackgroundBrush)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = size.minDimension * 0.65f,
                    ),
                )
            }
            .border(1.5.dp, GlassBorderBrush, cardShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        PreviewImage(
            drawableRes = widget.previewRes,
            contentDescription = "${widget.name} preview",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(8.dp),
        )
        // Top gloss, like the screenshot's frosted tiles.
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
        // Bottom scrim so the orange label always reads.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(52.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.55f),
                    ),
                ),
        )
        Text(
            widget.name.uppercase(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFFB923C),
            letterSpacing = 0.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
        )
    }
}

/**
 * The AuraWidgets logo: a glowing orange glass orb with thin rings,
 * bare on transparent — no dark square behind it, exactly like
 * Jeetu's gallery screenshot (2026-12-10). The square made the
 * header look like a launcher icon instead of the reference.
 * Used in the header, the splash screen, the onboarding screens
 * and the Library about card.
 */
@Composable
fun WidgetHubLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            val ringWidth = (size.minDimension * 0.014f).coerceAtLeast(1.5f)
            drawCircle(
                color = Color(0xFFEA580C),
                radius = r * 0.46f,
                center = c,
                style = Stroke(width = ringWidth),
            )
            drawCircle(
                color = Color(0xFFFB923C),
                radius = r * 0.38f,
                center = c,
                style = Stroke(width = ringWidth),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFC08A),
                        Color(0xFFFB923C),
                        Color(0xFFEA580C),
                        Color(0xFF9A3412),
                    ),
                    center = c + Offset(-r * 0.06f, -r * 0.06f),
                    radius = r * 0.32f,
                ),
                radius = r * 0.25f,
                center = c,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = r * 0.07f,
                center = c + Offset(-r * 0.09f, -r * 0.10f),
            )
        }
    }
}
