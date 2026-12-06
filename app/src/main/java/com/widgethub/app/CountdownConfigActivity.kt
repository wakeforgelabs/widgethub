package com.widgethub.app

import android.app.Activity
import android.app.DatePickerDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.widgethub.app.ui.RaisedCard
import com.widgethub.app.ui.WidgetHubPurple
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.brightenForDark
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.CountdownWidget
import com.widgethub.app.widgets.NothingCountdownWidget
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class CountdownConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val prefs = WidgetHubPrefs.prefs(this)
        val savedTarget = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            prefs.getLong(WidgetHubPrefs.countdownTargetKey(appWidgetId), 0L)
        } else 0L
        val defaultTarget = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 30)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val initialTarget = if (savedTarget > 0L) savedTarget else defaultTarget
        val initialLabel = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            prefs.getString(WidgetHubPrefs.countdownLabelKey(appWidgetId), "") ?: ""
        } else ""

        val accent = Color(WidgetHubPrefs.accent(this))
        val themeBg = darkTintOf(Color(WidgetHubPrefs.themeBackground(WidgetHubPrefs.themeId(this))))

        setContent {
            WidgetHubTheme(accent = accent, themeBackground = themeBg) {
                var targetMs by remember { mutableLongStateOf(initialTarget) }
                var label by remember { mutableStateOf(initialLabel) }
                val dateFmt = remember { SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()) }
                val daysLeft = TimeUnit.MILLISECONDS.toDays(targetMs - todayStartMs()).coerceAtLeast(0)

                fun openDatePicker() {
                    val cal = Calendar.getInstance().apply { timeInMillis = targetMs }
                    DatePickerDialog(
                        this@CountdownConfigActivity,
                        { _, year, month, day ->
                            val picked = Calendar.getInstance().apply {
                                set(year, month, day, 0, 0, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            targetMs = picked.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH),
                    ).show()
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(themeBg)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        Text(
                            "Countdown",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }

                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = label,
                                onValueChange = { label = it },
                                label = { Text("Event name (e.g. Exam, Trip)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dateFmt.format(Date(targetMs)), fontWeight = FontWeight.Bold)
                                    Text(
                                        "$daysLeft days remaining",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = brightenForDark(WidgetHubPurple),
                                    )
                                }
                                OutlinedButton(
                                    onClick = { openDatePicker() },
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                                    Text("Pick Date")
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(7 to "+7d", 30 to "+30d", 90 to "+90d", 365 to "+1y").forEach { (days, tag) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable {
                                                targetMs = todayStartMs() + TimeUnit.DAYS.toMillis(days.toLong())
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                    ) {
                                        Text(tag, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                                finish()
                                return@Button
                            }
                            prefs.edit {
                                putLong(WidgetHubPrefs.countdownTargetKey(appWidgetId), targetMs)
                                putString(WidgetHubPrefs.countdownLabelKey(appWidgetId), label.trim())
                            }
                            CountdownWidget.refreshOne(this@CountdownConfigActivity, appWidgetId)
                            NothingCountdownWidget.refreshOne(this@CountdownConfigActivity, appWidgetId)
                            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(Activity.RESULT_OK, result)
                            finish()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text("Save Countdown", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    private fun todayStartMs(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}
