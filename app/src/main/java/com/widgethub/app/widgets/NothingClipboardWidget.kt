package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.NotesEditActivity
import com.widgethub.app.R

/**
 * Nothing 7. Clipboard — 2×2. Black square, white lock outline, dot
 * "CLIPBOARD" text. Tap opens the quick-note editor (clipboard notes
 * live there — a widget cannot read the system clipboard on its own).
 */
class NothingClipboardWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_clipboard)
            val bitmap = WidgetUtils.drawNothingClipboard(context, 512)
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            val editIntent = Intent(context, NotesEditActivity::class.java)
            val pending = android.app.PendingIntent.getActivity(
                context, 0, editIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, NothingClipboardWidget::class.java, views)
        }
    }
}
