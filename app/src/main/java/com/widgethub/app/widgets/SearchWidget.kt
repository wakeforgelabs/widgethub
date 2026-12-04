package com.widgethub.app.widgets

import android.app.SearchManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.widgethub.app.R

/** 10. Search Bar — 4×1. Tap → Google search.
 *  Uses ACTION_WEB_SEARCH (opens the Google app's search UI); falls back to
 *  opening google.com in the browser if no search app is installed. */
class SearchWidget : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        refresh(context)
    }

    companion object {
        fun refresh(context: Context) {
            val views = RemoteViews(context.packageName, R.layout.widget_search)
            val searchIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, "")
            }
            val pending = if (searchIntent.resolveActivity(context.packageManager) != null) {
                android.app.PendingIntent.getActivity(
                    context, 0, searchIntent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            } else {
                val webIntent = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com"),
                )
                android.app.PendingIntent.getActivity(
                    context, 1, webIntent,
                    android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
                )
            }
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            WidgetUtils.updateAll(context, SearchWidget::class.java, views)
        }
    }
}
