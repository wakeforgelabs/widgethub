package com.widgethub.app

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.widgethub.app.widgets.AodNotesWidget
import com.widgethub.app.widgets.NotesWidget
import com.widgethub.app.widgets.QuickNoteWidget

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
            // All three note readers must redraw: Notes (3 notes),
            // Quick Note (note 0) and the AOD Notes face. Saving used to
            // refresh only NotesWidget, so Quick Note stayed on
            // "Tap to write a note…" forever — finish() returns to the
            // home screen, never to MainActivity, so no other refresh ran.
            NotesWidget.refresh(this)
            QuickNoteWidget.refresh(this)
            AodNotesWidget.refresh(this)
            finish()
        }
    }
}
