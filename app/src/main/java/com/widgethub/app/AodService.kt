package com.widgethub.app

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * v2.1: Always On Display service — how other AOD apps set it, verified
 * by research (Always On AMOLED by Kieron Quinn and the same family of
 * apps, see the v2.1 report for sources):
 *
 *  1. The user picks a clock face and turns AOD on (AodSetupScreen).
 *  2. The user grants "Display over other apps" (SYSTEM_ALERT_WINDOW).
 *     That permission is the key: Android 10+ blocks starting an
 *     activity from the background, and SYSTEM_ALERT_WINDOW is one of
 *     the documented exemptions — it is what lets the service open the
 *     AOD screen when the phone wakes, even with the app in the
 *     background. Without it the service can do nothing on wake.
 *  3. This foreground service watches the screen. Like the phone's
 *     own AOD and other AOD apps, the clock appears as soon as the
 *     screen turns off — the user sees the time without touching
 *     anything. The service opens AodModeActivity over the lock
 *     screen with the chosen face, dimmed, and the activity keeps
 *     the screen on while it is visible. It closes when the user
 *     unlocks (USER_PRESENT) or taps (tap shows the lock screen), or
 *     turns the screen off after the timeout. Waking the phone after
 *     a timeout-off shows the AOD again (SCREEN_ON path).
 *  4. Battery optimisation exemption keeps the service alive (the
 *     onboarding "Background running" card); BOOT_COMPLETED restarts
 *     it after a reboot (ClockTickReceiver).
 *
 * Honest limits, also shown in the setup screen: this is NOT the system
 * Always On Display — Android gives no third-party app the hardware
 * always-on mode. The screen stays on, dimmed, with a black clock, so
 * it uses more battery than the system AOD (and more on LCD screens,
 * where the backlight stays on). The timeout turns it off again so the
 * phone can sleep. If Android or the phone maker kills the service,
 * the AOD stops appearing until the app is opened again.
 *
 * Always-on (2026-12-07): the AOD used to open only when the user
 * woke the phone, so the clock was invisible while the screen was
 * off — the user had to wake the phone (and his phone needs a
 * double tap to wake) just to see the time, and the AOD simply
 * followed the power button on and off. That is not how the phone's
 * AOD or other AOD apps work: the clock shows when the screen turns
 * off. So the service opens the AOD on SCREEN_OFF too. The old loop
 * (timeout turns the screen off, screen-off opens the AOD again)
 * is stopped by a suppression flag: when the timeout turns the
 * screen off it marks the next screen-off as its own, and the
 * service ignores that one — the AOD stays off until the user wakes
 * the phone. Face unlock does not brighten the screen for it: the
 * AOD covers the lock screen before the screen lights up, so face
 * unlock never starts while the AOD is showing.
 */
class AodService : Service() {

    private var screenReceiver: BroadcastReceiver? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> onScreenOff()
                    Intent.ACTION_SCREEN_ON -> onScreenOn()
                }
            }
        }
        screenReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(receiver, filter)
            }
        } catch (_: Exception) {
            // The service cannot watch the screen — it just stays idle.
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Turned off while running (setup toggle, or a stale restart):
        // stop instead of idling with a notification.
        if (!WidgetHubPrefs.isAodEnabled(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            screenReceiver?.let { unregisterReceiver(it) }
        } catch (_: Exception) {
            // Already unregistered.
        }
        screenReceiver = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /** The screen just turned off (power button, or screen timeout) —
     *  show the AOD clock right away, like the phone's own AOD and
     *  other AOD apps: the user sees the time without touching
     *  anything. No delay — the clock should be there the moment the
     *  screen goes dark. Two cases do NOT open it: the screen-off the
     *  AOD's own timeout caused (the suppression flag — otherwise the
     *  timeout would loop straight back to the AOD), and a screen-off
     *  while the AOD is already showing (power button pressed on the
     *  AOD itself — the activity is still there, paused, and comes
     *  back when the screen turns on again). */
    private fun onScreenOff() {
        if (!WidgetHubPrefs.isAodEnabled(this)) return
        if (!isOverlayGranted(this)) return
        if (System.currentTimeMillis() < suppressScreenOffUntil) {
            suppressScreenOffUntil = 0L
            return
        }
        if (AodModeActivity.isShowing) return
        launchAod("screen-off")
    }

    /** The screen just turned on (power button, or tap-to-wake) — show
     *  the AOD instead of the bare lock screen, the flow Jeetu asked
     *  for: one touch wakes to the AOD, tapping the AOD shows the lock
     *  screen. The 200 ms wait matters: if the user is unlocking right
     *  now (fingerprint), the keyguard is already gone by then and the
     *  AOD does not flash over the unlock. The other guards stop the
     *  AOD from relaunching itself when it turns the screen on — and
     *  there is deliberately no time-based block, so a wake is never
     *  ignored and one touch always shows the AOD. */
    private fun onScreenOn() {
        if (!WidgetHubPrefs.isAodEnabled(this)) return
        if (!isOverlayGranted(this)) return
        mainHandler.postDelayed({
            if (!WidgetHubPrefs.isAodEnabled(this)) return@postDelayed
            if (!isOverlayGranted(this)) return@postDelayed
            if (AodModeActivity.isShowing) return@postDelayed
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isKeyguardLocked != true) return@postDelayed
            launchAod("screen-on")
        }, SCREEN_ON_DELAY_MS)
    }

    /** Open the AOD screen with the face the user SET. On the
     *  screen-off trigger the screen is off when this runs and the
     *  activity turns it back on, dimmed; on the screen-on trigger
     *  the screen is already on. */
    private fun launchAod(from: String) {
        val intent = Intent(this, AodModeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AodModeActivity.EXTRA_WIDGET_ID, WidgetHubPrefs.aodFaceId(this@AodService))
            putExtra(AodModeActivity.EXTRA_AUTO_LAUNCHED, true)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "could not launch AOD Mode on $from", e)
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Always On Display",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Keeps the AOD clock showing when the screen turns off"
                },
            )
        }
    }

    private fun buildNotification(): Notification {
        val setupIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_AOD_SETUP, true)
        }
        val pending = PendingIntent.getActivity(
            this, 104, setupIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("WidgetHub AOD is on")
            .setContentText("Your AOD clock shows when the screen turns off")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "aod_service"
        const val NOTIFICATION_ID = 103
        private const val TAG = "AodService"
        /** Screen-on waits this long so a fingerprint unlock in
         *  progress finishes first and the AOD does not flash over the
         *  unlock. Short on purpose — the AOD should cover the lock
         *  screen as fast as possible, like the phone's own AOD. */
        private const val SCREEN_ON_DELAY_MS = 200L
        /** After the AOD timeout turns the screen off, the next
         *  screen-off inside this window is the timeout's own — the
         *  service must not open the AOD again for it, or the timeout
         *  loops straight back to the AOD. Set by the activity just
         *  before it turns the screen off. */
        @Volatile
        private var suppressScreenOffUntil: Long = 0L
        private const val SUPPRESS_WINDOW_MS = 10_000L

        /** Called by the AOD activity just before its timeout turns
         *  the screen off, so the service ignores that screen-off. */
        fun suppressNextScreenOffLaunch() {
            suppressScreenOffUntil = System.currentTimeMillis() + SUPPRESS_WINDOW_MS
        }

        /** "Display over other apps" — the permission the AOD needs. */
        fun isOverlayGranted(context: Context): Boolean =
            Settings.canDrawOverlays(context)

        /** Start the service when the user turned AOD on; no-op otherwise. */
        fun startIfEnabled(context: Context) {
            if (!WidgetHubPrefs.isAodEnabled(context)) return
            start(context)
        }

        /** Start the service. A refused start (background-start rules,
         *  missing service) never throws — the AOD just stays off. */
        fun start(context: Context) {
            try {
                val intent = Intent(context, AodService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Throwable) {
                Log.w(TAG, "could not start AOD service")
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, AodService::class.java))
            } catch (_: Exception) {
                // Already stopped.
            }
        }
    }
}
