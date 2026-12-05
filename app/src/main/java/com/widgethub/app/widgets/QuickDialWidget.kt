package com.widgethub.app.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.TypedValue
import android.widget.RemoteViews
import com.widgethub.app.QuickDialConfigActivity
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs

/** Quick Dial — 2×1 (More). One tap dials a favourite contact picked in
 *  the config activity when the widget is added. Uses ACTION_DIAL (opens
 *  the dialer with the number filled in) — no CALL_PHONE permission needed.
 *  Per-widget-instance state: each instance keeps its own contact. */
class QuickDialWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        refresh(context)
    }

    companion object {

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                android.content.ComponentName(context, QuickDialWidget::class.java),
            )
            for (id in ids) refreshOne(context, id)
        }

        fun refreshOne(context: Context, appWidgetId: Int) {
            val prefs = WidgetHubPrefs.prefs(context)
            val name = prefs.getString(
                WidgetHubPrefs.quickDialNameKey(appWidgetId), "",
            ) ?: ""
            val number = prefs.getString(
                WidgetHubPrefs.quickDialNumberKey(appWidgetId), "",
            ) ?: ""
            val views = RemoteViews(context.packageName, R.layout.widget_quick_dial)

            if (name.isBlank() || number.isBlank()) {
                views.setTextViewText(R.id.quick_dial_name, "Quick Dial")
                views.setTextViewText(R.id.quick_dial_hint, "Tap to pick a contact")
                views.setTextColor(R.id.quick_dial_name, WidgetUtils.inkColor())
                views.setTextColor(R.id.quick_dial_hint, WidgetUtils.inkSecondary())
                // Open the config activity for this widget instance.
                val configIntent = Intent(context, QuickDialConfigActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                }
                val pending = PendingIntent.getActivity(
                    context, 700 + appWidgetId, configIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_root, pending)
            } else {
                views.setTextViewText(R.id.quick_dial_name, name)
                views.setTextViewText(R.id.quick_dial_hint, "Tap to call")
                views.setTextColor(R.id.quick_dial_name, WidgetUtils.inkColor())
                views.setTextColor(R.id.quick_dial_hint, WidgetUtils.inkSecondary())
                // ACTION_DIAL only — opens the dialer, needs no permission.
                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:$number")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val pending = PendingIntent.getActivity(
                    context, 800 + appWidgetId, dialIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_root, pending)
            }
            views.setTextViewTextSize(
                R.id.quick_dial_name, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 20f),
            )
            views.setTextViewTextSize(
                R.id.quick_dial_hint, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            WidgetUtils.updateOne(context, QuickDialWidget::class.java, appWidgetId, views)
        }
    }
}
