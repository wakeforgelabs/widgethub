package com.widgethub.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.widgethub.app.Category
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetInfo
import kotlinx.coroutines.launch

// Fixed LazyColumn positions (search is empty) so the hero button and the
// category tiles can scroll straight to the catalogue. v1.3: the Featured
// 3D carousel added two items (header + row) after Popular, so the
// catalogue header moved from 10 to 12.
private const val CATALOGUE_INDEX = 12

/** The six new real-3D digital clocks (v1.3), in carousel order. */
private val FEATURED_3D_IDS = listOf(
    "digital_3d_block", "digital_neon_3d", "digital_glass_3d",
    "digital_metal_3d", "digital_clay_3d", "digital_minimal_3d",
)

private data class CategoryTile(
    val category: Category,
    val bg: Color,
    val iconTint: Color,
    val icon: ImageVector,
)

/** The 9 category tiles, in the same order — v1.4: deep tinted
 *  versions of the old pastels, with brighter icon tints, so the
 *  tiles read on a dark background instead of glowing light. */
private val TILES = listOf(
    CategoryTile(Category.CLOCK, Color(0xFF2A2140), Color(0xFFB79CFF), Icons.Filled.AccessTime),
    CategoryTile(Category.WEATHER, Color(0xFF3A2E14), Color(0xFFFBBF24), Icons.Filled.WbSunny),
    CategoryTile(Category.CALENDAR, Color(0xFF14291F), Color(0xFF34D399), Icons.Filled.CalendarMonth),
    CategoryTile(Category.BATTERY, Color(0xFF33200F), Color(0xFFFB923C), Icons.Filled.BatteryFull),
    CategoryTile(Category.HEALTH, Color(0xFF331A24), Color(0xFFF472B6), Icons.Filled.Favorite),
    CategoryTile(Category.STEPS, Color(0xFF122B28), Color(0xFF2DD4BF), Icons.Filled.DirectionsWalk),
    CategoryTile(Category.MUSIC, Color(0xFF241B3D), Color(0xFFA78BFA), Icons.Filled.MusicNote),
    CategoryTile(Category.AOD, Color(0xFF1A1A1A), Color(0xFFFFFFFF), Icons.Filled.NightsStay),
    CategoryTile(Category.MORE, Color(0xFF16233A), Color(0xFF60A5FA), Icons.Filled.MoreHoriz),
)

/**
 * Home tab, rebuilt exactly like Jeetu's reference screenshot —
 * v1.4: dark theme (near-black background tinted by the selected
 * bokeh theme), purple logo + "Widgets / Smart Widgets, Better You",
 * purple gradient hero, dark tinted category tiles, a separate
 * Nothing section, "Popular Widgets", then the full catalogue.
 * Widget previews sit on the theme bokeh background (never a
 * checkerboard, never a black block) — the widgets themselves stay
 * transparent on the real home screen.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    accent: Color,
    themeBg: Color,
    onOpenSettings: () -> Unit,
    onWidgetClick: (WidgetInfo) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val addFlow = rememberAddWidgetFlow()
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }

    val totalCount = WidgetCatalog.all.size
    val popular = remember { WidgetCatalog.popular() }
    val nothingWidgets = remember { WidgetCatalog.byCategory(Category.NOTHING) }
    val aodWidgets = remember { WidgetCatalog.byCategory(Category.AOD) }
    val featured3d = remember {
        FEATURED_3D_IDS.mapNotNull { id -> WidgetCatalog.all.firstOrNull { it.id == id } }
    }

    val catalogue: List<WidgetInfo> = remember(selectedCategory) {
        selectedCategory?.let { WidgetCatalog.byCategory(it) } ?: WidgetCatalog.all
    }
    val searchResults = remember(query) {
        if (query.isBlank()) emptyList()
        else {
            val q = query.trim().lowercase()
            WidgetCatalog.all.filter {
                it.name.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.category.label.lowercase().contains(q)
            }
        }
    }
    fun scrollToCatalogue() {
        scope.launch { listState.animateScrollToItem(CATALOGUE_INDEX) }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(themeBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // 0 — Top bar: logo, title, gear.
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                WidgetHubLogo(modifier = Modifier.size(56.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Widgets",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Smart Widgets, Better You",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Icon(Icons.Filled.Settings, contentDescription = "Settings")
                }
            }
        }

        // 1 — Search.
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search widgets...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (query.isNotBlank()) {
            item {
                SectionHeader(
                    title = "Search results (${searchResults.size})",
                    onSeeAll = null,
                )
            }
            items(searchResults.chunked(2), key = { it.first().id }) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { widget ->
                        WidgetGridCard(
                            widget = widget,
                            themeBg = themeBg,
                            accent = accent,
                            onClick = { onWidgetClick(widget) },
                            onAdd = { addFlow.start(widget) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (searchResults.isEmpty()) {
                item {
                    Text(
                        "No widget matches “$query”. Try “clock”, “weather” or “music”.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
            return@LazyColumn
        }

        // 2 — Hero card.
        item {
            HeroCard(onExplore = ::scrollToCatalogue)
        }

        // 3–5 — Categories.
        item {
            SectionHeader(
                title = "Categories",
                onSeeAll = {
                    selectedCategory = null
                    scrollToCatalogue()
                },
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TILES.take(4).forEach { tile ->
                    CategoryTileView(
                        tile = tile,
                        selected = selectedCategory == tile.category,
                        onClick = {
                            selectedCategory = tile.category
                            scrollToCatalogue()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TILES.drop(4).forEach { tile ->
                    CategoryTileView(
                        tile = tile,
                        selected = selectedCategory == tile.category,
                        onClick = {
                            selectedCategory = tile.category
                            scrollToCatalogue()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 6–7 — Nothing: its own section, never merged into More.
        item {
            SectionHeader(
                title = "Nothing",
                onSeeAll = {
                    selectedCategory = Category.NOTHING
                    scrollToCatalogue()
                },
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(nothingWidgets, key = { it.id }) { widget ->
                    WidgetGridCard(
                        widget = widget,
                        themeBg = themeBg,
                        accent = accent,
                        onClick = { onWidgetClick(widget) },
                        onAdd = { addFlow.start(widget) },
                        modifier = Modifier.width(180.dp),
                    )
                }
            }
        }


        // AOD: its own section, like Nothing — pure black faces.
        item {
            SectionHeader(
                title = "AOD",
                onSeeAll = {
                    selectedCategory = Category.AOD
                    scrollToCatalogue()
                },
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(aodWidgets, key = { it.id }) { widget ->
                    WidgetGridCard(
                        widget = widget,
                        themeBg = themeBg,
                        accent = accent,
                        onClick = { onWidgetClick(widget) },
                        onAdd = { addFlow.start(widget) },
                        modifier = Modifier.width(180.dp),
                    )
                }
            }
        }

        // 8–9 — Popular Widgets.
        item {
            SectionHeader(
                title = "✦ Popular Widgets",
                onSeeAll = {
                    selectedCategory = null
                    scrollToCatalogue()
                },
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(popular, key = { it.id }) { widget ->
                    WidgetGridCard(
                        widget = widget,
                        themeBg = themeBg,
                        accent = accent,
                        onClick = { onWidgetClick(widget) },
                        onAdd = { addFlow.start(widget) },
                        modifier = Modifier.width(240.dp),
                    )
                }
            }
        }

        // 10–11 — Featured 3D: the six new real-3D digital clocks (v1.3).
        item {
            SectionHeader(
                title = "✦ Featured 3D",
                onSeeAll = {
                    selectedCategory = Category.CLOCK
                    scrollToCatalogue()
                },
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(featured3d, key = { it.id }) { widget ->
                    WidgetGridCard(
                        widget = widget,
                        themeBg = themeBg,
                        accent = accent,
                        onClick = { onWidgetClick(widget) },
                        onAdd = { addFlow.start(widget) },
                        modifier = Modifier.width(200.dp),
                    )
                }
            }
        }

        // 12+ — Catalogue (filtered by the tapped category tile).
        item(key = "catalogue_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selectedCategory?.label ?: "All Widgets",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$totalCount widgets · 9 categories",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                )
            }
        }
        items(catalogue.chunked(2), key = { it.first().id }) { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { widget ->
                    WidgetGridCard(
                        widget = widget,
                        themeBg = themeBg,
                        accent = accent,
                        onClick = { onWidgetClick(widget) },
                        onAdd = { addFlow.start(widget) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    addFlow.Dialogs()
}

/** Purple rounded-square logo with 4 white dots, like the reference. */
@Composable
fun WidgetHubLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF8B5CF6), Color(0xFF6D28D9)),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.55f)) {
            val r = size.minDimension / 5.2f
            val dx = size.width / 4f
            val dy = size.height / 4f
            listOf(
                Offset(dx, dy),
                Offset(size.width - dx, dy),
                Offset(dx, size.height - dy),
                Offset(size.width - dx, size.height - dy),
            ).forEach { drawCircle(color = Color.White, radius = r, center = it) }
        }
    }
}

@Composable
private fun HeroCard(onExplore: () -> Unit) {
    // 3D: strong drop shadow + glossy top highlight + dark bottom bevel
    // (RaisedCard) over the purple gradient — depth obvious, not subtle.
    RaisedCard(
        shape = RoundedCornerShape(28.dp),
        elevation = 18.dp,
        background = Brush.linearGradient(
            listOf(Color(0xFF7C3AED), Color(0xFF5B21B6), Color(0xFF4C1D95)),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        buildAnnotatedString {
                            append("Add Smart\n")
                            withStyle(SpanStyle(color = WidgetHubPinkLight)) { append("Widgets") }
                            append(" to Your\nHome Screen")
                        },
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 30.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Quick • Beautiful • Useful",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .clickable { onExplore() }
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                    ) {
                        Text(
                            "Explore Widgets",
                            color = Color(0xFF1B1530),
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color(0xFF1B1530),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                // Mini phone mockup: two layered cards (one tilted back,
                // one tilted forward) so the hero reads as a 3D stack,
                // not a flat picture — clock + weather on a dark card.
                Box(modifier = Modifier.width(110.dp)) {
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(132.dp)
                            .graphicsLayer { rotationZ = 8f; translationX = 14f; translationY = 10f }
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF8B5CF6).copy(alpha = 0.55f)),
                    ) { }
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .graphicsLayer { rotationZ = -7f }
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF1E1B2E))
                            .padding(12.dp),
                    ) {
                        Column {
                            Text(
                                "9:41",
                                color = Color.White,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                "Mon, Dec 2",
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.WbSunny,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "24°C",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onSeeAll: (() -> Unit)?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        if (onSeeAll != null) {
            TextButton(onClick = onSeeAll) {
                Text(
                    "See All →",
                    color = brightenForDark(MaterialTheme.colorScheme.primary),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun CategoryTileView(
    tile: CategoryTile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = WidgetCatalog.byCategory(tile.category).size
    // 3D: dark tinted tile, raised with a deeper drop shadow + top gloss
    // (RaisedCard), clearer icon, and a "N widgets" count.
    RaisedCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 12.dp,
        background = Brush.linearGradient(listOf(tile.bg, tile.bg)),
        modifier = modifier.clickable { onClick() },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 4.dp),
        ) {
        Icon(
            tile.icon,
            contentDescription = tile.category.label,
            tint = tile.iconTint,
            modifier = Modifier.size(32.dp),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            tile.category.label,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            "$count widgets",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        )
        if (selected) {
            Spacer(Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(brightenForDark(MaterialTheme.colorScheme.primary)),
            )
        }
        }
    }
}

/** Compact widget card: preview on the theme background, name, rating, Add.
 *  3D: raised with drop shadow + top gloss (RaisedCard). */
@Composable
private fun WidgetGridCard(
    widget: WidgetInfo,
    themeBg: Color,
    accent: Color,
    onClick: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RaisedCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 10.dp,
        modifier = modifier.clickable { onClick() },
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(themeBg),
            ) {
                Image(
                    painter = painterResource(widget.previewRes),
                    contentDescription = "${widget.name} preview",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                widget.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (widget.rating > 0f) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        "${widget.rating}  •  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }
                Text(
                    widget.sizeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .clickable { onAdd() }
                    .padding(vertical = 8.dp),
            ) {
                // Accent text on dark needs lifting (brightenForDark) —
                // the raw accent (e.g. purple, ink black) is too dim here.
                val addTint = brightenForDark(accent)
                Icon(
                    Icons.Filled.Add,
                    contentDescription = null,
                    tint = addTint,
                    modifier = Modifier.size(16.dp),
                )
                Text("Add", color = addTint, fontWeight = FontWeight.Bold)
            }
        }
    }
}
