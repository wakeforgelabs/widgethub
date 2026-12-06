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
import android.os.PowerManager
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
 *     AOD screen when the screen turns off, even with the app in the
 *     background. Without it the service can do nothing on screen-off.
 *  3. This foreground service watches SCREEN_OFF. When the screen turns
 *     off it wakes the screen dimly (a dim wake lock — the AOD is a
 *     black clock, full brightness is never needed) and opens
 *     AodModeActivity over the lock screen with the chosen face. The
 *     activity keeps the screen on while it is visible and closes when
 *     the user unlocks (USER_PRESENT) or taps, or after the timeout.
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
 * Loop fix (2026-12-07): the timeout now turns the screen off for
 * real with DevicePolicyManager.lockNow() (device admin, granted in
 * the setup screen). The screen-off that follows does not relaunch
 * the AOD, and waking the phone (power button, or tap-to-wake if the
 * phone has it) shows the AOD again — tapping the AOD shows the lock
 * screen. Before this fix the timeout only finished the activity, so
 * the lock screen stayed on, timed out, and the AOD came back: AOD,
 * lock screen, AOD, lock screen, forever.
 */
class AodService : Service() {

    private var screenReceiver: BroadcastReceiver? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastLaunchAt: Long = 0L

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

    /** The screen just turned off — show the chosen AOD face over the
     *  lock screen. Guards: AOD must still be on, the overlay
     *  permission must still be granted (the user can revoke it in
     *  Settings; without it the launch is blocked by Android anyway),
     *  and this screen-off must not be the one the AOD timeout itself
     *  caused with lockNow() — relaunching there is the AOD loop. */
    private fun onScreenOff() {
        if (!WidgetHubPrefs.isAodEnabled(this)) return
        if (!isOverlayGranted(this)) return
        if (System.currentTimeMillis() - WidgetHubPrefs.aodTimeoutLockAt(this) < TIMEOUT_LOCK_GUARD_MS) return
        try {
            val power = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wakeLock = power.newWakeLock(
                PowerManager.SCREEN_DIM_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "WidgetHub:AodWake",
            )
            // Ten seconds is enough to wake the screen; the AOD activity
            // keeps it on (FLAG_KEEP_SCREEN_ON) while it is visible.
            wakeLock.acquire(10_000L)
        } catch (_: Exception) {
            // No wake lock — the activity still tries its own turnScreenOn.
        }
        launchAod("screen-off")
    }

    /** The screen just turned on (power button, or tap-to-wake) — show
     *  the AOD instead of the bare lock screen, the flow Jeetu asked
     *  for: touch wakes to the AOD, tapping the AOD shows the lock
     *  screen. The 600 ms wait matters: if the user is unlocking right
     *  now (fingerprint), the keyguard is already gone by then and the
     *  AOD does not flash over the unlock. The other guards stop the
     *  AOD from relaunching itself when it turns the screen on. */
    private fun onScreenOn() {
        if (!WidgetHubPrefs.isAodEnabled(this)) return
        if (!isOverlayGranted(this)) return
        mainHandler.postDelayed({
            if (!WidgetHubPrefs.isAodEnabled(this)) return@postDelayed
            if (!isOverlayGranted(this)) return@postDelayed
            if (AodModeActivity.isShowing) return@postDelayed
            if (System.currentTimeMillis() - lastLaunchAt < RELAUNCH_GUARD_MS) return@postDelayed
            val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (km?.isKeyguardLocked != true) return@postDelayed
            launchAod("screen-on")
        }, SCREEN_ON_DELAY_MS)
    }

    /** Open the AOD screen with the face the user SET. The caller owns
     *  the wake lock when one is needed (screen-off); on screen-on the
     *  screen is already on. */
    private fun launchAod(from: String) {
        lastLaunchAt = System.currentTimeMillis()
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
            .setContentText("Your lock screen clock shows when the screen turns off")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "aod_service"
        const val NOTIFICATION_ID = 103
        private const val TAG = "AodService"
        /** After a timeout lock, screen-off inside this window is the
         *  lock itself — do not relaunch the AOD there (the loop). */
        private const val TIMEOUT_LOCK_GUARD_MS = 10_000L
        /** After any AOD launch, screen-on inside this window is the
         *  launch itself — do not launch again. */
        private const val RELAUNCH_GUARD_MS = 5_000L
        /** Screen-on waits this long so a fingerprint unlock in
         *  progress finishes first and the AOD does not flash. */
        private const val SCREEN_ON_DELAY_MS = 600L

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
