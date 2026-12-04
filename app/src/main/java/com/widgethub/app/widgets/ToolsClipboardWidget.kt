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
 * Tools 12. Clipboard — 2×1. Shows the last text copied while the app
 * was open (Android 10+ blocks background clipboard reads, so the app
 * captures it in MainActivity.onResume and stores it here). Tap opens
 * the note editor to save it as a note.
 */
class ToolsClipboardWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val clip = WidgetHubPrefs.prefs(context)
                .getString(WidgetHubPrefs.KEY_LAST_CLIP, "").orEmpty()
            val views = RemoteViews(context.packageName, R.layout.widget_tools_clipboard)
            views.setTextViewText(
                R.id.clip_text,
                clip.ifEmpty { "Nothing copied yet — copy some text, then open the app once." },
            )
            views.setTextColor(
                R.id.clip_text,
                if (clip.isEmpty()) WidgetUtils.inkSecondary() else WidgetUtils.inkColor(),
            )
            views.setTextViewTextSize(
                R.id.clip_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            val editIntent = Intent(context, NotesEditActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, editIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, ToolsClipboardWidget::class.java, views)
        }
    }
}
