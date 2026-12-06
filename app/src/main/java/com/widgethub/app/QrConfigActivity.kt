package com.widgethub.app

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.widgethub.app.ui.RaisedCard
import com.widgethub.app.ui.WidgetHubPurple
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.QrBitmapHelper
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

                val livePayload = remember(value, title, payeeName, mode) {
                    buildPayload(mode, value, title, payeeName).ifBlank {
                        if (mode == MODE_UPI) "upi://pay?pa=example@upi&pn=AuraWidgets" else "https://aurawidgets.app"
                    }
                }
                val liveQr = remember(livePayload, title, payeeName) {
                    QrBitmapHelper.generateQrCardBitmap(
                        payload = livePayload,
                        title = title.ifBlank { if (mode == MODE_UPI) "Scan & Pay" else "Quick QR" },
                        subtitle = payeeName,
                        sizePx = 360,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(themeBg)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            if (mode == MODE_UPI) "GPay / UPI QR" else "Quick QR Code",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    // Live QR Preview
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = liveQr.asImageBitmap(),
                            contentDescription = "Live QR Preview",
                            modifier = Modifier
                                .size(176.dp)
                                .clip(RoundedCornerShape(18.dp)),
                        )
                    }

                    if (mode == MODE_CUSTOM) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "Website" to "https://",
                                "Wi-Fi" to "WIFI:T:WPA;S:MyWiFi;P:password;;",
                                "Text" to "Hello!",
                            ).forEach { (chipLabel, template) ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable {
                                            value = template
                                            if (title.isBlank() || title == "Quick QR") title = chipLabel
                                        }
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                ) {
                                    Text(chipLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = value,
                                onValueChange = { value = it },
                                label = {
                                    Text(if (mode == MODE_UPI) "UPI ID (e.g. name@okicici)" else "URL, Wi-Fi, or text")
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("Label under QR") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (mode == MODE_UPI) {
                                OutlinedTextField(
                                    value = payeeName,
                                    onValueChange = { payeeName = it },
                                    label = { Text("Payee name (optional)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val finalPayload = buildPayload(mode, value, title, payeeName)
                            prefs.edit {
                                putString(keyPayload(mode, appWidgetId), finalPayload)
                                putString(keyTitle(mode, appWidgetId), title.trim())
                                putString(keySub(mode, appWidgetId), payeeName.trim().ifEmpty { if (mode == MODE_UPI) value.trim() else "" })
                            }
                            if (mode == MODE_UPI) QrUpiWidget.refresh(this@QrConfigActivity)
                            else QrCustomWidget.refresh(this@QrConfigActivity)
                            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(RESULT_OK, result)
                            finish()
                        },
                        enabled = value.trim().isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text("Save QR", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    private fun buildPayload(mode: String, value: String, title: String, payeeName: String): String {
        val raw = value.trim()
        return if (mode == MODE_UPI && !raw.startsWith("upi://", ignoreCase = true) && raw.contains("@")) {
            val pn = Uri.encode(payeeName.trim().ifEmpty { title.trim().ifEmpty { "Pay" } })
            "upi://pay?pa=${Uri.encode(raw)}&pn=$pn&cu=INR"
        } else {
            raw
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
