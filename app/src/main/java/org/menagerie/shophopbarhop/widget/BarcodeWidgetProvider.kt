package org.menagerie.shophopbarhop.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import androidx.core.content.edit
import org.menagerie.shophopbarhop.R
import org.menagerie.shophopbarhop.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

private const val ACTION_NEXT_BARCODE = "org.menagerie.shophopbarhop.widget.NEXT_BARCODE"

class BarcodeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_BARCODE) {
            val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val prefs = context.getSharedPreferences(context.packageName, Context.MODE_PRIVATE)
                val currentIndex = prefs.getInt("widget_${appWidgetId}_index", 0)
                CoroutineScope(Dispatchers.IO).launch {
                    val barcodeDao = AppDatabase.getDatabase(context).barcodeDao()
                    val barcodes = barcodeDao.getBarcodesForWidget()
                    val newIndex = if (barcodes.isNotEmpty()) (currentIndex + 1) % barcodes.size else 0
                    prefs.edit {
                        putInt("widget_${appWidgetId}_index", newIndex)
                    }
                    updateAppWidget(context, AppWidgetManager.getInstance(context), appWidgetId)
                }
            }
        }
    }

    private fun getNextBarcodeIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, BarcodeWidgetProvider::class.java).apply {
            action = ACTION_NEXT_BARCODE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(context, appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.barcode_widget)

        CoroutineScope(Dispatchers.IO).launch {
            val barcodeDao = AppDatabase.getDatabase(context).barcodeDao()
            val barcodes = barcodeDao.getBarcodesForWidget()
            val prefs = context.getSharedPreferences(context.packageName, Context.MODE_PRIVATE)
            val currentIndex = prefs.getInt("widget_${appWidgetId}_index", 0)

            if (barcodes.isNotEmpty() && currentIndex < barcodes.size) {
                val barcode = barcodes[currentIndex]
                val bitmap = BitmapFactory.decodeByteArray(barcode.image, 0, barcode.image.size)
                views.setTextViewText(R.id.widget_item_barcode_name, barcode.name)
                views.setImageViewBitmap(R.id.widget_item_barcode_image, bitmap)
            } else {
                views.setTextViewText(R.id.widget_item_barcode_name, "No barcodes")
                views.setImageViewBitmap(R.id.widget_item_barcode_image, null)
            }
            views.setOnClickPendingIntent(R.id.barcode_widget_layout, getNextBarcodeIntent(context, appWidgetId))

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
