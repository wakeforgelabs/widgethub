package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.widgethub.app.NotesEditActivity
import com.widgethub.app.R

/**
 * Nothing 7. Clipboard — 2×2. Black rounded-square face, white lock
 * outline, dot "CLIPBOARD" text. Tap opens the quick-note editor
 * (clipboard notes live there — a widget cannot read the system clipboard
 * on its own). The face bitmap is drawn per instance at the widget's
 * real size (nothingWidgetSizePx) so it always fills the widget exactly.
 */
class NothingClipboardWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) refreshOne(context, id)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        refreshOne(context, appWidgetId)
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NothingClipboardWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val (wPx, hPx) = WidgetUtils.nothingWidgetSizePx(context, appWidgetId, 250, 250)
            val views = RemoteViews(context.packageName, R.layout.widget_nothing_clipboard)
            val bitmap = WidgetUtils.drawNothingClipboard(context, minOf(wPx, hPx))
            views.setImageViewBitmap(R.id.clock_face, bitmap)
            val editIntent = Intent(context, NotesEditActivity::class.java)
            val pending = android.app.PendingIntent.getActivity(
                context, 0, editIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateOne(context, NothingClipboardWidget::class.java, appWidgetId, views)
        }
    }
}
