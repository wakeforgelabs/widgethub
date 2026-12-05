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
import com.widgethub.app.WidgetUpdateScheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * WidgetHub's own 5. Daily Quote — 2×1. One Hindi thought (Roman script)
 * a day from a built-in list — no network, no account. Tap for the next
 * one. The day's quote changes automatically at midnight.
 */
class DailyQuoteWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    override fun onEnabled(context: Context) {
        WidgetUpdateScheduler.startClockTicks(context)
        WidgetUpdateScheduler.startClockWork(context)
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_NEXT) {
            val p = WidgetHubPrefs.prefs(context)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val storedDay = p.getString(WidgetHubPrefs.KEY_QUOTE_DAY, "")
            val base = if (storedDay == today) {
                p.getInt(WidgetHubPrefs.KEY_QUOTE_INDEX, 0)
            } else {
                dayIndex()
            }
            val next = (base + 1) % QUOTES.size
            p.edit {
                putString(WidgetHubPrefs.KEY_QUOTE_DAY, today)
                putInt(WidgetHubPrefs.KEY_QUOTE_INDEX, next)
            }
            refresh(context)
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        const val ACTION_NEXT = "com.widgethub.app.tools.QUOTE_NEXT"

        val QUOTES: List<Pair<String, String>> = listOf(
            "Sapne wo nahi jo neend mein aaye, sapne wo hain jo neend uda dein." to "APJ Abdul Kalam",
            "Mehnat itni khamoshi se karo ki safalta shor macha de." to "WidgetHub",
            "Jo waqt ki kadar karta hai, waqt uski kadar karta hai." to "WidgetHub",
            "Manzil milegi, der se hi sahi — chalte raho." to "WidgetHub",
            "Aaj ka kaam kal par mat chhodo." to "WidgetHub",
            "Seekhna kabhi band mat karo, kyunki zindagi kabhi sikhana band nahi karti." to "WidgetHub",
            "Bade sapne dekho, chhoti shuruaat karo, roz aage badho." to "WidgetHub",
            "Girna haar nahi, uthna jeet hai." to "WidgetHub",
            "Khud par bharosa hi sabse badi taqat hai." to "WidgetHub",
            "Har subah ek naya mauka hai — aaj behtar bano." to "WidgetHub",
        )

        private fun dayIndex(): Int {
            val dayOfYear = SimpleDateFormat("D", Locale.US).format(Date()).toInt()
            return dayOfYear % QUOTES.size
        }

        fun currentQuote(context: Context): Pair<String, String> {
            val p = WidgetHubPrefs.prefs(context)
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val storedDay = p.getString(WidgetHubPrefs.KEY_QUOTE_DAY, "")
            return if (storedDay == today) {
                QUOTES[p.getInt(WidgetHubPrefs.KEY_QUOTE_INDEX, 0) % QUOTES.size]
            } else {
                QUOTES[dayIndex()]
            }
        }

        fun refresh(context: Context) {
            val (quote, author) = currentQuote(context)
            val views = RemoteViews(context.packageName, R.layout.widget_daily_quote)
            views.setTextViewText(R.id.quote_text, "“$quote”")
            views.setTextViewText(R.id.quote_author, "— $author")
            views.setTextColor(R.id.quote_text, WidgetUtils.inkColor())
            views.setTextColor(R.id.quote_author, WidgetUtils.inkSecondary())
            views.setTextViewTextSize(
                R.id.quote_text, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 13f),
            )
            views.setTextViewTextSize(
                R.id.quote_author, TypedValue.COMPLEX_UNIT_SP,
                WidgetUtils.scaledSp(context, 11f),
            )
            views.setOnClickPendingIntent(
                R.id.widget_root,
                WidgetUtils.broadcastPendingIntent(
                    context, ACTION_NEXT, 471, DailyQuoteWidget::class.java,
                ),
            )
            WidgetUtils.updateAll(context, DailyQuoteWidget::class.java, views)
        }
    }
}
