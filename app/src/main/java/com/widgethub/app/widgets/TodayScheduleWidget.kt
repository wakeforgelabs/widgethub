package com.widgethub.app.widgets

import android.Manifest
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.widgethub.app.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Today's Schedule — 2×2 (Calendar). Up to 3 of today's REAL calendar
 *  events ("10:00 Team standup") straight from the phone's calendar via
 *  CalendarContract.Instances. Empty days say "No events today" honestly.
 *  Needs READ_CALENDAR; without it the widget says so and tapping it
 *  asks for the permission right there (transparent trampoline). */
class TodayScheduleWidget : AppWidgetProvider() {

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
            val views = RemoteViews(context.packageName, R.layout.widget_today_schedule)
            views.setTextViewText(R.id.schedule_title, "Today")
            views.setTextColor(R.id.schedule_title, WidgetUtils.inkColor())
            views.setTextColor(R.id.schedule_events, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.schedule_title, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 18f),
            )
            views.setTextViewTextSize(
                R.id.schedule_events, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 14f),
            )

            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.READ_CALENDAR,
            ) == PackageManager.PERMISSION_GRANTED

            if (!granted) {
                views.setTextViewText(
                    R.id.schedule_events,
                    "Calendar access needed — tap to allow",
                )
                // Tap asks for the permission right here (transparent
                // permission trampoline) instead of opening the app's
                // Settings tab, where the toggle was buried.
                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    WidgetUtils.permissionRequestPendingIntent(
                        context, Manifest.permission.READ_CALENDAR, 482,
                    ),
                )
                WidgetUtils.updateAll(context, TodayScheduleWidget::class.java, views)
                return
            }

            val eventsText = readTodayEvents(context)
            views.setTextViewText(R.id.schedule_events, eventsText)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.openAppPendingIntent(context),
            )
            WidgetUtils.updateAll(context, TodayScheduleWidget::class.java, views)
        }

        /** Query today's instances from the calendar provider. Returns up
         *  to 3 lines ("10:00 Team standup") or "No events today". */
        private fun readTodayEvents(context: Context): String {
            val startOfDay = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endOfDay = (startOfDay.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, startOfDay.timeInMillis)
            ContentUris.appendId(builder, endOfDay.timeInMillis)
            val uri: Uri = builder.build()
            val projection = arrayOf(
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.END,
                CalendarContract.Instances.TITLE,
            )
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val lines = mutableListOf<String>()
            try {
                context.contentResolver.query(
                    uri, projection, null, null,
                    "${CalendarContract.Instances.BEGIN} ASC",
                )?.use { cursor ->
                    val beginIndex = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val titleIndex = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    while (cursor.moveToNext() && lines.size < 3) {
                        val begin = if (beginIndex >= 0) cursor.getLong(beginIndex) else 0L
                        val title = if (titleIndex >= 0) {
                            cursor.getString(titleIndex) ?: ""
                        } else {
                            ""
                        }
                        if (title.isBlank()) continue
                        lines.add("${timeFormat.format(Date(begin))} $title")
                    }
                }
            } catch (e: SecurityException) {
                // Permission revoked between the check and the query.
                return "Calendar access needed — tap to allow"
            }
            return if (lines.isEmpty()) "No events today" else lines.joinToString("\n")
        }
    }
}
