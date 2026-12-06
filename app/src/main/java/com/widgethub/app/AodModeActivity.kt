package com.widgethub.app

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.widgethub.app.widgets.WidgetUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * v2.0: full-screen "AOD Mode" — the second of the two placement
 * options for AOD widgets (the first is the normal home-screen widget,
 * added from the lock-screen picker on Android 16 QPR1+).
 *
 * What it is: a pure-black full-screen clock shown OVER the lock
 * screen (showWhenLocked + turnScreenOn + keep screen on), tap
 * anywhere to exit. It draws the exact same face as the home-screen
 * widget (same WidgetUtils.draw* functions, same time), refreshed
 * every second while it is visible.
 *
 * Honest limit, also shown in the app: Android does not let a
 * third-party app replace the system Always On Display, so this is
 * WidgetHub's own AOD-style screen, not the system AOD. It only runs
 * while the user opens it (or while it is kept on screen) — it cannot
 * wake the phone by itself when the screen is off.
 */
class AodModeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val widgetId = intent.getStringExtra(EXTRA_WIDGET_ID)
        val widget = widgetId?.let { WidgetCatalog.byId(it) }
        if (widget == null) {
            finish()
            return
        }
        setContent {
            AodModeScreen(widget = widget, onExit = { finish() })
        }
    }

    companion object {
        const val EXTRA_WIDGET_ID = "widget_id"
    }
}

private fun batteryState(context: Context): Pair<Int, Boolean> {
    return try {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val batteryIntent = context.registerReceiver(
            null, IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        )
        val charging = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ==
            BatteryManager.BATTERY_STATUS_CHARGING
        (if (level in 0..100) level else 50) to charging
    } catch (_: Exception) {
        50 to false
    }
}

/** Draw this AOD widget's face, mirroring the widget's own refresh
 *  calls exactly (same functions, same sizes, same 12/24-hour choice).
 *  Null for the music face, which is rendered as Compose text instead. */
private fun drawAodFace(context: Context, widget: WidgetInfo): Bitmap? {
    val is24 = WidgetHubPrefs.is24Hour(context, widget.id)
    val (percent, charging) = batteryState(context)
    return when (widget.id) {
        "aod_digital_clock" -> WidgetUtils.drawAodDigital(1024, 512, is24)
        "aod_analog_clock" -> WidgetUtils.drawAodAnalog(512)
        "aod_date_clock" -> WidgetUtils.drawAodDate(1024, 512, is24)
        "aod_battery" -> WidgetUtils.drawAodBattery(512, percent, charging)
        "aod_notes" -> WidgetUtils.drawAodNotes(
            1024, 1024, WidgetHubPrefs.notes(context),
        )
        "aod_moon_ring" -> WidgetUtils.drawAodMoonRing(512)
        "aod_blob_analog" -> WidgetUtils.drawAodBlobAnalog(512)
        "aod_bold_condensed_date" -> WidgetUtils.drawAodBoldCondensedDate(512, is24)
        "aod_playful_handdrawn" ->
            WidgetUtils.drawAodPlayfulHanddrawn(context, 1024, 512, is24)
        "aod_serif_stacked" -> WidgetUtils.drawAodSerifStacked(512, is24)
        "aod_chunky_numerals" -> WidgetUtils.drawAodChunkyNumerals(context, 512)
        "aod_sage_stacked" -> WidgetUtils.drawSageStackedClock(context, 512, is24)
        "aod_playful_date" -> WidgetUtils.drawPlayfulDate(context, 512)
        "aod_chunky_date" -> WidgetUtils.drawChunkyDate(context, 512)
        "aod_playful_analog" -> WidgetUtils.drawPlayfulAnalog(context, 512)
        "aod_chunky_digital" -> WidgetUtils.drawChunkyDigital(context, 512, is24)
        "aod_sage_analog" -> WidgetUtils.drawSageAnalog(context, 512)
        "aod_sage_date" -> WidgetUtils.drawSageDate(context, 512)
        "aod_outline_digital" -> WidgetUtils.drawOutlineDigital(context, 512, is24)
        "aod_binary_clock" -> WidgetUtils.drawAodBinaryClock(512)
        "aod_word_clock" -> WidgetUtils.drawAodWordClock(1024, 512)
        "aod_edge_clock" -> WidgetUtils.drawAodEdgeClock(1024, 512, percent, charging, is24)
        else -> null
    }
}

@Composable
private fun AodModeScreen(widget: WidgetInfo, onExit: () -> Unit) {
    val context = LocalContext.current
    var face by remember { mutableStateOf<Bitmap?>(null) }
    var musicState by remember { mutableStateOf(MediaControlService.state()) }
    // One redraw a second while visible (off the main thread). Analog
    // faces move their second hand here too — this is a foreground
    // activity, so no alarm chain is needed for it.
    LaunchedEffect(widget.id) {
        while (true) {
            // v2.0: the same per-widget colour + shadow as the home-screen
            // face, so AOD Mode matches the customized widget.
            face = withContext(Dispatchers.Default) {
                drawAodFace(context, widget)?.let {
                    WidgetUtils.styleClockBitmap(context, widget.id, it)
                }
            }
            musicState = MediaControlService.state()
            delay(1000)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable { onExit() },
        contentAlignment = Alignment.Center,
    ) {
        if (widget.id == "aod_music") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 32.dp),
            ) {
                Text(
                    musicState?.title ?: "No music playing",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    musicState?.artist ?: "Play something in Spotify or YT Music",
                    color = Color.White.copy(alpha = 0.6f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            face?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = widget.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                )
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp),
        ) {
            Text(
                "Tap anywhere to exit",
                color = Color.White.copy(alpha = 0.45f),
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "WidgetHub AOD Mode — not the system Always On Display",
                color = Color.White.copy(alpha = 0.3f),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp),
            )
        }
    }
}
