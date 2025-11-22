package org.menagerie.shophopbarhop.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.menagerie.shophopbarhop.R
import org.menagerie.shophopbarhop.database.AppDatabase

/** The action used to advance to the next barcode in the widget. */
private const val ACTION_NEXT_BARCODE = "org.menagerie.shophopbarhop.widget.NEXT_BARCODE"

/**
 * The provider for the barcode widget.
 *
 * This class handles the widget's lifecycle, including updates and user interactions. It displays
 * a single barcode at a time and allows the user to cycle through the available barcodes by tapping
 * on the widget.
 */
class BarcodeWidgetProvider : AppWidgetProvider() {

    /**
     * Called when the widget is updated.
     *
     * This method iterates through all the widget instances and calls [updateAppWidget] for each one.
     *
     * @param context The application context.
     * @param appWidgetManager The widget manager.
     * @param appWidgetIds The IDs of the widgets to update.
     */
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    /**
     * Called when the provider receives an intent.
     *
     * This method handles the [ACTION_NEXT_BARCODE] intent, which is triggered when the user taps
     * on the widget. It increments the barcode index for the specific widget and then triggers an
     * update.
     *
     * @param context The application context.
     * @param intent The received intent.
     */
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

    /**
     * Creates a [PendingIntent] to advance to the next barcode.
     *
     * @param context The application context.
     * @param appWidgetId The ID of the widget.
     * @return A [PendingIntent] that will broadcast the [ACTION_NEXT_BARCODE] action.
     */
    private fun getNextBarcodeIntent(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, BarcodeWidgetProvider::class.java).apply {
            action = ACTION_NEXT_BARCODE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        return PendingIntent.getBroadcast(context, appWidgetId, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /**
     * Updates a single widget instance.
     *
     * This method fetches the barcodes from the database, determines the correct barcode to display
     * based on the stored index for the widget, and then updates the widget's views.
     *
     * @param context The application context.
     * @param appWidgetManager The widget manager.
     * @param appWidgetId The ID of the widget to update.
     */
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
