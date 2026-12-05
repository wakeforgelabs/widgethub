package com.widgethub.app.ui

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where a wallpaper applies. */
private enum class WallpaperTarget { HOME, LOCK, BOTH }

/**
 * Wallpapers tab (v1.2, improved v1.3, redesigned v1.4): a premium
 * gallery that reads the JPGs from app/src/main/assets/wallpapers/
 * at runtime (see WallpaperCatalog) — no code change when files are
 * added. The 33 wallpapers are grouped into categories (Pastel, Dark,
 * Light Creative, Vibrant, Cars, Nature, 3D Premium) with filter chips
 * at the top and a section header per category. Each card is a big
 * RaisedCard preview with the wallpaper name and its style shown
 * clearly. Tapping a card opens a FULL-SCREEN preview with three
 * choices — Home only, Lock only, or Home + Lock — and the dialog
 * stays open to confirm the result instead of vanishing mid-set.
 *
 * Colours come from MaterialTheme.colorScheme (surface, onSurface,
 * surfaceVariant, outline, primary…) so the screen looks right in
 * both the light theme and the dark default. No hardcoded white
 * cards.
 *
 * Empty state: the folder may be empty or missing right now — then the
 * screen says so honestly instead of showing placeholders.
 */
@Composable
fun WallpapersScreen(
    themeBg: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val grouped = remember { WallpaperCatalog.groupedWallpapers(context) }
    val totalCount = remember(grouped) { grouped.sumOf { it.second.size } }
    // null = "All" filter; otherwise one category.
    var selectedCategory by remember { mutableStateOf<WallpaperCatalog.WallpaperCategory?>(null) }
    var previewFile by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var settingBusy by remember { mutableStateOf(false) }
    // Confirmation state for the preview dialog: which target was just
    // applied, or whether the last apply failed.
    var appliedTarget by remember { mutableStateOf<WallpaperTarget?>(null) }
    var applyFailed by remember { mutableStateOf(false) }

    // A new preview starts with a clean confirmation state.
    LaunchedEffect(previewFile) {
        appliedTarget = null
        applyFailed = false
    }

    fun applyWallpaper(filename: String, target: WallpaperTarget) {
        settingBusy = true
        applyFailed = false
        appliedTarget = null
        status = "Setting wallpaper…"
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.assets.open("${WallpaperCatalog.ASSET_DIR}/$filename").use { input ->
                        val bitmap = BitmapFactory.decodeStream(input) ?: return@withContext false
                        val manager = WallpaperManager.getInstance(context)
                        val api24 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                        when (target) {
                            WallpaperTarget.HOME -> {
                                manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                            }
                            WallpaperTarget.LOCK -> {
                                if (api24) {
                                    // FLAG_LOCK is the real AOSP constant.
                                    // FLAG_LOCK_SCREEN does not exist.
                                    manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                                } else {
                                    // Below API 24 there is no lock-screen
                                    // flag — the plain setBitmap applies to
                                    // both screens.
                                    manager.setBitmap(bitmap)
                                }
                            }
                            WallpaperTarget.BOTH -> {
                                if (api24) {
                                    manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                                    manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                                } else {
                                    manager.setBitmap(bitmap)
                                }
                            }
                        }
                        true
                    }
                } catch (_: Exception) {
                    false
                }
            }
            settingBusy = false
            val where = when (target) {
                WallpaperTarget.HOME -> "home screen"
                WallpaperTarget.LOCK -> "lock screen"
                WallpaperTarget.BOTH -> "home + lock screen"
            }
            if (ok) {
                appliedTarget = target
                status = "Wallpaper set — ${WallpaperCatalog.prettifyName(filename)} ($where)."
            } else {
                applyFailed = true
                status = "Wallpaper set nahi ho paya — try again."
            }
        }
    }

    val visibleGroups = if (selectedCategory == null) {
        grouped
    } else {
        grouped.filter { it.first == selectedCategory }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(themeBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                "Wallpapers",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                if (totalCount == 0) {
                    "Pastel bokeh wallpapers — made to sit behind the transparent widgets."
                } else {
                    "$totalCount wallpapers in ${grouped.size} styles — made to sit behind the " +
                        "transparent widgets. Tap any card for a full-screen preview."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface.copy(alpha = 0.65f),
            )
        }

        // Filter chips: All + one per non-empty category, with counts.
        if (grouped.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    item {
                        CategoryChip(
                            label = "All",
                            count = totalCount,
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                        )
                    }
                    items(grouped, key = { it.first.name }) { (category, files) ->
                        CategoryChip(
                            label = category.title,
                            count = files.size,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                        )
                    }
                }
            }
        }

        // Last set result, shown as a banner under the header.
        if (status.isNotEmpty()) {
            item {
                FlatCard(
                    shape = RoundedCornerShape(14.dp),
                    containerColor = scheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        status,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                RaisedCard(
                    shape = RoundedCornerShape(20.dp),
                    elevation = 10.dp,
                    containerColor = scheme.surface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            "Wallpapers aa rahe hain",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Jaise hi wallpaper files app mein aa jayengi, yahin " +
                                "gallery mein dikhne lagenge. Koi code change nahi chahiye.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurface.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        } else {
            visibleGroups.forEach { (category, files) ->
                item(key = "header_${category.name}") {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                category.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "${files.size} wallpapers",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurface.copy(alpha = 0.55f),
                            )
                        }
                        Text(
                            category.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurface.copy(alpha = 0.65f),
                        )
                    }
                }
                items(files.chunked(2), key = { it.first() }) { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { filename ->
                            WallpaperCard(
                                filename = filename,
                                category = WallpaperCatalog.categoryOf(filename),
                                onOpen = { previewFile = filename },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    // Full-screen preview dialog: the image big, then Home / Lock / Both.
    // The dialog stays open while setting and shows the result, so the
    // user always sees whether it worked.
    previewFile?.let { filename ->
        val category = WallpaperCatalog.categoryOf(filename)
        Dialog(onDismissRequest = { if (!settingBusy) previewFile = null }) {
            RaisedCard(
                shape = RoundedCornerShape(24.dp),
                elevation = 16.dp,
                containerColor = scheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        WallpaperCatalog.prettifyName(filename),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${category.title} • ${category.subtitle}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurface.copy(alpha = 0.65f),
                    )
                    Spacer(Modifier.height(12.dp))
                    FullscreenWallpaperImage(
                        filename = filename,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(460.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceVariant),
                    )
                    Spacer(Modifier.height(16.dp))

                    if (appliedTarget != null) {
                        // Success confirmation — clear, and Done closes.
                        val where = when (appliedTarget) {
                            WallpaperTarget.HOME -> "home screen"
                            WallpaperTarget.LOCK -> "lock screen"
                            WallpaperTarget.BOTH -> "home + lock screen"
                            null -> ""
                        }
                        FlatCard(
                            shape = RoundedCornerShape(14.dp),
                            containerColor = scheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "✓ Wallpaper set on $where!",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { previewFile = null },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Done") }
                    } else {
                        if (applyFailed) {
                            FlatCard(
                                shape = RoundedCornerShape(14.dp),
                                containerColor = scheme.errorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    "Set nahi ho paya — dobara try karo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }
                        Text(
                            "Set as wallpaper:",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { applyWallpaper(filename, WallpaperTarget.HOME) },
                                enabled = !settingBusy,
                                modifier = Modifier.weight(1f),
                            ) { Text(if (settingBusy) "Setting…" else "Home") }
                            Button(
                                onClick = { applyWallpaper(filename, WallpaperTarget.LOCK) },
                                enabled = !settingBusy,
                                modifier = Modifier.weight(1f),
                            ) { Text(if (settingBusy) "Setting…" else "Lock") }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { applyWallpaper(filename, WallpaperTarget.BOTH) },
                            enabled = !settingBusy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (settingBusy) "Setting…" else "Home + Lock screen") }
                        TextButton(
                            onClick = { if (!settingBusy) previewFile = null },
                            enabled = !settingBusy,
                            modifier = Modifier.align(Alignment.End),
                        ) { Text("Close") }
                    }
                }
            }
        }
    }
}

/** One filter chip: label + count, filled when selected. */
@Composable
private fun CategoryChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) scheme.primary else scheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else scheme.outline,
                shape = RoundedCornerShape(999.dp),
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            "$label ($count)",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) scheme.onPrimary else scheme.onSurface,
        )
    }
}

/** The preview image at near-full resolution (sampled to max 1080px). */
@Composable
private fun FullscreenWallpaperImage(
    filename: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, filename) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open("${WallpaperCatalog.ASSET_DIR}/$filename").use { input ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(input, null, bounds)
                    var sample = 1
                    val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxSide / sample > 1080) sample *= 2
                    context.assets.open("${WallpaperCatalog.ASSET_DIR}/$filename").use { full ->
                        BitmapFactory.decodeStream(
                            full, null,
                            BitmapFactory.Options().apply { inSampleSize = sample },
                        )
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap!!.asImageBitmap(),
                contentDescription = WallpaperCatalog.prettifyName(filename),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text("Loading…", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        }
    }
}

@Composable
private fun WallpaperCard(
    filename: String,
    category: WallpaperCatalog.WallpaperCategory,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    // Sampled-down decode in a coroutine so the grid stays light.
    val bitmap by produceState<Bitmap?>(initialValue = null, filename) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open("${WallpaperCatalog.ASSET_DIR}/$filename").use { input ->
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeStream(input, null, bounds)
                    var sample = 1
                    val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                    while (maxSide / sample > 800) sample *= 2
                    context.assets.open("${WallpaperCatalog.ASSET_DIR}/$filename").use { full ->
                        BitmapFactory.decodeStream(
                            full, null,
                            BitmapFactory.Options().apply { inSampleSize = sample },
                        )
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    RaisedCard(
        shape = RoundedCornerShape(20.dp),
        elevation = 10.dp,
        containerColor = scheme.surface,
        modifier = modifier.clickable { onOpen() },
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = WallpaperCatalog.prettifyName(filename),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text("Loading…", color = scheme.onSurface.copy(alpha = 0.5f))
                }
                // Style tag over the image so the category is visible
                // at a glance. Dark scrim + white text works over any
                // wallpaper, light or dark.
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        category.title,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                WallpaperCatalog.prettifyName(filename),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                category.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurface.copy(alpha = 0.65f),
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = onOpen,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Set as Wallpaper")
            }
        }
    }
}
