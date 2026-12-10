package com.widgethub.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.widgethub.app.ui.AodSetupScreen
import com.widgethub.app.ui.DetailScreen
import com.widgethub.app.ui.HomeScreen
import com.widgethub.app.ui.MusicScreen
import com.widgethub.app.ui.MyWidgetsScreen
import com.widgethub.app.ui.PermissionCardsScreen
import com.widgethub.app.ui.SettingsScreen
import com.widgethub.app.ui.SplashScreen
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_HOME = "home"
        const val TAB_MUSIC = "music"
        const val TAB_SETTINGS = "settings"
        // v2.1: open the AOD setup screen (from the AOD notification or
        // the AOD Mode "Change face" button).
        const val EXTRA_OPEN_AOD_SETUP = "open_aod_setup"
        // v2.1: which AOD face to highlight in the setup picker (the
        // widget the user came from).
        const val EXTRA_AOD_PRESELECT = "aod_preselect"

        // The AOD tab was removed 2026-12-07 (Jeetu: "AOD hta do") —
        // AOD now lives inside every clock widget's detail screen
        // ("Set as AOD"), and the setup screen is an overlay opened
        // from there, Settings, Library, or the AOD notification.
        private const val TAB_INDEX_HOME = 0
        private const val TAB_INDEX_LIBRARY = 1
        private const val TAB_INDEX_SETTINGS = 2
    }

    private var selectedTab by mutableIntStateOf(0)
    private var accent by mutableStateOf(Color(WidgetHubPrefs.DEFAULT_ACCENT))
    private var textScale by mutableStateOf(WidgetHubPrefs.DEFAULT_TEXT_SCALE)
    private var themeId by mutableStateOf(WidgetHubPrefs.DEFAULT_THEME)
    private var detailWidget by mutableStateOf<WidgetInfo?>(null)
    private var settingsOpen by mutableStateOf(false)
    private var musicOpen by mutableStateOf(false)
    // v2.0: onboarding — splash first, then the app opens straight
    // away. The v1.9 BatteryGateScreen (blocking battery gate before
    // app entry) is deleted, and the v2.0 permission cards are gone
    // too: no permission may be asked when the app opens any more
    // (Jeetu, 2026-12-07). Permissions are asked only at the point of
    // use — when adding a widget that needs one, or when setting AOD.
    private var showSplash by mutableStateOf(true)
    // v2.0: permission review opened from Profile > Permissions — the
    // same cards screen in review mode.
    private var permissionsReviewOpen by mutableStateOf(false)
    // v2.1: AOD setup screen (face picker + Set + permissions). The
    // preselect is the face to highlight — the AOD widget the user came
    // from, or null for the saved face.
    private var aodSetupOpen by mutableStateOf(false)
    private var aodSetupPreselect by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // v2.0: re-arming the tick / safety net runs off the main thread
        // — WorkManager enqueue does disk I/O, and it used to sit on
        // the startup path. The splash covers the brief wait.
        CoroutineScope(Dispatchers.Default).launch {
            // Re-arm the per-minute clock tick on every app open: the tick is
            // otherwise armed only when a clock widget is first added or on
            // reboot, so an app update / force-stop / broken chain left every
            // clock frozen until a widget was re-added.
            WidgetUpdateScheduler.startClockTicks(this@MainActivity)
            // v1.6: (re)enqueue the 15-minute clock safety net — unique work,
            // so this never duplicates it.
            WidgetUpdateScheduler.startClockWork(this@MainActivity)
        }
        accent = Color(WidgetHubPrefs.accent(this))
        textScale = WidgetHubPrefs.textScale(this)
        themeId = WidgetHubPrefs.themeId(this)
        when (intent?.getStringExtra(EXTRA_TAB)) {
            TAB_MUSIC -> musicOpen = true
            TAB_SETTINGS -> settingsOpen = true
            else -> selectedTab = TAB_INDEX_HOME
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_AOD_SETUP, false) == true) {
            aodSetupOpen = true
        }
        intent?.getStringExtra(EXTRA_AOD_PRESELECT)?.let { aodSetupPreselect = it }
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
                // Splash first, then straight to Home — nothing asks
                // for a permission when the app opens any more
                // (Jeetu, 2026-12-07). The old v2.0 permission-cards
                // flow is gone; permissions are asked only at the
                // point of use (adding a widget, setting AOD).
                if (showSplash) {
                    SplashScreen()
                    LaunchedEffect(Unit) {
                        delay(1200)
                        showSplash = false
                    }
                    return@WidgetHubTheme
                }
                // Back: detail -> close detail; settings/music overlay -> Home.
                BackHandler(enabled = detailWidget != null) { detailWidget = null }
                BackHandler(enabled = detailWidget == null && settingsOpen) {
                    settingsOpen = false
                }
                BackHandler(enabled = detailWidget == null && !settingsOpen && musicOpen) {
                    musicOpen = false
                    selectedTab = TAB_INDEX_HOME
                }
                BackHandler(enabled = detailWidget == null && !settingsOpen && !musicOpen && permissionsReviewOpen) {
                    permissionsReviewOpen = false
                }
                BackHandler(enabled = detailWidget == null && !settingsOpen && !musicOpen && !permissionsReviewOpen && aodSetupOpen) {
                    aodSetupOpen = false
                }

                Scaffold(
                    bottomBar = {
                        // No bottom bar on the full-screen detail /
                        // settings / music / permissions / AOD setup
                        // screens — they have their own back action.
                        // The bar itself is a floating dark pill, like
                        // the GLASSIFY reference — not a full-width bar.
                        if (detailWidget == null && !settingsOpen && !musicOpen && !permissionsReviewOpen && !aodSetupOpen) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color(0xFF232328),
                                            1.0f to Color(0xFF141416),
                                        ),
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            0.0f to Color.White.copy(alpha = 0.25f),
                                            1.0f to Color(0xFFEA580C).copy(alpha = 0.35f),
                                        ),
                                        RoundedCornerShape(28.dp),
                                    ),
                            ) {
                                NavigationBar(
                                    containerColor = Color.Transparent,
                                    tonalElevation = 0.dp,
                                ) {
                                    val items = listOf(
                                        Triple("Home", Icons.Filled.Home to Icons.Outlined.Home, TAB_INDEX_HOME),
                                        Triple("Library", Icons.Filled.GridView to Icons.Outlined.GridView, TAB_INDEX_LIBRARY),
                                        Triple("Settings", Icons.Filled.Settings to Icons.Outlined.Settings, TAB_INDEX_SETTINGS),
                                    )
                                    val itemColors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color(0xFFFB923C),
                                        selectedTextColor = Color(0xFFFB923C),
                                        indicatorColor = Color(0xFFEA580C).copy(alpha = 0.18f),
                                        unselectedIconColor = Color(0xFF8E8E98),
                                        unselectedTextColor = Color(0xFF8E8E98),
                                    )
                                    items.forEach { (label, icons, index) ->
                                        val isSelected = selectedTab == index
                                        NavigationBarItem(
                                            selected = isSelected,
                                            onClick = { selectedTab = index },
                                            colors = itemColors,
                                            icon = {
                                                Icon(
                                                    if (isSelected) icons.first else icons.second,
                                                    contentDescription = label,
                                                )
                                            },
                                            label = {
                                                Text(
                                                    label,
                                                    maxLines = 1,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                )
                                            },
                                            alwaysShowLabel = true,
                                        )
                                    }
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    val modifier = Modifier.padding(innerPadding)
                    // v2.1: fade-in only on screen switches — the v1.9
                    // Crossfade kept two full screens composed during
                    // every tab switch, which cost frames while scrolling.
                    // fadeOut(0ms) drops the old screen instantly and
                    // the new one fades in over 150ms.
                    val screenKey = when {
                        detailWidget != null -> "detail"
                        settingsOpen -> "settings"
                        musicOpen -> "music"
                        permissionsReviewOpen -> "permissions"
                        aodSetupOpen -> "aodsetup"
                        else -> "tab$selectedTab"
                    }
                    AnimatedContent(
                        targetState = screenKey,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(150)) togetherWith
                                fadeOut(animationSpec = tween(0))
                        },
                        label = "screen",
                    ) {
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
                                onOpenAodSetup = {
                                    settingsOpen = false
                                    aodSetupPreselect = null
                                    aodSetupOpen = true
                                },
                                onOpenPermissions = { permissionsReviewOpen = true },
                            )
                            musicOpen -> MusicScreen(modifier = modifier)
                            permissionsReviewOpen -> PermissionCardsScreen(
                                reviewMode = true,
                                onDone = { permissionsReviewOpen = false },
                                modifier = modifier,
                            )
                            aodSetupOpen -> AodSetupScreen(
                                preselectId = aodSetupPreselect,
                                onBack = { aodSetupOpen = false },
                                modifier = modifier,
                            )
                            else -> when (selectedTab) {
                                TAB_INDEX_HOME -> HomeScreen(
                                    modifier = modifier,
                                    accent = effectiveAccent,
                                    onWidgetClick = { detailWidget = it },
                                )
                                TAB_INDEX_LIBRARY -> MyWidgetsScreen(
                                    themeBg = themeBg,
                                    onWidgetClick = { detailWidget = it },
                                    onOpenAodSetup = {
                                        aodSetupPreselect = null
                                        aodSetupOpen = true
                                    },
                                    modifier = modifier,
                                )
                                TAB_INDEX_SETTINGS -> SettingsScreen(
                                    modifier = modifier,
                                    accent = effectiveAccent,
                                    textScale = textScale,
                                    onAccentChange = ::applyAccent,
                                    onTextScaleChange = ::applyTextScale,
                                    themeId = themeId,
                                    onThemeChange = ::applyTheme,
                                    onOpenAodSetup = {
                                        aodSetupPreselect = null
                                        aodSetupOpen = true
                                    },
                                    onOpenPermissions = { permissionsReviewOpen = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        permissionsReviewOpen = false
        aodSetupOpen = false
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
        // v2.1: the AOD notification and the AOD Mode "Change face"
        // button re-open the app here.
        if (intent.getBooleanExtra(EXTRA_OPEN_AOD_SETUP, false)) {
            aodSetupOpen = true
            intent.getStringExtra(EXTRA_AOD_PRESELECT)?.let { aodSetupPreselect = it }
            musicOpen = false
            settingsOpen = false
            detailWidget = null
        }
    }

    override fun onResume() {
        super.onResume()
        // The Clipboard widget shows the last text copied while the app is
        // in the foreground (Android 10+ blocks background clipboard reads,
        // so the widget cannot read it itself — the app captures it here).
        captureClipboard()
        // v2.0: keep the widgets fresh (battery %, steps, clock) whenever
        // the app opens — OFF the main thread. Drawing every placed
        // widget's bitmap here used to freeze the app on every open.
        WidgetUtils.refreshAllAsync(this)
        // v2.0: re-arm the per-second tick for second-hand widgets (the
        // chain stops when the screen turns off).
        SecondHandScheduler.startIfNeeded(this)
        // v2.1: the AOD service may have been killed while the app was
        // away — restart it when the user turned AOD on.
        AodService.startIfEnabled(this)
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
        WidgetUtils.refreshAllAsync(this)
    }

    private fun applyTextScale(scale: Float) {
        textScale = scale
        WidgetHubPrefs.setTextScale(this, scale)
        WidgetUtils.refreshAllAsync(this)
    }

    private fun applyTheme(id: String) {
        themeId = id
        WidgetHubPrefs.setTheme(this, id)
        WidgetUtils.refreshAllAsync(this)
    }
}
