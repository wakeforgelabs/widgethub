package com.widgethub.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.widgethub.app.ui.WidgetHubPurple
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.QrCustomWidget
import com.widgethub.app.widgets.QrUpiWidget

class QrConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val mode = intent?.getStringExtra(EXTRA_MODE) ?: MODE_UPI

        setResult(RESULT_CANCELED)
        val prefs = WidgetHubPrefs.prefs(this)
        val accent = Color(WidgetHubPrefs.accent(this))
        val themeBg = darkTintOf(Color(WidgetHubPrefs.themeBackground(WidgetHubPrefs.themeId(this))))

        setContent {
            WidgetHubTheme(accent = accent, themeBackground = themeBg) {
                var title by remember {
                    mutableStateOf(
                        prefs.getString(keyTitle(mode, appWidgetId), "")
                            ?: if (mode == MODE_UPI) "Scan & Pay" else "Quick QR",
                    )
                }
                var value by remember {
                    mutableStateOf(
                        prefs.getString(keyPayload(mode, appWidgetId), "")
                            ?: if (mode == MODE_UPI) "" else "https://",
                    )
                }
                var payeeName by remember {
                    mutableStateOf(prefs.getString(keySub(mode, appWidgetId), "") ?: "")
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(themeBg)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        if (mode == MODE_UPI) "UPI / GPay QR Setup" else "Quick QR Setup",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = {
                            Text(if (mode == MODE_UPI) "UPI ID (e.g. name@okicici) or upi:// link" else "URL, Wi-Fi, or text")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Label under QR") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (mode == MODE_UPI) {
                        OutlinedTextField(
                            value = payeeName,
                            onValueChange = { payeeName = it },
                            label = { Text("Payee name (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { finish() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                val raw = value.trim()
                                val finalPayload = if (mode == MODE_UPI && !raw.startsWith("upi://", ignoreCase = true) && raw.contains("@")) {
                                    val pn = Uri.encode(payeeName.trim().ifEmpty { title.trim().ifEmpty { "Pay" } })
                                    "upi://pay?pa=${Uri.encode(raw)}&pn=$pn&cu=INR"
                                } else {
                                    raw
                                }
                                prefs.edit {
                                    putString(keyPayload(mode, appWidgetId), finalPayload)
                                    putString(keyTitle(mode, appWidgetId), title.trim())
                                    putString(keySub(mode, appWidgetId), payeeName.trim().ifEmpty { if (mode == MODE_UPI) raw else "" })
                                }
                                if (mode == MODE_UPI) QrUpiWidget.refresh(this@QrConfigActivity)
                                else QrCustomWidget.refresh(this@QrConfigActivity)
                                val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                setResult(RESULT_OK, result)
                                finish()
                            },
                            enabled = value.trim().isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Save QR", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_MODE = "qr_mode"
        const val MODE_UPI = "upi"
        const val MODE_CUSTOM = "custom"

        fun keyPayload(mode: String, id: Int) = "qr_payload_${mode}_$id"
        fun keyTitle(mode: String, id: Int) = "qr_title_${mode}_$id"
        fun keySub(mode: String, id: Int) = "qr_sub_${mode}_$id"
    }
}
