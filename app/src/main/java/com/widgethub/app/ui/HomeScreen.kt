package com.widgethub.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.widgethub.app.Category
import com.widgethub.app.R
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetInfo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Fixed LazyColumn position of the catalogue header (search is empty):
// 0 top bar, 1 hero, 2 categories header, 3 category LazyRow,
// 4 Popular header, 5 Popular row, 6 Featured header, 7 Featured row,
// 8 catalogue header.
private const val CATALOGUE_INDEX = 8

/** The 5 best AOD & Clock widgets featured in the 1-second rotating Hero card. */
private val HERO_SHOWCASE_IDS = listOf(
    "aod_sage_stacked",
    "digital_3d_block",
    "digital_neon_3d",
    "aod_outline_digital",
    "digital_dot_matrix",
)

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

/** 9 home-screen categories in a balanced 3×3 grid.
 *  AOD has its own dedicated bottom tab, so Nothing takes its place
 *  and every tile gets equal width and breathing room. */
private val TILES = listOf(
    CategoryTile(Category.CLOCK, Color(0xFF231D38), Color(0xFFB79CFF), Icons.Filled.AccessTime),
    CategoryTile(Category.WEATHER, Color(0xFF2D2516), Color(0xFFFBBF24), Icons.Filled.WbSunny),
    CategoryTile(Category.CALENDAR, Color(0xFF152820), Color(0xFF34D399), Icons.Filled.CalendarMonth),
    CategoryTile(Category.BATTERY, Color(0xFF2C1D13), Color(0xFFFB923C), Icons.Filled.BatteryFull),
    CategoryTile(Category.HEALTH, Color(0xFF2D1924), Color(0xFFF472B6), Icons.Filled.Favorite),
    CategoryTile(Category.STEPS, Color(0xFF132927), Color(0xFF2DD4BF), Icons.Filled.DirectionsWalk),
    CategoryTile(Category.MUSIC, Color(0xFF221A36), Color(0xFFA78BFA), Icons.Filled.MusicNote),
    CategoryTile(Category.NOTHING, Color(0xFF271B1E), Color(0xFFF87171), Icons.Filled.RadioButtonChecked),
    CategoryTile(Category.MORE, Color(0xFF172338), Color(0xFF60A5FA), Icons.Filled.MoreHoriz),
)

/**
 * Home tab, rebuilt exactly like Jeetu's reference screenshot —
 * v1.9: tapping a category opens a dedicated CategoryScreen (a new
 * destination) instead of filtering the catalogue inline. Cards are
 * uniform now (fixed 3:2 preview box, preview fitted inside) and the
 * Add button lives ONLY on the detail screen — cards just open it.
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    accent: Color,
    themeBg: Color,
    onOpenSettings: () -> Unit,
    onWidgetClick: (WidgetInfo) -> Unit,
    onCategoryClick: (Category?) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Home tab shows all home-screen widgets (AOD lives in its own tab).
    val catalogue: List<WidgetInfo> = remember {
        WidgetCatalog.all.filter { it.category != Category.AOD }
    }
    val totalCount = catalogue.size
    val categoryCount = TILES.size
    val popular = remember {
        WidgetCatalog.popular().filter { it.category != Category.AOD }
    }
    val featured3d = remember {
        FEATURED_3D_IDS.mapNotNull { id -> WidgetCatalog.all.firstOrNull { it.id == id } }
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
        // 0 — Top bar: real app icon, AuraWidgets title, settings button.
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        buildAnnotatedString {
                            append("Aura")
                            withStyle(SpanStyle(color = Color(0xFFFB923C))) { append("Widgets") }
                        },
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "Transparent • Minimal • AOD",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                ) {
                    Icon(
                        Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        // 1 — Hero showcase card: 5 best AOD & Clock faces rotating every 1s.
        item {
            HeroCard(onWidgetClick = onWidgetClick)
        }

        // 3–4 — Categories: 1 horizontal scrollable line with 3D sugary icons.
        item {
            SectionHeader(
                title = "Categories",
                onSeeAll = { onCategoryClick(null) },
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(TILES, key = { it.category.name }) { tile ->
                    CategoryTileView(
                        tile = tile,
                        onClick = { onCategoryClick(tile.category) },
                        modifier = Modifier.width(92.dp),
                    )
                }
            }
        }

        // 10–11 — Popular Widgets.
        item {
            SectionHeader(
                title = "✦ Popular Widgets",
                onSeeAll = { onCategoryClick(null) },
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
                        modifier = Modifier.width(240.dp),
                    )
                }
            }
        }

        // 12–13 — Featured 3D: the six new real-3D digital clocks (v1.3).
        item {
            SectionHeader(
                title = "✦ Featured 3D",
                onSeeAll = { onCategoryClick(Category.CLOCK) },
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
                        modifier = Modifier.width(200.dp),
                    )
                }
            }
        }

        // 14 — Catalogue: always the full list (v1.9 — categories open
        // their own screen, the Home catalogue never filters).
        item(key = "catalogue_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "All Widgets",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$totalCount widgets · $categoryCount categories",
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
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

/** Purple rounded-square logo with 4 white dots, like the reference. */
@Composable
fun WidgetHubLogo(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFEA580C), Color(0xFF9A3412)),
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
private fun HeroCard(onWidgetClick: (WidgetInfo) -> Unit) {
    val showcase = remember {
        HERO_SHOWCASE_IDS.mapNotNull { WidgetCatalog.byId(it) }
    }
    if (showcase.isEmpty()) return
    var activeIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(showcase.size) {
        while (true) {
            delay(3000L)
            activeIndex = (activeIndex + 1) % showcase.size
        }
    }
    val current = showcase[activeIndex]
    val shape = RoundedCornerShape(24.dp)

    RaisedCard(
        shape = shape,
        elevation = 14.dp,
        background = Brush.linearGradient(
            listOf(Color(0xFF1A100B), Color(0xFF0E0E12), Color(0xFF231108)),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onWidgetClick(current) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEA580C).copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            "TRANSPARENT WIDGETS",
                            color = Color(0xFFFDBA74),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        },
                        label = "hero_text",
                    ) { item ->
                        Column {
                            Text(
                                item.name,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${item.category.label}  •  ${item.sizeLabel}",
                                color = Color.White.copy(alpha = 0.65f),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEA580C))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Text(
                            if (current.category == Category.AOD) "Set AOD / Add" else "Add Widget",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF09090B))
                        .border(1.dp, Color(0xFF2C2C32), RoundedCornerShape(18.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = current,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(150))
                        },
                        label = "hero_img",
                    ) { item ->
                        PreviewImage(
                            drawableRes = item.previewRes,
                            contentDescription = item.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                showcase.forEachIndexed { idx, _ ->
                    val selected = idx == activeIndex
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(if (selected) 24.dp else 8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) Color(0xFFEA580C) else Color.White.copy(alpha = 0.25f),
                            )
                            .clickable { activeIndex = idx },
                    )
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val count = WidgetCatalog.byCategory(tile.category).size
    val shape = RoundedCornerShape(20.dp)
    val badgeShape = RoundedCornerShape(16.dp)
    val deepTint = lerp(tile.iconTint, Color.Black, 0.38f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), shape)
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
    ) {
        // 3D sugary / candy-gloss icon badge: colored gradient + drop shadow + top sugar gloss.
        Box(
            modifier = Modifier
                .size(48.dp)
                .shadow(10.dp, badgeShape, ambientColor = tile.iconTint, spotColor = tile.iconTint)
                .clip(badgeShape)
                .background(Brush.verticalGradient(listOf(tile.iconTint, deepTint))),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.52f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Icon(
                tile.icon,
                contentDescription = tile.category.label,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            tile.category.label,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            "$count",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            maxLines = 1,
        )
    }
}

/** Uniform widget card (v1.9): EVERY card is the same size, whatever
 *  the widget. The preview sits in a fixed 3:2 box and is FITTED
 *  inside it (never cropped, never stretched) on the theme
 *  background, so a square clock and a wide digital clock make
 *  identical cards. Name is one line (ellipsised), the meta row is
 *  one line — no variable-height rows. There is NO Add button here:
 *  tapping the card opens the detail screen, and Add lives only
 *  there (permission-first flow, unchanged). 3D: raised with drop
 *  shadow + top gloss (RaisedCard). */
@Composable
fun WidgetGridCard(
    widget: WidgetInfo,
    themeBg: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isFav by remember(widget.id) {
        mutableStateOf(WidgetHubPrefs.isFavorite(context, widget.id))
    }
    val cardShape = RoundedCornerShape(20.dp)
    val stageShape = RoundedCornerShape(14.dp)
    RaisedCard(
        shape = cardShape,
        elevation = 10.dp,
        modifier = modifier
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), cardShape)
            .clickable { onClick() },
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.45f)
                    .clip(stageShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF3A2A22), Color(0xFF2A2633), Color(0xFF222834)),
                        ),
                    )
                    .border(1.dp, Color(0xFF3A3542), stageShape)
                    .padding(10.dp),
            ) {
                PreviewImage(
                    drawableRes = widget.previewRes,
                    contentDescription = "${widget.name} preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC141418))
                        .clickable {
                            isFav = !isFav
                            WidgetHubPrefs.setFavorite(context, widget.id, isFav)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFav) "Remove from favorites" else "Add to favorites",
                        tint = if (isFav) Color(0xFFEC4899) else Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                widget.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFEA580C).copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text(
                        widget.sizeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFFB923C),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (widget.rating > 0f) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "${widget.rating}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium,
                    )
                } else {
                    Text(
                        widget.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
