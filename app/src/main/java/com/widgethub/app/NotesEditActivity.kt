package com.widgethub.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.widgethub.app.widgets.NotesWidget

/** Edit the three notes shown on the Notes / To-do widget. */
class NotesEditActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notes_edit)

        val notes = WidgetHubPrefs.notes(this)
        val inputs = listOf(
            findViewById<EditText>(R.id.note_input_0),
            findViewById<EditText>(R.id.note_input_1),
            findViewById<EditText>(R.id.note_input_2),
        )
        for (i in inputs.indices) inputs[i].setText(notes[i])

        findViewById<Button>(R.id.save_button).setOnClickListener {
            WidgetHubPrefs.setNotes(this, inputs.map { it.text.toString().trim() })
            NotesWidget.refresh(this)
            finish()
        }
    }
}
