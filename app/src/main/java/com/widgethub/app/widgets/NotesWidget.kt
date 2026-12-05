package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.NotesEditActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/** 12. Notes / To-do — 2×2. Three notes from SharedPreferences, editable in
 *  the app. Tap the widget to edit. v1.3 Sketch style (the default for
 *  this widget): the notes sit on hand-drawn pencil-shaded paper with a
 *  wobbly double border, curled corner and a doodle underline under the
 *  title; Classic/3D keep the frosted card. The style is live — change
 *  it in the detail screen and the widget redraws. */
class NotesWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val notes = WidgetHubPrefs.notes(context)
            val style = WidgetHubPrefs.notesStyle(context, "notes_todo")
            val isSketch = style == WidgetHubPrefs.STYLE_SKETCH
            val views = RemoteViews(context.packageName, R.layout.widget_notes)
            val ids = listOf(R.id.note_0, R.id.note_1, R.id.note_2)
            val allEmpty = notes.all { it.isBlank() }
            for (i in ids.indices) {
                val raw = notes[i]
                val text = when {
                    raw.isNotBlank() -> "• $raw"
                    allEmpty && i == 0 -> "Tap to add notes"
                    else -> "—"
                }
                views.setTextViewText(ids[i], text)
                views.setTextColor(ids[i], WidgetUtils.inkColor())
                views.setTextViewTextSize(
                    ids[i], TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 14f),
                )
            }
            views.setTextColor(R.id.notes_header, WidgetUtils.inkSecondary())
            // Sketch paper + doodle underline, or the classic frosted card.
            views.setInt(
                R.id.notes_card, "setBackgroundResource",
                if (isSketch) R.drawable.bg_sketch_paper else R.drawable.bg_frosted_card,
            )
            views.setViewVisibility(
                R.id.notes_doodle,
                if (isSketch) android.view.View.VISIBLE else android.view.View.GONE,
            )
            val editIntent = Intent(context, NotesEditActivity::class.java)
            val pending = android.app.PendingIntent.getActivity(
                context, 0, editIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, NotesWidget::class.java, views)
        }
    }
}
