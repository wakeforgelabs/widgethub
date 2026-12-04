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
 *  the app. Tap the widget to edit. */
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
