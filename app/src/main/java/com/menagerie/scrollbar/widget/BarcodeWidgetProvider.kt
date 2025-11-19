package com.menagerie.scrollbar.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.RemoteViews
import com.menagerie.scrollbar.R

class BarcodeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Log.d("BarcodeWidget", "onUpdate called for ${appWidgetIds.joinToString()}")
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: Bundle?) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        Log.d("BarcodeWidget", "onAppWidgetOptionsChanged for id $appWidgetId")
        updateAppWidget(context, appWidgetManager, appWidgetId)
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        Log.d("BarcodeWidget", "updateAppWidget for id $appWidgetId")
        val views = RemoteViews(context.packageName, R.layout.barcode_widget)

        // Set up the remote adapter intent. It needs to be unique for each widget instance.
        val intent = Intent(context, BarcodeWidgetService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            data = Uri.fromParts("content", appWidgetId.toString(), null)
        }
        views.setRemoteAdapter(R.id.widget_grid_view, intent)

        // Finally, update the widget and notify it to refresh the data.
        appWidgetManager.updateAppWidget(appWidgetId, views)
        appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_grid_view)
    }
}
