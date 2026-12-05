package com.widgethub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * WidgetHub v1.4 theme — DARK by default (Jeetu: "Ui ko aur accha kro
 * dark theme kro"). There is no light/dark switch in the app — the
 * old light-only theme is replaced by this dark scheme. The bokeh
 * theme picker (WidgetHubPrefs.THEMES) still works: each pastel theme
 * background is converted to its dark twin by [darkTintOf], so the
 * lavender / peach / mint choice survives as a subtle hue tint on a
 * near-black background. Home-screen widgets themselves stay
 * transparent — the theme only colours the app screens and previews.
 */
@Composable
fun WidgetHubTheme(
    accent: Color,
    themeBackground: Color = Color(0xFF0F0E13),
    content: @Composable () -> Unit,
) {
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color.White,
        secondary = accent,
        tertiary = Color(0xFFA78BFA),
        background = themeBackground,
        surface = Color(0xFF232229),
        surfaceVariant = Color(0xFF2E2C38),
        onBackground = Color(0xFFF2F0F7),
        onSurface = Color(0xFFF2F0F7),
        onSurfaceVariant = Color(0xFFB9B3CC),
        outline = Color(0xFF3A3748),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

/**
 * Converts a light bokeh theme background (e.g. lavender 0xFFF3F0FF)
 * into its dark-theme twin: the same hue, pulled almost all the way
 * down to the near-black base (0xFF0F0E13), so the tint is still
 * visible but the screen stays dark. Cards (surface 0xFF232229) sit
 * lighter than this background, keeping the raised-card hierarchy.
 */
fun darkTintOf(light: Color): Color =
    lerp(Color(0xFF0F0E13), light, 0.06f)

/**
 * Lifts a colour toward white so accent / status text stays readable
 * on dark surfaces. Used for small accent-coloured text (Add pill,
 * "See All", permission labels) — solid buttons keep the raw accent
 * with white text, which already reads fine. Also rescues the
 * ink-black accent (0xFF1A1A1A), which would otherwise vanish on dark.
 */
fun brightenForDark(color: Color, amount: Float = 0.4f): Color =
    Color(
        red = color.red + (1f - color.red) * amount,
        green = color.green + (1f - color.green) * amount,
        blue = color.blue + (1f - color.blue) * amount,
        alpha = color.alpha,
    )

/** The purple used for the logo, hero and primary buttons. */
val WidgetHubPurple: Color get() = Color(0xFF7C3AED)

/** Deep purple end of the hero gradient. */
val WidgetHubPurpleDark: Color get() = Color(0xFF5B21B6)

/** Light pink/lavender used for the word "Widgets" inside the hero. */
val WidgetHubPinkLight: Color get() = Color(0xFFD8B4FE)

/**
 * 3D depth language (v1.2, Jeetu: "depth obvious honi chahiye, halki
 * nahi"; v1.4: retuned for dark surfaces): every raised surface gets
 * THREE things at once —
 *  1. a real drop shadow below (shadow elevation),
 *  2. a glossy highlight across the top (white gradient, strongest at
 *     the very top edge, fading by mid-height),
 *  3. a darker bevel along the bottom edge.
 * On dark the top gloss is kept a touch softer than on light (0.26
 * instead of 0.32) so cards do not look washed out, and the bottom
 * bevel is a little stronger (0.14 instead of 0.08) so it still reads
 * against a dark surface. Together they make cards look raised off
 * the background instead of flat. Use this for hero, category tiles,
 * widget cards and section cards — never a plain flat Card for a
 * primary surface.
 */
@Composable
fun RaisedCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    elevation: Dp = 10.dp,
    background: Brush? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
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
        // Glossy top highlight (slightly softer on dark).
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.26f),
                        0.28f to Color.White.copy(alpha = 0.06f),
                        0.55f to Color.Transparent,
                    ),
                ),
        )
        // Dark bevel along the bottom edge (slightly stronger on dark).
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.82f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.14f),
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
    containerColor: Color = MaterialTheme.colorScheme.surface,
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
