package com.widgethub.app

import android.content.Context
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import com.widgethub.app.ui.DetailScreen
import com.widgethub.app.ui.FavoritesScreen
import com.widgethub.app.ui.HomeScreen
import com.widgethub.app.ui.MusicScreen
import com.widgethub.app.ui.MyWidgetsScreen
import com.widgethub.app.ui.ProfileScreen
import com.widgethub.app.ui.SettingsScreen
import com.widgethub.app.ui.WallpapersScreen
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.WidgetUtils

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_HOME = "home"
        const val TAB_MUSIC = "music"
        const val TAB_SETTINGS = "settings"

        private const val TAB_INDEX_HOME = 0
        private const val TAB_INDEX_MY_WIDGETS = 1
        private const val TAB_INDEX_FAVORITES = 2
        private const val TAB_INDEX_PROFILE = 3
        private const val TAB_INDEX_WALLPAPERS = 4
    }

    private var selectedTab by mutableIntStateOf(0)
    private var accent by mutableStateOf(Color(WidgetHubPrefs.DEFAULT_ACCENT))
    private var textScale by mutableStateOf(WidgetHubPrefs.DEFAULT_TEXT_SCALE)
    private var themeId by mutableStateOf(WidgetHubPrefs.DEFAULT_THEME)
    private var detailWidget by mutableStateOf<WidgetInfo?>(null)
    private var settingsOpen by mutableStateOf(false)
    private var musicOpen by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Re-arm the per-minute clock tick on every app open: the tick is
        // otherwise armed only when a clock widget is first added or on
        // reboot, so an app update / force-stop / broken chain left every
        // clock frozen until a widget was re-added.
        WidgetUpdateScheduler.startClockTicks(this)
        accent = Color(WidgetHubPrefs.accent(this))
        textScale = WidgetHubPrefs.textScale(this)
        themeId = WidgetHubPrefs.themeId(this)
        when (intent?.getStringExtra(EXTRA_TAB)) {
            TAB_MUSIC -> musicOpen = true
            TAB_SETTINGS -> settingsOpen = true
            else -> selectedTab = TAB_INDEX_HOME
        }
        setContent {
            // v1.4: the app is dark by default — the pastel bokeh theme
            // background is converted to its dark twin (same hue, near-black)
            // so the lavender / peach / mint picker still works as a tint.
            val themeBg = darkTintOf(Color(WidgetHubPrefs.themeBackground(themeId)))
            // Material 3 Expressive dynamic colour (research 2026-12-05):
            // when the user picks the "System" accent (stored 0), the app
            // follows the wallpaper/system palette on Android 12+ instead
            // of a fixed accent. Older phones fall back to the default.
            // v1.4: dark dynamic scheme, to match the dark theme.
            val effectiveAccent = if (accent == Color.Transparent) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    dynamicDarkColorScheme(this).primary
                } else {
                    Color(WidgetHubPrefs.DEFAULT_ACCENT)
                }
            } else {
                accent
            }
            WidgetHubTheme(accent = effectiveAccent, themeBackground = themeBg) {
                // Back: detail -> close detail; settings/music overlay -> Home.
                BackHandler(enabled = detailWidget != null) { detailWidget = null }
                BackHandler(enabled = detailWidget == null && settingsOpen) {
                    settingsOpen = false
                }
                BackHandler(enabled = detailWidget == null && !settingsOpen && musicOpen) {
                    musicOpen = false
                    selectedTab = TAB_INDEX_HOME
                }

                Scaffold(
                    bottomBar = {
                        // No bottom bar on the full-screen detail / settings /
                        // music screens — they have their own back action.
                        if (detailWidget == null && !settingsOpen && !musicOpen) {
                            NavigationBar {
                                val items = listOf(
                                    Triple("Home", Icons.Filled.Home, TAB_INDEX_HOME),
                                    Triple("My Widgets", Icons.Filled.GridView, TAB_INDEX_MY_WIDGETS),
                                    Triple("Favorites", Icons.Filled.Favorite, TAB_INDEX_FAVORITES),
                                    Triple("Profile", Icons.Filled.Person, TAB_INDEX_PROFILE),
                                    Triple("Wallpapers", Icons.Filled.Wallpaper, TAB_INDEX_WALLPAPERS),
                                )
                                items.forEach { (label, icon, index) ->
                                    NavigationBarItem(
                                        selected = selectedTab == index,
                                        onClick = { selectedTab = index },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    when {
                        detailWidget != null -> DetailScreen(
                            widget = detailWidget!!,
                            accent = effectiveAccent,
                            themeBg = themeBg,
                            onBack = { detailWidget = null },
                            modifier = modifier,
                        )
                        settingsOpen -> SettingsScreen(
                            modifier = modifier,
                            accent = effectiveAccent,
                            textScale = textScale,
                            onAccentChange = ::applyAccent,
                            onTextScaleChange = ::applyTextScale,
                            themeId = themeId,
                            onThemeChange = ::applyTheme,
                        )
                        musicOpen -> MusicScreen(modifier = modifier)
                        else -> when (selectedTab) {
                            TAB_INDEX_HOME -> HomeScreen(
                                modifier = modifier,
                                accent = effectiveAccent,
                                themeBg = themeBg,
                                onOpenSettings = { settingsOpen = true },
                                onWidgetClick = { detailWidget = it },
                            )
                            TAB_INDEX_MY_WIDGETS -> MyWidgetsScreen(
                                themeBg = themeBg,
                                onWidgetClick = { detailWidget = it },
                                modifier = modifier,
                            )
                            TAB_INDEX_FAVORITES -> FavoritesScreen(
                                themeBg = themeBg,
                                onWidgetClick = { detailWidget = it },
                                modifier = modifier,
                            )
                            TAB_INDEX_PROFILE -> ProfileScreen(
                                themeBg = themeBg,
                                onOpenSettings = { settingsOpen = true },
                                modifier = modifier,
                            )
                            else -> WallpapersScreen(
                                themeBg = themeBg,
                                modifier = modifier,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        when (intent.getStringExtra(EXTRA_TAB)) {
            TAB_MUSIC -> {
                musicOpen = true
                settingsOpen = false
                detailWidget = null
            }
            TAB_SETTINGS -> {
                settingsOpen = true
                musicOpen = false
                detailWidget = null
            }
            TAB_HOME -> {
                selectedTab = TAB_INDEX_HOME
                musicOpen = false
                settingsOpen = false
                detailWidget = null
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The Clipboard widget shows the last text copied while the app is
        // in the foreground (Android 10+ blocks background clipboard reads,
        // so the widget cannot read it itself — the app captures it here).
        captureClipboard()
        // Keep the widgets fresh (battery %, steps, clock) whenever the app opens.
        WidgetUtils.refreshAll(this)
    }

    private fun captureClipboard() {
        try {
            val clipboard =
                getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            val clip = clipboard.primaryClip ?: return
            if (clip.itemCount == 0) return
            val text = clip.getItemAt(0).coerceToText(this)?.toString()?.trim().orEmpty()
            if (text.isNotEmpty()) {
                WidgetHubPrefs.prefs(this).edit {
                    putString(WidgetHubPrefs.KEY_LAST_CLIP, text.take(200))
                }
            }
        } catch (_: Exception) {
            // Clipboard may be unavailable — the widget keeps its last text.
        }
    }

    private fun applyAccent(color: Color) {
        accent = color
        WidgetHubPrefs.setAccent(this, color.toArgb())
        WidgetUtils.refreshAll(this)
    }

    private fun applyTextScale(scale: Float) {
        textScale = scale
        WidgetHubPrefs.setTextScale(this, scale)
        WidgetUtils.refreshAll(this)
    }

    private fun applyTheme(id: String) {
        themeId = id
        WidgetHubPrefs.setTheme(this, id)
        WidgetUtils.refreshAll(this)
    }
}
