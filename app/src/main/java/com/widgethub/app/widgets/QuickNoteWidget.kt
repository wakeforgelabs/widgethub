package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.NotesEditActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Tools 1. Quick Note — 2×2. One big note on the home screen (the first
 * of the three quick notes). Tap anywhere to open the editor and write.
 * The text is the real stored note, never a sample. v1.3 Sketch style
 * (the default): hand-drawn pencil paper with a doodle underline;
 * Classic/3D keep the frosted sticky-note card.
 */
class QuickNoteWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val note = WidgetHubPrefs.notes(context).getOrNull(0).orEmpty()
            val style = WidgetHubPrefs.notesStyle(context, "quick_note")
            val isSketch = style == WidgetHubPrefs.STYLE_SKETCH
            val views = RemoteViews(context.packageName, R.layout.widget_quick_note)
            views.setTextViewText(
                R.id.quick_note_text,
                note.ifEmpty { "Tap to write a note…" },
            )
            views.setTextColor(
                R.id.quick_note_text,
                if (note.isEmpty()) WidgetUtils.inkSecondary() else WidgetUtils.inkColor(),
            )
            views.setTextViewTextSize(
                R.id.quick_note_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 16f),
            )
            // Sketch paper + doodle underline, or the classic frosted card.
            views.setInt(
                R.id.quick_note_card, "setBackgroundResource",
                if (isSketch) R.drawable.bg_sketch_paper else R.drawable.bg_frosted_card,
            )
            views.setViewVisibility(
                R.id.quick_note_doodle,
                if (isSketch) android.view.View.VISIBLE else android.view.View.GONE,
            )
            val editIntent = Intent(context, NotesEditActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, editIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, QuickNoteWidget::class.java, views)
        }
    }
}
