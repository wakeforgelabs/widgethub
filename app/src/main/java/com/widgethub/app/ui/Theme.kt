package com.widgethub.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Dark-first theme. The primary colour is the user's chosen accent. */
@Composable
fun WidgetHubTheme(
    accent: Color,
    content: @Composable () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = accent,
            background = Color(0xFF121212),
            surface = Color(0xFF1E1E1E),
            onBackground = Color.White,
            onSurface = Color.White,
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            secondary = accent,
            background = Color(0xFFF6F6F6),
            surface = Color.White,
            onBackground = Color(0xFF121212),
            onSurface = Color(0xFF121212),
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
