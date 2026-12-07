package com.widgethub.app

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Device admin for the AOD (Jeetu, 2026-12-07). Two jobs, two
 * policies, nothing else — it enforces nothing and wipes nothing.
 *
 * 1. Timeout screen-off (force-lock): when the AOD timeout ends, the
 *    screen must turn OFF — just finishing the AOD activity leaves
 *    the lock screen on. The only way a third-party app can turn the
 *    screen off is DevicePolicyManager.lockNow().
 * 2. Face-lock brightening (disable-keyguard-features): the bright
 *    flash in the dark is face unlock lighting up the face — it
 *    starts the moment the screen turns on, before any AOD activity
 *    can cover the lock screen, so no timing trick can stop it. The
 *    only way an app can stop it is DevicePolicyManager
 *    .setKeyguardDisabledFeatures(KEYGUARD_DISABLE_FACE), which
 *    pauses face unlock while the AOD is on. The phone then unlocks
 *    with fingerprint or PIN, and face unlock comes back on the lock
 *    screen after the user taps the AOD, or when the AOD is off.
 *
 * Both need the user to activate this device admin once, from the AOD
 * setup screen. Without it, the timeout falls back to the old exit
 * (lock screen) and face unlock keeps brightening.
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
                    "WidgetHub needs this so the AOD can turn the screen off when its timeout ends, and pause face unlock while the AOD is on so the screen never brightens for it in the dark.",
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

        /** Pause (true) or resume (false) face unlock on the lock
         *  screen. Uses DevicePolicyManager.setKeyguardDisabledFeatures
         *  with KEYGUARD_DISABLE_FACE (API 28+); a device admin must
         *  declare USES_POLICY_DISABLE_KEYGUARD_FEATURES — the
         *  <disable-keyguard-features /> policy in device_admin.xml —
         *  or the call throws SecurityException. False when the admin
         *  is not active, the policy is missing (the admin needs
         *  re-activation), or the phone is below API 28. */
        fun setFaceUnlockDisabled(context: Context, disabled: Boolean): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return try {
                val dpm =
                    context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                val component = component(context)
                if (!dpm.isAdminActive(component)) return false
                dpm.setKeyguardDisabledFeatures(
                    component,
                    if (disabled) DevicePolicyManager.KEYGUARD_DISABLE_FACE
                    else DevicePolicyManager.KEYGUARD_DISABLE_FEATURES_NONE,
                )
                true
            } catch (_: Exception) {
                false
            }
        }

        /** True when face unlock is currently paused by this admin. */
        fun isFaceUnlockDisabled(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
            return try {
                val dpm =
                    context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                (dpm.getKeyguardDisabledFeatures(component(context)) and
                    DevicePolicyManager.KEYGUARD_DISABLE_FACE) != 0
            } catch (_: Exception) {
                false
            }
        }
    }
}
