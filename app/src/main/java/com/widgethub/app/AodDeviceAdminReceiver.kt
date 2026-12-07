package com.widgethub.app

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Device admin for the AOD timeout (Jeetu, 2026-12-07): the AOD loop
 * fix. When the AOD timeout ends, the screen must turn OFF — just
 * finishing the AOD activity leaves the lock screen on, the screen
 * times out, SCREEN_OFF fires, and the AOD comes back: AOD, lock
 * screen, AOD, lock screen, forever. The only way a third-party app
 * can turn the screen off is DevicePolicyManager.lockNow(), and that
 * needs the user to activate this device admin once, from the AOD
 * setup screen. It enforces nothing and wipes nothing — the only
 * policy declared is force-lock, and the only call made is lockNow().
 * Without it, the timeout cannot turn the screen off at all — and the
 * AOD stays on and says so, instead of exiting to the lock screen.
 */
class AodDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        fun component(context: Context): ComponentName =
            ComponentName(context, AodDeviceAdminReceiver::class.java)

        /** True when the user has activated this device admin. */
        fun isActive(context: Context): Boolean {
            return try {
                val dpm =
                    context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                dpm.isAdminActive(component(context))
            } catch (_: Exception) {
                false
            }
        }

        /** The system screen that activates this device admin. */
        fun activationIntent(context: Context): Intent =
            Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(context))
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "WidgetHub needs this so the AOD can turn the screen off when its timeout ends, instead of leaving the lock screen on and showing the AOD again in a loop.",
                )
            }

        /** Turn the screen off now. False when not activated or refused. */
        fun lockNow(context: Context): Boolean {
            return try {
                val dpm =
                    context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                if (!dpm.isAdminActive(component(context))) return false
                dpm.lockNow()
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
