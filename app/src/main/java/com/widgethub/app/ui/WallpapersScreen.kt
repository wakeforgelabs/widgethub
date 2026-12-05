package com.widgethub.app.ui

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Wallpapers tab (v1.2): a gallery grid that reads the JPGs from
 * app/src/main/assets/wallpapers/ at runtime (see WallpaperCatalog).
 * Each card shows the image (sampled down so the grid stays light),
 * its name, and a "Set as Wallpaper" button with two options:
 * Home screen, or Home + Lock screen.
 *
 * Empty state: the folder may be empty or missing right now (the 20
 * files are supplied separately) — then the screen says so honestly
 * ("20 pastel bokeh wallpapers aa rahe hain") instead of showing
 * placeholders.
 */
@Composable
fun WallpapersScreen(
    themeBg: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val wallpapers = remember { WallpaperCatalog.listWallpapers(context) }
    var pendingFile by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var settingBusy by remember { mutableStateOf(false) }

    fun applyWallpaper(filename: String, lockToo: Boolean) {
        settingBusy = true
        status = "Setting wallpaper…"
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.assets.open("${WallpaperCatalog.ASSET_DIR}/$filename").use { input ->
                        val bitmap = BitmapFactory.decodeStream(input) ?: return@withContext false
                        val manager = WallpaperManager.getInstance(context)
                        if (lockToo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                            manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK_SCREEN)
                        } else if (lockToo) {
                            // Below API 24 there is no lock-screen flag — the
                            // plain setBitmap applies to both screens.
                            manager.setBitmap(bitmap)
                        } else {
                            manager.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                        }
                        true
                    }
                } catch (_: Exception) {
                    false
                }
            }
            settingBusy = false
            status = if (ok) {
                "Wallpaper set — ${WallpaperCatalog.prettifyName(filename)}" +
                    if (lockToo) " (home + lock screen)." else " (home screen)."
            } else {
                "Wallpaper set nahi ho paya — try again."
            }
        }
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
                "Pastel bokeh wallpapers — made to sit behind the transparent widgets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
            )
        }

        if (status.isNotEmpty()) {
            item {
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = WidgetHubPurple,
                )
            }
        }

        if (wallpapers.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            "30 wallpapers aa rahe hain",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Peach Mint Sky, Lavender Dream, Sunset Peach, Mint Ocean, " +
                                "Rose Gold Blush aur 15 aur — jaise hi files app mein " +
                                "aa jayengi, yahin gallery mein dikhne lagenge. " +
                                "Koi code change nahi chahiye.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        } else {
            items(wallpapers.chunked(2), key = { it.first() }) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { filename ->
                        WallpaperCard(
                            filename = filename,
                            onSet = { pendingFile = filename },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    pendingFile?.let { filename ->
        AlertDialog(
            onDismissRequest = { if (!settingBusy) pendingFile = null },
            title = { Text("Set “${WallpaperCatalog.prettifyName(filename)}” as wallpaper?") },
            text = { Text("Choose where it applies:") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingFile = null
                        applyWallpaper(filename, lockToo = true)
                    },
                    enabled = !settingBusy,
                ) { Text("Home + Lock screen") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingFile = null
                        applyWallpaper(filename, lockToo = false)
                    },
                    enabled = !settingBusy,
                ) { Text("Home screen only") }
            },
        )
    }
}

@Composable
private fun WallpaperCard(
    filename: String,
    onSet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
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

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1EEFB)),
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
                    Text("Loading…", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                WallpaperCatalog.prettifyName(filename),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onSet,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Set as Wallpaper")
            }
        }
    }
}
