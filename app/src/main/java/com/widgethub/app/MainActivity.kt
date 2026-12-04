package com.widgethub.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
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
import com.widgethub.app.ui.HomeScreen
import com.widgethub.app.ui.MusicScreen
import com.widgethub.app.ui.SettingsScreen
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.widgets.WidgetUtils

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_HOME = "home"
        const val TAB_MUSIC = "music"
        const val TAB_SETTINGS = "settings"
    }

    private var selectedTab by mutableIntStateOf(0)
    private var accent by mutableStateOf(Color(WidgetHubPrefs.DEFAULT_ACCENT))
    private var textScale by mutableStateOf(WidgetHubPrefs.DEFAULT_TEXT_SCALE)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accent = Color(WidgetHubPrefs.accent(this))
        textScale = WidgetHubPrefs.textScale(this)
        when (intent?.getStringExtra(EXTRA_TAB)) {
            TAB_MUSIC -> selectedTab = 1
            TAB_SETTINGS -> selectedTab = 2
            else -> selectedTab = 0
        }
        setContent {
            WidgetHubTheme(accent = accent) {
                Scaffold(
                    bottomBar = {
                        NavigationBar {
                            val items = listOf(
                                Triple("Widgets", Icons.Filled.Home, TAB_HOME),
                                Triple("Music", Icons.Filled.MusicNote, TAB_MUSIC),
                                Triple("Settings", Icons.Filled.Settings, TAB_SETTINGS),
                            )
                            items.forEachIndexed { index, (label, icon, _) ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = { Icon(icon, contentDescription = label) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    when (selectedTab) {
                        0 -> HomeScreen(
                            modifier = modifier,
                            accent = accent,
                            textScale = textScale,
                            onAccentChange = ::applyAccent,
                            onTextScaleChange = ::applyTextScale,
                        )
                        1 -> MusicScreen(modifier = modifier)
                        else -> SettingsScreen(
                            modifier = modifier,
                            accent = accent,
                            textScale = textScale,
                            onAccentChange = ::applyAccent,
                            onTextScaleChange = ::applyTextScale,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        when (intent.getStringExtra(EXTRA_TAB)) {
            TAB_MUSIC -> selectedTab = 1
            TAB_SETTINGS -> selectedTab = 2
            TAB_HOME -> selectedTab = 0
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
}
