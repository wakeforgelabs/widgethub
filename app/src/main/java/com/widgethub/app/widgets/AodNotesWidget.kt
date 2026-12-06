package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.NotesEditActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * AOD 6. Notes — 2×2. Always On Display style: transparent face, thin
 * white hairline rounded frame, small "NOTES" header, the first three
 * saved notes in thin white text. Same notes + empty state as the normal
 * Notes widget; tap opens the same editor.
 */
class AodNotesWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_aod_square)
            val bitmap = WidgetUtils.styleClockBitmap(context, "aod_notes", WidgetUtils.drawAodNotes(1024, 1024, notes))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            val editIntent = Intent(context, NotesEditActivity::class.java)
            val pending = android.app.PendingIntent.getActivity(
                context, 0, editIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, AodNotesWidget::class.java, views)
        }
    }
}
