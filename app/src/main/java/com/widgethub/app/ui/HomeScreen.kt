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
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgethub.app.Category
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetInfo

/**
 * Home tab, GLASSIFY-style gallery on top of the AuraWidgets theme
 * (black background, dark-orange accent — Jeetu: "Aurawidgets rhga").
 *
 * Layout like Jeetu's GLASSIFY reference: the app name centred at the
 * top, a horizontally scrollable row of category chips under it, then
 * a 2-column grid of rounded dark cards — preview inside the card,
 * widget name underneath it. Tapping a card opens the detail screen.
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
    onOpenSettings: () -> Unit,
    onWidgetClick: (WidgetInfo) -> Unit,
) {
    var filter by remember { mutableStateOf(GalleryFilter.ALL) }
    val widgets = remember(filter) { widgetsFor(filter) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        // Top bar: settings circle | centred app name | Popular flame.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1F))
                    .border(1.dp, Color(0xFF2A2A2E), CircleShape),
            ) {
                Icon(
                    Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                buildAnnotatedString {
                    append("Aura")
                    withStyle(SpanStyle(color = Color(0xFFFB923C))) { append("Widgets") }
                },
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = { filter = GalleryFilter.POPULAR },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1C1C1F))
                    .border(1.dp, Color(0xFF2A2A2E), CircleShape),
            ) {
                Icon(
                    Icons.Filled.Whatshot,
                    contentDescription = "Popular widgets",
                    tint = if (filter == GalleryFilter.POPULAR) accent
                    else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        // Category chips — horizontally scrollable, like the reference.
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.padding(top = 10.dp),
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

        // Filter + live count (computed, never hardcoded).
        Text(
            "${filter.label}  •  ${widgets.size} widgets",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(start = 18.dp, top = 14.dp, bottom = 10.dp),
        )

        // 2-column grid of rounded dark cards, name under each card.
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
 * GLASSIFY-style widget card: a rounded dark card holding the preview
 * (fitted, never cropped), with the widget name underneath the card —
 * like the reference. No Add button here (Add lives only on the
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
    val cardShape = RoundedCornerShape(20.dp)
    Column(modifier = modifier.clickable { onClick() }) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(cardShape)
                .background(Color(0xFF141416))
                .border(1.dp, Color(0xFF232328), cardShape)
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            PreviewImage(
                drawableRes = widget.previewRes,
                contentDescription = "${widget.name} preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            widget.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

/**
 * The AuraWidgets logo, redrawn to match the new launcher icon:
 * a dark rounded square with concentric orange rings and a glowing
 * orange orb in the centre. Used on the splash screen and as the
 * empty-state mark in the Library tab.
 */
@Composable
fun WidgetHubLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0B0B0E)),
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
