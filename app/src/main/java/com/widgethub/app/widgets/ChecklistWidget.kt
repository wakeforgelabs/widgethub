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
import androidx.core.content.edit

/**
 * Tools 2. Checklist — 2×2. Three tickable items. Tapping a row really
 * toggles its check state (stored in prefs, survives reboots).
 * Default items are editable in a future update — the toggle itself works
 * today; the items are fixed defaults until then.
 */
class ChecklistWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // v2.0: guarded, same as the Sketch Checklist — see that file.
        WidgetUtils.safeRefresh("ChecklistWidget") { refresh(context) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val index = intent.getIntExtra(EXTRA_INDEX, -1)
            if (index in 0..2) {
                WidgetUtils.safeRefresh("ChecklistWidget.toggle") {
                    val prefs = WidgetHubPrefs.prefs(context)
                    val done = prefs.getString(WidgetHubPrefs.KEY_CHECK_DONE, "000") ?: "000"
                    val chars = done.padEnd(3, '0').toCharArray()
                    chars[index] = if (chars[index] == '1') '0' else '1'
                    prefs.edit { putString(WidgetHubPrefs.KEY_CHECK_DONE, String(chars)) }
                    refresh(context)
                }
                return
            }
            // Toggle tap without its item index (stale PendingIntent):
            // rebuild so the rows get fresh tap handlers.
            WidgetUtils.safeRefresh("ChecklistWidget") { refresh(context) }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "com.widgethub.app.tools.CHECKLIST_TOGGLE"
        const val EXTRA_INDEX = "index"

        val DEFAULT_ITEMS = listOf("Doodh lena", "Call back karna", "Workout")

        fun items(context: Context): List<String> {
            val stored = WidgetHubPrefs.prefs(context)
                .getString(WidgetHubPrefs.KEY_CHECK_ITEMS, null)
            return stored?.split("|")?.takeIf { it.size == 3 } ?: DEFAULT_ITEMS
        }

        fun refresh(context: Context) {
            val items = items(context)
            val done = (WidgetHubPrefs.prefs(context)
                .getString(WidgetHubPrefs.KEY_CHECK_DONE, "000") ?: "000")
                .padEnd(3, '0')
            val views = RemoteViews(context.packageName, R.layout.widget_checklist)
            val rowIds = intArrayOf(R.id.check_row_0, R.id.check_row_1, R.id.check_row_2)
            val iconIds = intArrayOf(R.id.check_icon_0, R.id.check_icon_1, R.id.check_icon_2)
            val textIds = intArrayOf(R.id.check_text_0, R.id.check_text_1, R.id.check_text_2)
            for (i in 0..2) {
                val checked = done[i] == '1'
                views.setTextViewText(textIds[i], items[i])
                views.setTextColor(textIds[i], WidgetUtils.inkColor())
                views.setTextViewTextSize(
                    textIds[i], TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 14f),
                )
                views.setImageViewResource(
                    iconIds[i],
                    if (checked) R.drawable.ic_check_box else R.drawable.ic_check_box_outline,
                )
                views.setOnClickPendingIntent(
                    rowIds[i],
                    WidgetUtils.broadcastPendingIntent(
                        context, ACTION_TOGGLE, 401 + i, ChecklistWidget::class.java,
                    ) { putExtra(EXTRA_INDEX, i) },
                )
            }
            // Header count + progress bar: how many of the three are done.
            val doneCount = done.count { it == '1' }
            views.setTextViewText(R.id.check_count, "$doneCount/3")
            views.setTextColor(R.id.check_count, WidgetHubPrefs.accent(context))
            views.setTextViewTextSize(
                R.id.check_count, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            views.setProgressBar(R.id.check_progress, 3, doneCount, false)
            val editIntent = Intent(context, NotesEditActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(NotesEditActivity.EXTRA_CHECKLIST_MODE, true)
            }
            val editPending = PendingIntent.getActivity(
                context, 405, editIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, editPending)
            WidgetUtils.updateAll(context, ChecklistWidget::class.java, views)
        }
    }
}
