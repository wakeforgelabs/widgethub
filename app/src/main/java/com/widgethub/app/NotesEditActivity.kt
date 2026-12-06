package com.widgethub.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.edit
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.widgethub.app.ui.RaisedCard
import com.widgethub.app.ui.WidgetHubPurple
import com.widgethub.app.ui.WidgetHubTheme
import com.widgethub.app.ui.darkTintOf
import com.widgethub.app.widgets.AodNotesWidget
import com.widgethub.app.widgets.ChecklistWidget
import com.widgethub.app.widgets.NotesWidget
import com.widgethub.app.widgets.QuickNoteWidget
import com.widgethub.app.widgets.SketchChecklistWidget

/** Edit the three notes or checklist items. */
class NotesEditActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val isChecklist = intent?.getBooleanExtra(EXTRA_CHECKLIST_MODE, false) == true
        val initial = if (isChecklist) {
            ChecklistWidget.items(this)
        } else {
            WidgetHubPrefs.notes(this)
        }
        val accent = Color(WidgetHubPrefs.accent(this))
        val themeBg = darkTintOf(Color(WidgetHubPrefs.themeBackground(WidgetHubPrefs.themeId(this))))

        setContent {
            WidgetHubTheme(accent = accent, themeBackground = themeBg) {
                var n0 by remember { mutableStateOf(initial.getOrElse(0) { "" }) }
                var n1 by remember { mutableStateOf(initial.getOrElse(1) { "" }) }
                var n2 by remember { mutableStateOf(initial.getOrElse(2) { "" }) }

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
                            if (isChecklist) "Edit Checklist" else "Notes & To-Do",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { n0 = ""; n1 = ""; n2 = "" }) {
                            Text("Clear all")
                        }
                    }

                    RaisedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            listOf(
                                Triple(if (isChecklist) "Item 1" else "Note 1", n0) { v: String -> n0 = v },
                                Triple(if (isChecklist) "Item 2" else "Note 2", n1) { v: String -> n1 = v },
                                Triple(if (isChecklist) "Item 3" else "Note 3", n2) { v: String -> n2 = v },
                            ).forEach { (label, value, setter) ->
                                OutlinedTextField(
                                    value = value,
                                    onValueChange = setter,
                                    label = { Text(label) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    trailingIcon = {
                                        if (value.isNotEmpty()) {
                                            IconButton(onClick = { setter("") }) {
                                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            if (isChecklist) {
                                val updated = listOf(
                                    n0.trim().ifBlank { ChecklistWidget.DEFAULT_ITEMS[0] },
                                    n1.trim().ifBlank { ChecklistWidget.DEFAULT_ITEMS[1] },
                                    n2.trim().ifBlank { ChecklistWidget.DEFAULT_ITEMS[2] },
                                )
                                WidgetHubPrefs.prefs(this@NotesEditActivity).edit {
                                    putString(WidgetHubPrefs.KEY_CHECK_ITEMS, updated.joinToString("|"))
                                }
                                ChecklistWidget.refresh(this@NotesEditActivity)
                                SketchChecklistWidget.refresh(this@NotesEditActivity)
                            } else {
                                WidgetHubPrefs.setNotes(
                                    this@NotesEditActivity,
                                    listOf(n0.trim(), n1.trim(), n2.trim()),
                                )
                                NotesWidget.refresh(this@NotesEditActivity)
                                QuickNoteWidget.refresh(this@NotesEditActivity)
                                AodNotesWidget.refresh(this@NotesEditActivity)
                            }
                            finish()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = WidgetHubPurple),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Text(if (isChecklist) "Save Checklist" else "Save Notes", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_CHECKLIST_MODE = "checklist_mode"
    }
}
