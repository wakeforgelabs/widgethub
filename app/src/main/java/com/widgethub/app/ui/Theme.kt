package com.widgethub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * WidgetHub v1.2 theme — LIGHT only, matching the reference app UI.
 * The old dark-first theme is gone: the app is always light, on a soft
 * lavender background that is tinted by the selected bokeh theme
 * (WidgetHubPrefs.themeBackground). Home-screen widgets themselves stay
 * transparent — the theme only colours the app screens and previews.
 */
@Composable
fun WidgetHubTheme(
    accent: Color,
    themeBackground: Color = Color(0xFFF3F0FF),
    content: @Composable () -> Unit,
) {
    val scheme = lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        secondary = accent,
        tertiary = Color(0xFF7C3AED),
        background = themeBackground,
        surface = Color.White,
        surfaceVariant = Color(0xFFF1EEFB),
        onBackground = Color(0xFF1B1530),
        onSurface = Color(0xFF1B1530),
        onSurfaceVariant = Color(0xFF6B6584),
        outline = Color(0xFFE2DCF5),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

/** The purple used for the logo, hero and primary buttons. */
val WidgetHubPurple: Color get() = Color(0xFF7C3AED)

/** Deep purple end of the hero gradient. */
val WidgetHubPurpleDark: Color get() = Color(0xFF5B21B6)

/** Light pink/lavender used for the word "Widgets" inside the hero. */
val WidgetHubPinkLight: Color get() = Color(0xFFD8B4FE)

/**
 * 3D depth language (v1.2, Jeetu: "depth obvious honi chahiye, halki
 * nahi"): every raised surface gets THREE things at once —
 *  1. a real drop shadow below (shadow elevation),
 *  2. a glossy highlight across the top (white gradient, strongest at
 *     the very top edge, fading by mid-height),
 *  3. a faint dark bevel along the bottom edge.
 * Together they make cards look raised off the background instead of
 * flat. Use this for hero, category tiles, widget cards and section
 * cards — never a plain flat Card for a primary surface.
 */
@Composable
fun RaisedCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    elevation: Dp = 10.dp,
    background: Brush? = null,
    containerColor: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .shadow(elevation, shape)
            .clip(shape)
            .then(
                if (background != null) Modifier.background(background)
                else Modifier.background(containerColor),
            ),
    ) {
        Column(content = content)
        // Glossy top highlight.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.32f),
                        0.28f to Color.White.copy(alpha = 0.07f),
                        0.55f to Color.Transparent,
                    ),
                ),
        )
        // Faint dark bevel along the bottom edge.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.82f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.08f),
                    ),
                ),
        )
    }
}

/** A flat surface — the opposite of RaisedCard. Used for the "Simple"
 *  style and for secondary rows that should NOT look raised. */
@Composable
fun FlatCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    containerColor: Color = Color.White,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor),
    ) {
        Column(content = content)
    }
}
