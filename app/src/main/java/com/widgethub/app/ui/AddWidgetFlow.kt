package com.widgethub.app.ui

import android.app.Activity
import android.app.AlarmManager
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.widgethub.app.MediaControlService
import com.widgethub.app.PermissionKind
import com.widgethub.app.WidgetInfo
import com.widgethub.app.WidgetPermission
import com.widgethub.app.widgets.WidgetUtils

const val MANUAL_ADD_TEXT =
    "Your launcher does not support 1-tap adding.\n\n" +
        "Add it manually:\n" +
        "1. Long-press an empty area on your home screen\n" +
        "2. Tap Widgets\n" +
        "3. Find WidgetHub and drag the widget onto your home screen"

/**
 * Permission-first Add flow (v1.2) — ONE shared implementation used by
 * both the widget detail screen's "+ Add to Home Screen" button and the
 * "Add" buttons on the Popular cards.
 *
 * Rules, straight from the catalogue (WidgetCatalog):
 *  - INFO_ONLY entries and optional=true entries NEVER block adding.
 *  - Entries whose minSdk/maxSdk exclude this device's SDK are skipped.
 *  - Missing RUNTIME permissions are asked FIRST, all at once, with ONE
 *    RequestMultiplePermissions prompt.
 *  - SPECIAL permissions (specialAction != null) open the system settings
 *    page for that access. Nothing is pinned while the user is away —
 *    when the app comes back (ON_RESUME) the flow re-checks: if
 *    everything is now granted it continues to pinning automatically;
 *    if the access is still off it shows a clear "still missing" dialog
 *    and does NOT pin.
 *  - Only when ALL blocking permissions are granted does it call
 *    WidgetUtils.requestPin(). If the launcher cannot pin, the existing
 *    manual-fallback dialog is shown.
 *  - If the user DENIES any runtime permission: no pin, and a dialog
 *    lists exactly which permission was denied (label + reason) with a
 *    button to open the app settings.
 *
 * The Activity Result API needs no request codes, so nothing here can
 * collide with the widget providers' 200–499 codes.
 */
class AddWidgetFlow internal constructor(private val context: Context) {

    /** Launcher wired up by rememberAddWidgetFlow(). Set before use. */
    internal var runtimeLauncher:
        androidx.activity.result.ActivityResultLauncher<Array<String>>? = null

    private var pendingWidget by mutableStateOf<WidgetInfo?>(null)

    /** True while we are waiting for the user to come back from a
     *  system settings page opened for a SPECIAL permission. */
    private var awaitingSpecial by mutableStateOf(false)

    private var deniedPerms by mutableStateOf<List<WidgetPermission>?>(null)
    private var deniedWidget by mutableStateOf<WidgetInfo?>(null)
    private var manualWidget by mutableStateOf<WidgetInfo?>(null)

    /** Start the flow for one widget. Safe to call from any button. */
    fun start(widget: WidgetInfo) {
        pendingWidget = widget
        deniedPerms = null
        manualWidget = null
        proceed(widget)
    }

    /** Blocking permissions for this widget on this device. */
    private fun blocking(widget: WidgetInfo): List<WidgetPermission> {
        val sdk = Build.VERSION.SDK_INT
        return widget.permissions.filter {
            it.kind != PermissionKind.INFO_ONLY &&
                !it.optional &&
                sdk in it.minSdk..it.maxSdk
        }
    }

    private fun isGranted(perm: WidgetPermission): Boolean {
        perm.permission?.let {
            return ContextCompat.checkSelfPermission(context, it) ==
                PackageManager.PERMISSION_GRANTED
        }
        perm.specialAction?.let { return isSpecialGranted(it) }
        return true
    }

    private fun isSpecialGranted(action: String): Boolean = when (action) {
        Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS ->
            MediaControlService.isListenerEnabled(context)
        Settings.ACTION_MANAGE_WRITE_SETTINGS ->
            Settings.System.canWrite(context)
        Settings.ACTION_USAGE_ACCESS_SETTINGS -> {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            ) == AppOpsManager.MODE_ALLOWED
        }
        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarm.canScheduleExactAlarms()
            } else {
                true
            }
        else -> true // Unknown special access — do not block on what we cannot check.
    }

    /** Next step once the runtime permissions are settled. */
    private fun proceed(widget: WidgetInfo) {
        val missing = blocking(widget).filter { !isGranted(it) }
        val missingRuntime = missing.filter { it.kind == PermissionKind.RUNTIME }
        if (missingRuntime.isNotEmpty()) {
            runtimeLauncher?.launch(missingRuntime.mapNotNull { it.permission }.toTypedArray())
            return
        }
        val missingSpecial = missing.filter { it.kind == PermissionKind.SPECIAL }
        if (missingSpecial.isNotEmpty()) {
            openSpecialSettings(missingSpecial.first())
            return
        }
        pin(widget)
    }

    /** Called with the result of the single RequestMultiplePermissions prompt. */
    internal fun onRuntimeResult(results: Map<String, Boolean>) {
        val widget = pendingWidget ?: return
        val denied = blocking(widget)
            .filter { it.kind == PermissionKind.RUNTIME }
            .filter { perm ->
                val granted = perm.permission?.let { results[it] } ?: true
                !granted && !isGranted(perm)
            }
        if (denied.isNotEmpty()) {
            deniedPerms = denied
            deniedWidget = widget
            pendingWidget = null
            return
        }
        proceed(widget)
    }

    /** Called on ON_RESUME while we wait for a special access. */
    internal fun onResume() {
        if (!awaitingSpecial) return
        val widget = pendingWidget ?: run { awaitingSpecial = false; return }
        awaitingSpecial = false
        val stillMissing = blocking(widget).filter { !isGranted(it) }
        if (stillMissing.isEmpty()) {
            pin(widget)
        } else {
            deniedPerms = stillMissing
            deniedWidget = widget
            pendingWidget = null
        }
    }

    private fun openSpecialSettings(perm: WidgetPermission) {
        val action = perm.specialAction ?: return
        val intent = Intent(action).apply {
            // These three pages open the app's own entry directly when the
            // intent carries the package Uri; the notification-listener page
            // is a plain list and takes no Uri.
            if (action == Settings.ACTION_MANAGE_WRITE_SETTINGS ||
                action == Settings.ACTION_USAGE_ACCESS_SETTINGS ||
                action == Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM
            ) {
                data = Uri.parse("package:${context.packageName}")
            }
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            awaitingSpecial = true
            context.startActivity(intent)
        } catch (_: Exception) {
            // No system page for this access on this device — say so clearly.
            awaitingSpecial = false
            deniedPerms = listOf(perm)
            deniedWidget = pendingWidget
            pendingWidget = null
        }
    }

    private fun pin(widget: WidgetInfo) {
        pendingWidget = null
        awaitingSpecial = false
        val pinned = try {
            WidgetUtils.requestPin(context, widget.providerClass)
        } catch (_: Exception) {
            false
        }
        if (!pinned) manualWidget = widget
    }

    /** Open the app's own settings page (used by the denied dialog). */
    private fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // Nothing more we can do — the dialog stays dismissable.
        }
    }

    /** Render the flow's dialogs. Call once, inside the host composable. */
    @Composable
    fun Dialogs() {
        deniedPerms?.let { denied ->
            val widget = deniedWidget
            AlertDialog(
                onDismissRequest = { deniedPerms = null },
                title = { Text("Permission needed") },
                text = {
                    Column {
                        Text(
                            "“${widget?.name ?: "This widget"}” was NOT added — " +
                                "it needs these permission(s) first:",
                        )
                        denied.forEach { perm ->
                            Spacer(Modifier.height(8.dp))
                            Text("• ${perm.label}${if (perm.optional) " (optional)" else ""}")
                            Text(perm.reason)
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            deniedPerms = null
                            // A denied SPECIAL permission goes back to its
                            // own system page; a denied runtime permission
                            // goes to the app settings page.
                            val special = denied.firstOrNull { it.specialAction != null }
                            if (special != null) {
                                pendingWidget = widget
                                openSpecialSettings(special)
                            } else {
                                openAppSettings()
                            }
                        },
                    ) { Text("Open settings") }
                },
                dismissButton = {
                    TextButton(onClick = { deniedPerms = null }) { Text("Cancel") }
                },
            )
        }

        manualWidget?.let { widget ->
            AlertDialog(
                onDismissRequest = { manualWidget = null },
                title = { Text("Add “${widget.name}” manually") },
                text = { Text(MANUAL_ADD_TEXT) },
                confirmButton = {
                    TextButton(onClick = { manualWidget = null }) { Text("Got it") }
                },
            )
        }
    }
}

/**
 * Create the flow for a screen. Wires the runtime-permission launcher
 * and the ON_RESUME re-check (for SPECIAL permissions) automatically.
 * The returned flow is remembered across recompositions.
 */
@Composable
fun rememberAddWidgetFlow(): AddWidgetFlow {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val flow = remember { AddWidgetFlow(context) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results -> flow.onRuntimeResult(results) }
    flow.runtimeLauncher = launcher
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) flow.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return flow
}
