package com.widgethub.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * v1.9: battery gate shown on app open, BEFORE the main app — Android
 * (Doze) can pause the app to save battery, and a paused app cannot
 * tick its clocks, so the clock freezes. The gate asks for the
 * battery-optimizations exemption first, then the app opens.
 *
 * The user decides once: Allow opens the system page, Skip shows the
 * honest English warning first, and "Skip anyway" records the choice
 * so the gate never nags on every launch. Allowing later is possible
 * from the Profile tab (Background running row).
 *
 * All copy is plain English with no apostrophes (strings stay
 * apostrophe-safe by construction — no string resources are used).
 */
@Composable
fun BatteryGateScreen(
    onAllow: () -> Unit,
    onSkipConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSkipWarning by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(WidgetHubPurple.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Filled.BatteryChargingFull,
                contentDescription = null,
                tint = brightenForDark(WidgetHubPurple),
                modifier = Modifier.size(48.dp),
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Keep your widgets running",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "WidgetHub needs to run in the background so your clocks " +
                "keep ticking. Android may pause apps to save battery. " +
                "If it pauses WidgetHub, your clocks can freeze and " +
                "widgets may stop updating.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Allowing this is safe. It does not harm your phone.",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = brightenForDark(WidgetHubPurple),
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onAllow,
            colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
        ) {
            Text("Allow background running", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { showSkipWarning = true }) {
            Text("Skip", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
        }
    }

    if (showSkipWarning) {
        AlertDialog(
            onDismissRequest = { showSkipWarning = false },
            title = { Text("Skip background permission?") },
            text = {
                Text(
                    "If you skip, the clock may freeze and widgets may not " +
                        "work perfectly. Allowing this does not harm your " +
                        "phone in any way. It does not damage the battery " +
                        "or the phone, and it does not use noticeable extra " +
                        "battery.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSkipWarning = false
                        onSkipConfirmed()
                    },
                ) { Text("Skip anyway") }
            },
            dismissButton = {
                TextButton(onClick = { showSkipWarning = false }) { Text("Go back") }
            },
        )
    }
}
