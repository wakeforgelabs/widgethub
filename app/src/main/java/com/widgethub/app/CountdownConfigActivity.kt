package com.widgethub.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.DatePicker
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.widgethub.app.widgets.CountdownWidget
import com.widgethub.app.widgets.NothingCountdownWidget
import java.util.Calendar

/**
 * Configure screen for the Countdown widget. Opens automatically when the
 * widget is added (android:configure) and again when the widget is tapped,
 * so the date can be changed later.
 */
class CountdownConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_countdown_config)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val datePicker = findViewById<DatePicker>(R.id.date_picker)
        val labelInput = findViewById<EditText>(R.id.label_input)
        val saveButton = findViewById<Button>(R.id.save_button)

        // Pre-fill with the existing value when re-configuring.
        if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val prefs = WidgetHubPrefs.prefs(this)
            val target = prefs.getLong(WidgetHubPrefs.countdownTargetKey(appWidgetId), 0L)
            val label = prefs.getString(WidgetHubPrefs.countdownLabelKey(appWidgetId), "")
            if (target > 0L) {
                val cal = Calendar.getInstance().apply { timeInMillis = target }
                datePicker.updateDate(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                )
            }
            labelInput.setText(label ?: "")
        }

        saveButton.setOnClickListener {
            if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
                finish()
                return@setOnClickListener
            }
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, datePicker.year)
                set(Calendar.MONTH, datePicker.month)
                set(Calendar.DAY_OF_MONTH, datePicker.dayOfMonth)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val label = labelInput.text.toString().trim()
            WidgetHubPrefs.prefs(this).edit {
                putLong(WidgetHubPrefs.countdownTargetKey(appWidgetId), cal.timeInMillis)
                putString(WidgetHubPrefs.countdownLabelKey(appWidgetId), label)
            }
            CountdownWidget.refreshOne(this, appWidgetId)
            // The Nothing Countdown shares this same target/label (same
            // per-widget prefs key), so refresh it too when configured.
            NothingCountdownWidget.refreshOne(this, appWidgetId)

            // Tell the widget host the configuration succeeded.
            val result = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }
}
