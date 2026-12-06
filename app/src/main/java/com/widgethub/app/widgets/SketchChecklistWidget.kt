package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.NotesEditActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/**
 * Sketch Checklist — 2x2. The same three tickable items as the classic
 * Checklist (same item text, its own tick state), drawn as a hand-drawn
 * sketch: pencil-shaded paper, wobbly double border, doodle underline,
 * hand-drawn boxes with sketchy ticks. Tapping a row really toggles its
 * check state (stored in prefs, survives reboots). The live Style
 * setting works here too: Sketch (default) is the hand-drawn paper;
 * 3D / Simple / Minimal fall back to the classic look (transparent
 * root, row chips, normal checkboxes).
 */
class SketchChecklistWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // v2.0: guarded — an unguarded refresh() throwing here used to
        // crash the receiver process and leave the widget stuck on its
        // initial layout (rows visible, taps dead), which is exactly the
        // "checklist kaam n kr rahi" failure. Now it logs and the 30-min
        // self-heal retries.
        WidgetUtils.safeRefresh("SketchChecklistWidget") { refresh(context) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_TOGGLE) {
            val index = intent.getIntExtra(EXTRA_INDEX, -1)
            if (index in 0..2) {
                WidgetUtils.safeRefresh("SketchChecklistWidget.toggle") {
                    val prefs = WidgetHubPrefs.prefs(context)
                    val done = prefs.getString(WidgetHubPrefs.KEY_SKETCH_CHECK_DONE, "000") ?: "000"
                    val chars = done.padEnd(3, '0').toCharArray()
                    chars[index] = if (chars[index] == '1') '0' else '1'
                    prefs.edit { putString(WidgetHubPrefs.KEY_SKETCH_CHECK_DONE, String(chars)) }
                    refresh(context)
                }
                return
            }
            // A toggle tap arrived WITHOUT its item index — a stale
            // PendingIntent from an older install. Rebuild the widget so
            // its rows get fresh tap handlers instead of staying dead;
            // the next tap then carries a fresh index and toggles.
            WidgetUtils.safeRefresh("SketchChecklistWidget") { refresh(context) }
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_TOGGLE = "com.widgethub.app.tools.SKETCH_CHECKLIST_TOGGLE"
        const val EXTRA_INDEX = "index"

        fun refresh(context: Context) {
            val items = ChecklistWidget.items(context)
            val done = (WidgetHubPrefs.prefs(context)
                .getString(WidgetHubPrefs.KEY_SKETCH_CHECK_DONE, "000") ?: "000")
                .padEnd(3, '0')
            val style = WidgetHubPrefs.notesStyle(context, "sketch_checklist")
            val isSketch = style == WidgetHubPrefs.STYLE_SKETCH
            val views = RemoteViews(context.packageName, R.layout.widget_sketch_checklist)
            val rowIds = intArrayOf(R.id.sketch_row_0, R.id.sketch_row_1, R.id.sketch_row_2)
            val iconIds = intArrayOf(R.id.sketch_icon_0, R.id.sketch_icon_1, R.id.sketch_icon_2)
            val textIds = intArrayOf(R.id.sketch_text_0, R.id.sketch_text_1, R.id.sketch_text_2)
            for (i in 0..2) {
                val checked = done[i] == '1'
                views.setTextViewText(textIds[i], items[i])
                views.setTextColor(
                    textIds[i],
                    if (checked) WidgetUtils.inkSecondary() else WidgetUtils.inkColor(),
                )
                views.setTextViewTextSize(
                    textIds[i], TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 14f),
                )
                views.setImageViewResource(
                    iconIds[i],
                    when {
                        isSketch && checked -> R.drawable.ic_sketch_box_checked
                        isSketch -> R.drawable.ic_sketch_box
                        checked -> R.drawable.ic_check_box
                        else -> R.drawable.ic_check_box_outline
                    },
                )
                // Sketch: rows sit straight on the paper (no chips).
                // Classic: rows sit on raised translucent chips.
                views.setInt(
                    rowIds[i], "setBackgroundResource",
                    if (isSketch) 0 else R.drawable.row_chip,
                )
                views.setOnClickPendingIntent(
                    rowIds[i],
                    WidgetUtils.broadcastPendingIntent(
                        context, ACTION_TOGGLE, 491 + i, SketchChecklistWidget::class.java,
                    ) { putExtra(EXTRA_INDEX, i) },
                )
            }
            val doneCount = done.count { it == '1' }
            views.setTextViewText(R.id.sketch_count, "$doneCount/3")
            views.setTextColor(R.id.sketch_count, WidgetHubPrefs.accent(context))
            views.setTextViewTextSize(
                R.id.sketch_count, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 12f),
            )
            views.setProgressBar(R.id.sketch_progress, 3, doneCount, false)
            // Sketch paper on the root, or transparent for the classic look.
            views.setInt(
                R.id.widget_root, "setBackgroundResource",
                if (isSketch) R.drawable.bg_sketch_paper else android.R.color.transparent,
            )
            views.setViewVisibility(
                R.id.sketch_doodle,
                if (isSketch) android.view.View.VISIBLE else android.view.View.GONE,
            )
            // Tapping the header/background opens the checklist item editor.
            val editIntent = Intent(context, NotesEditActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(NotesEditActivity.EXTRA_CHECKLIST_MODE, true)
            }
            val editPending = PendingIntent.getActivity(
                context, 495, editIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, editPending)
            WidgetUtils.updateAll(context, SketchChecklistWidget::class.java, views)
        }
    }
}
