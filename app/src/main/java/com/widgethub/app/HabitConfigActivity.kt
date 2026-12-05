package com.widgethub.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import com.widgethub.app.widgets.HabitStreakWidget

/**
 * Configure screen for the Habit Streak widget. Opens automatically when
 * the widget is added (android:configure). One EditText for the habit
 * name + Save — same appWidgetId / RESULT_OK pattern as
 * CountdownConfigActivity. The streak itself is shared (one habit for
 * the whole app), so the name is stored globally, not per widget id.
 */
class HabitConfigActivity : AppCompatActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_habit_config)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val nameInput = findViewById<EditText>(R.id.habit_name_input)
        val saveButton = findViewById<Button>(R.id.save_button)

        // Pre-fill with the existing habit name when re-configuring.
        val prefs = WidgetHubPrefs.prefs(this)
        nameInput.setText(prefs.getString(WidgetHubPrefs.KEY_HABIT_NAME, "Workout") ?: "Workout")

        saveButton.setOnClickListener {
            val name = nameInput.text.toString().trim().ifBlank { "Workout" }
            WidgetHubPrefs.prefs(this).edit {
                putString(WidgetHubPrefs.KEY_HABIT_NAME, name)
            }
            HabitStreakWidget.refresh(this)

            // Tell the widget host the configuration succeeded.
            val result = Intent().apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            }
            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }
}
