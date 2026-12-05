package com.widgethub.app.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.edit
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Water Intake — 2×2 (Health). Tap "+1 glass" every time you drink a
 *  250 ml glass. The count is real data saved on the phone (SharedPrefs)
 *  with a daily target of 8 glasses, and it resets every morning.
 *  No permission needed. */
class WaterIntakeWidget : AppWidgetProvider() {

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

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_ADD) {
            val prefs = WidgetHubPrefs.prefs(context)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val storedDate = prefs.getString(WidgetHubPrefs.KEY_WATER_DATE, "")
            var glasses = prefs.getInt(WidgetHubPrefs.KEY_WATER_GLASSES, 0)
            // New day: reset the count first, then count this glass.
            if (storedDate != today) {
                glasses = 0
                prefs.edit { putString(WidgetHubPrefs.KEY_WATER_DATE, today) }
            }
            prefs.edit { putInt(WidgetHubPrefs.KEY_WATER_GLASSES, glasses + 1) }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_ADD = "com.widgethub.app.health.WATER_ADD"
        const val REQUEST_ADD = 601
        const val ML_PER_GLASS = 250

        fun refresh(context: Context) {
            val prefs = WidgetHubPrefs.prefs(context)
            val accent = WidgetHubPrefs.accent(context)
            val views = RemoteViews(context.packageName, R.layout.widget_water_intake)

            // Read today's count (a stale date means yesterday's count —
            // show 0 until the first glass today is added).
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val storedDate = prefs.getString(WidgetHubPrefs.KEY_WATER_DATE, "")
            val glasses = if (storedDate == today) {
                prefs.getInt(WidgetHubPrefs.KEY_WATER_GLASSES, 0)
            } else {
                0
            }
            val target = prefs.getInt(WidgetHubPrefs.KEY_WATER_TARGET, 8).coerceAtLeast(1)
            val ml = glasses * ML_PER_GLASS

            val bitmap = WidgetUtils.drawRing(
                context, 512, glasses.toFloat() / target.toFloat(), accent,
            )
            views.setImageViewBitmap(R.id.water_ring, bitmap)
            views.setTextViewText(R.id.water_count, "$glasses / $target glasses")
            views.setTextViewText(
                R.id.water_ml,
                "${NumberFormat.getInstance(Locale.US).format(ml)} ml",
            )
            views.setTextColor(R.id.water_count, WidgetUtils.inkColor())
            views.setTextColor(R.id.water_ml, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.water_count, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 20f),
            )
            views.setTextViewTextSize(
                R.id.water_ml, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setOnClickPendingIntent(
                R.id.btn_add_glass,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_ADD, REQUEST_ADD, WaterIntakeWidget::class.java,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, WaterIntakeWidget::class.java, views)
        }
    }
}
