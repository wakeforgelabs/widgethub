package com.widgethub.app.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.widgethub.app.Category
import com.widgethub.app.WidgetCatalog
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetInfo
import com.widgethub.app.widgets.WidgetUtils

private const val MANUAL_ADD_TEXT =
    "Your launcher does not support 1-tap adding.\n\n" +
        "Add it manually:\n" +
        "1. Long-press an empty area on your home screen\n" +
        "2. Tap Widgets\n" +
        "3. Find WidgetHub and drag the widget onto your home screen"

/**
 * Home tab: widget catalogue in category sections, with a real preview per
 * widget. The preview sits on a light checkerboard — the standard way to
 * show transparency — so what you see in the app is what the widget looks
 * like on your home screen (no fake background baked into the preview).
 */
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    accent: Color,
    textScale: Float,
    onAccentChange: (Color) -> Unit,
    onTextScaleChange: (Float) -> Unit,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var manualDialogWidget by remember { mutableStateOf<WidgetInfo?>(null) }

    val totalCount = WidgetCatalog.all.size
    val sections: List<Pair<Category, List<WidgetInfo>>> = remember(selectedCategory) {
        if (selectedCategory == null) {
            Category.entries.map { it to WidgetCatalog.byCategory(it) }
                .filter { it.second.isNotEmpty() }
        } else {
            listOf(selectedCategory!! to WidgetCatalog.byCategory(selectedCategory!!))
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "WidgetHub",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                text = "Transparent widgets — no background, no black block. " +
                    "Your wallpaper shows through.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "$totalCount widgets · ${Category.entries.size} categories",
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Appearance card: accent + text size (applies to all widgets).
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Widget style",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Applies to every widget.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Accent colour", style = MaterialTheme.typography.bodySmall)
                    Row(
                        modifier = Modifier.padding(top = 8.dp),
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
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("Text size", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = textScale,
                        onValueChange = onTextScaleChange,
                        valueRange = 0.85f..1.3f,
                        steps = 8,
                    )
                }
            }
        }

        // Category filter chips.
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All ($totalCount)") },
                    )
                }
                items(Category.entries.toList()) { category ->
                    val count = WidgetCatalog.byCategory(category).size
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text("${category.label} ($count)") },
                    )
                }
            }
        }

        // One section per category, with a header and its widgets.
        sections.forEach { (category, widgets) ->
            item(key = "header_${category.name}") {
                CategoryHeader(category = category, count = widgets.size)
            }
            items(widgets, key = { it.id }) { widget ->
                WidgetCard(
                    widget = widget,
                    accent = accent,
                    onAdd = {
                        val pinned = WidgetUtils.requestPin(context, widget.providerClass)
                        if (!pinned) manualDialogWidget = widget
                    },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    manualDialogWidget?.let { widget ->
        AlertDialog(
            onDismissRequest = { manualDialogWidget = null },
            title = { Text("Add “${widget.name}” manually") },
            text = { Text(MANUAL_ADD_TEXT) },
            confirmButton = {
                TextButton(onClick = { manualDialogWidget = null }) { Text("Got it") }
            },
        )
    }
}

@Composable
private fun CategoryHeader(category: Category, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    ) {
        Text(
            text = category.label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "$count widget" + if (count == 1) "" else "s",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
        )
    }
}

/**
 * Mid-grey checkerboard — the honest way to preview a transparent widget.
 * If the preview had a solid or pastel background baked in, the picker
 * would show one thing and the home screen another. Mid-grey (not white)
 * so that BOTH black-ink widgets and white-text widgets (Digital + Date,
 * Nothing section) stay readable in the preview.
 */
@Composable
private fun Checkerboard(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRect(color = Color(0xFF9A9A9A))
        val cell = 14.dp.toPx()
        val cols = (size.width / cell).toInt() + 1
        val rows = (size.height / cell).toInt() + 1
        for (row in 0 until rows) {
            for (col in 0 until cols) {
                if ((row + col) % 2 == 0) {
                    drawRect(
                        color = Color(0xFFB5B5B5),
                        topLeft = androidx.compose.ui.geometry.Offset(col * cell, row * cell),
                        size = Size(cell, cell),
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetCard(widget: WidgetInfo, accent: Color, onAdd: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White),
            ) {
                Checkerboard(modifier = Modifier.matchParentSize())
                Image(
                    painter = painterResource(widget.previewRes),
                    contentDescription = "${widget.name} preview",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    widget.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    widget.sizeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                widget.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            )
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onAdd,
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add to Home Screen")
            }
        }
    }
}
