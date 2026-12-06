package com.widgethub.app.widgets

import android.app.AppOpsManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Settings
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.widgethub.app.R
import com.widgethub.app.WidgetHubPrefs
import com.widgethub.app.WidgetUpdateScheduler

/** Screen Time — 2×2 (More). Today's REAL screen-on time from the
 *  system's usage stats (UsageStatsManager, summed totalTimeInForeground
 *  since midnight) — no estimates, no fake numbers.
 *  Needs the special "usage access" permission (PACKAGE_USAGE_STATS):
 *  until it is granted the widget says so and tapping it opens the
 *  system usage-access settings page. No runtime permission involved. */
class ScreenTimeWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        // v2.0: guarded — the glyph styles load asset sheets, so a
        // failure must log and leave the last good value, never crash
        // the receiver or strand the widget on its initial layout.
        WidgetUtils.safeRefresh("ScreenTimeWidget") { refresh(context) }
    }

    override fun onEnabled(context: Context) {
        // Start the shared per-minute tick + 15-min WorkManager safety net
        // (v1.9): the widget now refreshes every minute via
        // ClockTickReceiver.refreshAll, even with no clock widget added.
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    companion object {
        const val REQUEST_USAGE_SETTINGS = 900

        fun hasUsageAccess(context: Context): Boolean {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            return appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            ) == AppOpsManager.MODE_ALLOWED
        }

        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_screen_time)

            if (!hasUsageAccess(context)) {
                views.setViewVisibility(R.id.screen_time_value, View.GONE)
                views.setViewVisibility(R.id.screen_time_glyphs, View.GONE)
                views.setViewVisibility(R.id.screen_time_label, View.GONE)
                views.setViewVisibility(R.id.screen_time_hint, View.VISIBLE)
                views.setTextViewText(
                    R.id.screen_time_hint,
                    "Tap to allow usage access",
                )
                views.setTextColor(R.id.screen_time_hint, WidgetUtils.inkSecondary())
                views.setTextViewTextSize(
                    R.id.screen_time_hint, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 14f),
                )
                val settingsIntent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                val pending = PendingIntent.getActivity(
                    context, REQUEST_USAGE_SETTINGS, settingsIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(R.id.widget_root, pending)
            } else {
                val now = System.currentTimeMillis()
                val startOfDay = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                val usageStatsManager =
                    context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
                val stats = usageStatsManager.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY, startOfDay, now,
                ) ?: emptyList()
                val totalMs = stats.sumOf { it.totalTimeInForeground }
                // v2.1: round to the nearest minute — plain division
                // truncated, so 2h 59m showed as 2h 59m until the last
                // second, then jumped; Settings rounds, the widget did not.
                val totalMinutes = (totalMs + 30000L) / 60000L
                val hours = totalMinutes / 60
                val minutes = totalMinutes % 60
                val label = if (stats.isEmpty()) {
                    "No usage recorded yet"
                } else {
                    "screen time today"
                }

                views.setViewVisibility(R.id.screen_time_label, View.VISIBLE)
                views.setViewVisibility(R.id.screen_time_hint, View.GONE)
                views.setTextViewText(R.id.screen_time_label, label)
                views.setTextColor(R.id.screen_time_label, WidgetUtils.inkSecondary())
                views.setTextViewTextSize(
                    R.id.screen_time_label, TypedValue.COMPLEX_UNIT_SP,
                    WidgetUtils.scaledSp(context, 13f),
                )
                // v2.0 digit style (picked on the detail screen): Classic
                // is the clean bold TextView value, now larger (36sp);
                // Chunky / Playful / Sage draw the same value with the
                // AOD num-clock glyph sheets, like those clock faces.
                val digitStyle = WidgetHubPrefs.screenTimeStyle(context)
                if (digitStyle == WidgetHubPrefs.SCREEN_TIME_CLASSIC) {
                    val value = if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
                    views.setViewVisibility(R.id.screen_time_value, View.VISIBLE)
                    views.setViewVisibility(R.id.screen_time_glyphs, View.GONE)
                    views.setTextViewText(R.id.screen_time_value, value)
                    views.setTextColor(R.id.screen_time_value, WidgetUtils.inkColor())
                    views.setTextViewTextSize(
                        R.id.screen_time_value, TypedValue.COMPLEX_UNIT_SP,
                        WidgetUtils.scaledSp(context, 36f),
                    )
                } else {
                    views.setViewVisibility(R.id.screen_time_value, View.GONE)
                    views.setViewVisibility(R.id.screen_time_glyphs, View.VISIBLE)
                    views.setImageViewBitmap(
                        R.id.screen_time_glyphs,
                        WidgetUtils.drawScreenTimeGlyphs(context, digitStyle, hours, minutes),
                    )
                }
                // Tap opens the phone's Screen Time / Digital Wellbeing
                // screen (v1.9), not the app — the value itself refreshes
                // every minute via the tick, so the tap no longer needs to
                // be the refresh trigger.
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.openScreenTimePendingIntent(context),
                )
            }
            WidgetUtils.updateAll(context, ScreenTimeWidget::class.java, views)
        }
    }
}
