package com.widgethub.app

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.widgethub.app.ui.AodSetupScreen
import com.widgethub.app.ui.CategoryScreen
import com.widgethub.app.ui.DetailScreen
import com.widgethub.app.ui.FavoritesScreen
import com.widgethub.app.ui.HomeScreen
import com.widgethub.app.ui.MusicScreen
import com.widgethub.app.ui.MyWidgetsScreen
import com.widgethub.app.ui.PermissionCardsScreen
import com.widgethub.app.ui.ProfileScreen
import com.widgethub.app.ui.SettingsScreen
import com.widgethub.app.ui.SplashScreen
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.ui.needsOnboarding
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

        private const val TAB_INDEX_HOME = 0
        private const val TAB_INDEX_AOD = 1
        private const val TAB_INDEX_LIBRARY = 2
        private const val TAB_INDEX_SETTINGS = 3
    }

    private var selectedTab by mutableIntStateOf(0)
    private var accent by mutableStateOf(Color(WidgetHubPrefs.DEFAULT_ACCENT))
    private var textScale by mutableStateOf(WidgetHubPrefs.DEFAULT_TEXT_SCALE)
    private var themeId by mutableStateOf(WidgetHubPrefs.DEFAULT_THEME)
    private var detailWidget by mutableStateOf<WidgetInfo?>(null)
    private var settingsOpen by mutableStateOf(false)
    private var musicOpen by mutableStateOf(false)
    // v1.9: dedicated category screen (null category = All Widgets).
    // showCategoryScreen is the open flag; categoryScreen is the
    // category (null = All Widgets) — kept separate so "All" is a
    // real destination, not just "closed".
    private var showCategoryScreen by mutableStateOf(false)
    private var categoryScreen by mutableStateOf<Category?>(null)
    // v2.0: onboarding — splash first, then permission cards. The v1.9
    // BatteryGateScreen (blocking battery gate before app entry) is
    // deleted: no permission may block app entry any more. Splash shows
    // briefly, then cards appear only if any permission is still
    // undecided; otherwise the app opens straight away.
    private var showSplash by mutableStateOf(true)
    private var showOnboarding by mutableStateOf(false)
    // v2.0: permission review opened from Profile > Permissions — the
    // same cards screen in review mode.
    private var permissionsReviewOpen by mutableStateOf(false)
    // v2.1: AOD setup screen (face picker + Set + permissions). The
    // preselect is the face to highlight — the AOD widget the user came
    // from, or null for the saved face.
    private var aodSetupOpen by mutableStateOf(false)
    private var aodSetupPreselect by mutableStateOf<String?>(null)
    // v1.6: exact-alarm nudge card on the Home tab — shown while the
    // Alarms & reminders permission is missing (see updateExactAlarmNudge).
    private var showExactAlarmNudge by mutableStateOf(false)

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
        updateExactAlarmNudge()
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
                // v2.0: splash first, then permission cards — nothing
                // blocks app entry any more (the v1.9 battery gate is
                // gone). The splash shows briefly while the app finishes
                // starting; cards appear only when a permission is still
                // undecided, otherwise the app opens straight away.
                if (showSplash) {
                    SplashScreen()
                    LaunchedEffect(Unit) {
                        delay(1200)
                        showSplash = false
                        showOnboarding = needsOnboarding(this@MainActivity)
                    }
                    return@WidgetHubTheme
                }
                if (showOnboarding) {
                    PermissionCardsScreen(
                        onDone = {
                            WidgetHubPrefs.setOnboardingDone(this@MainActivity, true)
                            showOnboarding = false
                        },
                    )
                    return@WidgetHubTheme
                }
                // Back: detail -> close detail; settings/music overlay -> Home.
                BackHandler(enabled = detailWidget != null) { detailWidget = null }
                BackHandler(enabled = detailWidget == null && showCategoryScreen) {
                    showCategoryScreen = false
                }
                BackHandler(enabled = detailWidget == null && !showCategoryScreen && settingsOpen) {
                    settingsOpen = false
                }
                BackHandler(enabled = detailWidget == null && !showCategoryScreen && !settingsOpen && musicOpen) {
                    musicOpen = false
                    selectedTab = TAB_INDEX_HOME
                }
                BackHandler(enabled = detailWidget == null && !showCategoryScreen && !settingsOpen && !musicOpen && permissionsReviewOpen) {
                    permissionsReviewOpen = false
                }
                BackHandler(enabled = detailWidget == null && !showCategoryScreen && !settingsOpen && !musicOpen && !permissionsReviewOpen && aodSetupOpen) {
                    aodSetupOpen = false
                }

                Scaffold(
                    bottomBar = {
                        // No bottom bar on the full-screen detail /
                        // settings / music / category / permissions / AOD
                        // setup screens — they have their own back action.
                        if (detailWidget == null && !settingsOpen && !musicOpen && !showCategoryScreen && !permissionsReviewOpen && !aodSetupOpen) {
                            Column {
                                HorizontalDivider(color = Color(0xFF222228), thickness = 1.dp)
                                NavigationBar(
                                    containerColor = Color(0xFF0E0E11),
                                    tonalElevation = 0.dp,
                                ) {
                                    val items = listOf(
                                        Triple("Home", Icons.Filled.Home to Icons.Outlined.Home, TAB_INDEX_HOME),
                                        Triple("AOD", Icons.Filled.NightsStay to Icons.Outlined.NightsStay, TAB_INDEX_AOD),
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
                        showCategoryScreen -> "category"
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
                            showCategoryScreen -> CategoryScreen(
                                category = categoryScreen,
                                themeBg = themeBg,
                                onBack = { showCategoryScreen = false },
                                onWidgetClick = { detailWidget = it },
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
                                    selectedTab = TAB_INDEX_AOD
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
                                TAB_INDEX_HOME -> Column(modifier = modifier) {
                                    if (showExactAlarmNudge) {
                                        ExactAlarmNudgeCard(
                                            accent = effectiveAccent,
                                            onAllow = { openExactAlarmSettings() },
                                            onDismiss = { dismissExactAlarmNudge() },
                                        )
                                    }
                                    HomeScreen(
                                        modifier = Modifier.weight(1f),
                                        accent = effectiveAccent,
                                        themeBg = themeBg,
                                        onOpenSettings = { settingsOpen = true },
                                        onWidgetClick = { detailWidget = it },
                                        onCategoryClick = {
                                            categoryScreen = it
                                            showCategoryScreen = true
                                        },
                                    )
                                }
                                TAB_INDEX_AOD -> AodSetupScreen(
                                    preselectId = null,
                                    onBack = { selectedTab = TAB_INDEX_HOME },
                                    showBackButton = false,
                                    onFaceClick = { detailWidget = it },
                                    modifier = modifier,
                                )
                                TAB_INDEX_LIBRARY -> MyWidgetsScreen(
                                    themeBg = themeBg,
                                    onWidgetClick = { detailWidget = it },
                                    onOpenAodTab = { selectedTab = TAB_INDEX_AOD },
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
                                    onOpenAodSetup = { selectedTab = TAB_INDEX_AOD },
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
                showCategoryScreen = false
            }
            TAB_SETTINGS -> {
                settingsOpen = true
                musicOpen = false
                detailWidget = null
                showCategoryScreen = false
            }
            TAB_HOME -> {
                selectedTab = TAB_INDEX_HOME
                musicOpen = false
                settingsOpen = false
                detailWidget = null
                showCategoryScreen = false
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
            showCategoryScreen = false
        }
    }

    override fun onResume() {
        super.onResume()
        // The permission may have been granted while the user was in
        // Settings — re-check, so the nudge disappears on return.
        updateExactAlarmNudge()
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

    /** v1.6: show the exact-alarm nudge only on Android 12+, only while
     *  the Alarms & reminders permission is missing, and only until the
     *  user dismisses it once. Below Android 12 exact alarms are always
     *  allowed, so there is nothing to nudge about. */
    private fun updateExactAlarmNudge() {
        showExactAlarmNudge = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !(getSystemService(Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms() &&
            !WidgetHubPrefs.exactAlarmNudgeDismissed(this)
    }

    /** Open the system Alarms & reminders page for this app (same page the
     *  permission-first Add flow uses). */
    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                },
            )
        } catch (_: Exception) {
            // No system page on this device — the card just stays until dismissed.
        }
    }

    private fun dismissExactAlarmNudge() {
        WidgetHubPrefs.setExactAlarmNudgeDismissed(this, true)
        showExactAlarmNudge = false
    }

    /** v1.6: plain-words nudge — the clock needs the Alarms & reminders
     *  permission to tick every minute, otherwise it can freeze when the
     *  phone is idle. No fake claims: without the permission the 15-minute
     *  safety net still runs, but per-minute ticks cannot be guaranteed. */
    @Composable
    private fun ExactAlarmNudgeCard(
        accent: Color,
        onAllow: () -> Unit,
        onDismiss: () -> Unit,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.12f)),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Clock can freeze without one permission",
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "The clock needs the \u201cAlarms & reminders\u201d permission " +
                        "to tick every minute. Without it, Android can pause the clock " +
                        "when the phone is idle.",
                    modifier = Modifier.padding(top = 4.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Dismiss")
                    }
                    Button(onClick = onAllow) {
                        Text("Allow")
                    }
                }
            }
        }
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
